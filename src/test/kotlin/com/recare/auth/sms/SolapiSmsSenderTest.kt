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
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.*

@ExtendWith(OutputCaptureExtension::class)
class SolapiSmsSenderTest {
    private lateinit var server: MockRestServiceServer
    private lateinit var sender: SolapiSmsSender
    private val url = "https://api.solapi.com/messages/v4/send-many/fast"
    private val phone = "01012345678"
    private val code = "654321"

    @BeforeEach
    fun setup() {
        val builder = RestClient.builder()
        server = MockRestServiceServer.bindTo(builder).build()
        sender = SolapiSmsSender(
            builder.build(),
            SmsProperties.Solapi(apiKey = "test-key", apiSecret = "test-secret", from = "0212345678"),
            Clock.fixed(Instant.ofEpochMilli(1700000000000), ZoneOffset.UTC),
            salt = { SALT }
        )
    }

    @Test
    fun `signature matches independently computed HMAC-SHA256 hex`() {
        // python: hmac.new(b"test-secret", (date + salt).encode(), sha256).hexdigest()
        assertEquals(SIGNATURE, SolapiSignature.sign("test-secret", DATE, SALT))
    }

    @Test
    fun `signs request and sends short Korean SMS without logging sensitive data`(output: CapturedOutput) {
        server.expect(requestTo(url))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("Authorization",
                "HMAC-SHA256 Apikey=test-key, Date=$DATE, salt=$SALT, signature=$SIGNATURE"))
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(content().json("""{"messages":[{
                "to":"01012345678","from":"0212345678","type":"SMS",
                "text":"[Recare] 인증번호 [654321]를 입력해주세요. (5분 이내)"}]}"""))
            .andRespond(withSuccess(ACCEPTED, MediaType.APPLICATION_JSON))
        assertEquals("G4V20231114221320ABCDEF", sender.send(phone, code).requestId)
        assertPrivate(output)
        server.verify()
    }

    @Test
    fun `failed message list means not accepted`() {
        server.expect(requestTo(url)).andRespond(withSuccess("""{
            "groupInfo":{"groupId":"G4V1"},
            "failedMessageList":[{"to":"01012345678","statusCode":"1062","statusMessage":"발신번호 미등록"}]
        }""", MediaType.APPLICATION_JSON))
        assertEquals(SmsFailureReason.PROVIDER, assertFailsWith<SmsDeliveryException> { sender.send(phone, code) }.reason)
        server.verify()
    }

    @ParameterizedTest
    @ValueSource(ints = [302, 400, 401, 403, 429, 500, 503])
    fun `non 2xx is rejected and upstream details are discarded`(status: Int, output: CapturedOutput) {
        server.expect(requestTo(url)).andRespond(withStatus(HttpStatus.valueOf(status))
            .contentType(MediaType.APPLICATION_JSON).body("$phone $code test-secret test-key"))
        val ex = assertFailsWith<SmsDeliveryException> { sender.send(phone, code) }
        assertEquals(if (status == 401 || status == 403) SmsFailureReason.AUTHENTICATION else SmsFailureReason.PROVIDER, ex.reason)
        assertNull(ex.cause)
        assertPrivate(output)
        server.verify()
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "broken json", "{}", """{"groupInfo":{}}""", """{"groupInfo":{"groupId":""}}"""])
    fun `rejects empty or malformed success response`(body: String) {
        server.expect(requestTo(url)).andRespond(withSuccess(body, MediaType.APPLICATION_JSON))
        assertFailsWith<SmsDeliveryException> { sender.send(phone, code) }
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

    @Test
    fun `missing settings fail fast without echoing values`() {
        val ex = assertFailsWith<IllegalArgumentException> {
            SmsProperties.Solapi(apiKey = "secret-looking-key", apiSecret = "", from = "0212345678").validate()
        }
        assertFalse(ex.message!!.contains("secret-looking-key"))
    }

    private fun assertPrivate(output: CapturedOutput) {
        listOf(phone, code, "test-secret").forEach { assertFalse(output.all.contains(it)) }
    }

    companion object {
        const val DATE = "2023-11-14T22:13:20Z"
        const val SALT = "0123456789abcdef0123456789abcdef"
        const val SIGNATURE = "f9960d8905f8f179cb69c2967228410da9ca6843900c8f2758b9a06f0a585462"
        const val ACCEPTED = """{"groupInfo":{"groupId":"G4V20231114221320ABCDEF","count":{"total":1}},"failedMessageList":[]}"""
    }
}
