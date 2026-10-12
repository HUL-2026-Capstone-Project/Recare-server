package com.recare.auth.sms

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.*
import org.springframework.test.web.client.response.MockRestResponseCreators.*
import org.springframework.web.client.RestClient
import java.net.SocketTimeoutException
import java.nio.charset.Charset
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.*

@ExtendWith(OutputCaptureExtension::class)
class SensSmsSenderTest {
    private lateinit var server: MockRestServiceServer
    private lateinit var sender: SensSmsSender
    private val url = "https://sens.apigw.ntruss.com/sms/v2/services/ncp:sms:kr:123:test/messages"
    private val phone = "01012345678"
    private val code = "654321"

    @BeforeEach
    fun setup() {
        val builder = RestClient.builder()
        server = MockRestServiceServer.bindTo(builder).build()
        sender = SensSmsSender(builder.build(), SmsProperties.Sens(
            serviceId = "ncp:sms:kr:123:test", accessKey = "test-access", secretKey = "test-secret", from = "0212345678"
        ), Clock.fixed(Instant.ofEpochMilli(1700000000000), ZoneOffset.UTC))
    }

    @Test
    fun `signs exact URI and sends short Korean SMS without logging sensitive data`(output: CapturedOutput) {
        server.expect(requestTo(url))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("x-ncp-apigw-timestamp", "1700000000000"))
            .andExpect(header("x-ncp-iam-access-key", "test-access"))
            .andExpect(header("x-ncp-apigw-signature-v2", SIGNATURE))
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(content().json("""{
                "type":"SMS","contentType":"COMM","countryCode":"82","from":"0212345678",
                "content":"[Recare] 인증번호 [654321]를 입력해주세요. (5분 이내)","messages":[{"to":"01012345678"}]
            }"""))
            .andRespond(withStatus(HttpStatus.ACCEPTED).contentType(MediaType.APPLICATION_JSON).body(ACCEPTED))
        assertEquals("request-test", sender.send(phone, code).requestId)
        assertTrue("[Recare] 인증번호 [$code]를 입력해주세요. (5분 이내)".toByteArray(Charset.forName("EUC-KR")).size <= 90)
        assertPrivate(output)
        server.verify()
    }

    @ParameterizedTest
    @ValueSource(ints = [200, 204, 302, 400, 401, 403, 429, 500, 503])
    fun `only HTTP 202 is accepted and upstream details are discarded`(status: Int, output: CapturedOutput) {
        server.expect(requestTo(url)).andRespond(withStatus(HttpStatus.valueOf(status))
            .contentType(MediaType.APPLICATION_JSON).body("$phone $code test-secret test-access"))
        val ex = assertFailsWith<SmsDeliveryException> { sender.send(phone, code) }
        assertEquals(if (status == 401 || status == 403) SmsFailureReason.AUTHENTICATION else SmsFailureReason.PROVIDER, ex.reason)
        assertNull(ex.cause)
        assertPrivate(output)
        assertFalse(ex.stackTraceToString().contains(phone))
        server.verify()
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "null", "broken json", "{}", "{\"statusCode\":\"500\"}",
        "{\"statusCode\":\"202\",\"statusName\":\"fail\",\"requestId\":\"x\"}",
        "{\"statusCode\":\"202\",\"statusName\":\"success\",\"requestId\":\"\"}"])
    fun `rejects empty malformed or unsuccessful accepted response`(body: String) {
        server.expect(requestTo(url)).andRespond(withStatus(HttpStatus.ACCEPTED).contentType(MediaType.APPLICATION_JSON).body(body))
        assertEquals(SmsFailureReason.INVALID_RESPONSE, assertFailsWith<SmsDeliveryException> { sender.send(phone, code) }.reason)
        server.verify()
    }

    @Test
    fun `timeout is sanitized and never retried`(output: CapturedOutput) {
        server.expect(requestTo(url)).andRespond(withException(SocketTimeoutException("$phone $code test-secret")))
        val ex = assertFailsWith<SmsDeliveryException> { sender.send(phone, code) }
        assertEquals(SmsFailureReason.TRANSPORT, ex.reason)
        assertNull(ex.cause)
        assertPrivate(output)
        server.verify()
    }

    @Test
    fun `invalid phone and code do not send an HTTP request`() {
        assertFailsWith<IllegalArgumentException> { sender.send("not-a-phone", code) }
        assertFailsWith<IllegalArgumentException> { sender.send(phone, "wrong") }
        server.verify()
    }

    private fun assertPrivate(output: CapturedOutput) {
        listOf(phone, code, "test-secret", "test-access").forEach { assertFalse(output.all.contains(it)) }
    }

    companion object {
        const val SIGNATURE = "g7w7qCE/0cZdr26jdcDjmm8yikqNbbr9a/y+gg1qWE8="
        const val ACCEPTED = """{"requestId":"request-test","requestTime":"2026-10-12T12:00:00.000","statusCode":"202","statusName":"success"}"""
    }
}
