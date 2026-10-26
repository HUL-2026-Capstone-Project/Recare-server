package com.recare.auth.sms

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolapiSmsSenderTest {
    private val phone = "01012345678"
    private val code = "654321"

    @Test
    fun `sends the existing verification message and returns the SOLAPI group ID`() {
        var sent: Triple<String, String, String>? = null
        val sender = SolapiSmsSender(
            SolapiMessageClient { from, to, text ->
                sent = Triple(from, to, text)
                "group-test-123"
            },
            "0212345678"
        )

        assertEquals("group-test-123", sender.send(phone, code).requestId)
        assertEquals(
            Triple("0212345678", phone, "[Recare] 인증번호 [$code]를 입력해주세요. (5분 이내)"),
            sent
        )
    }

    @Test
    fun `provider exceptions are sanitized and do not expose credentials or phone`() {
        val sender = SolapiSmsSender(
            SolapiMessageClient { _, _, _ -> throw IllegalStateException("$phone private-api-secret") },
            "0212345678"
        )

        val ex = assertFailsWith<SmsDeliveryException> { sender.send(phone, code) }
        assertEquals(SmsFailureReason.PROVIDER, ex.reason)
        assertNull(ex.cause)
        assertTrue(!ex.stackTraceToString().contains(phone))
        assertTrue(!ex.stackTraceToString().contains("private-api-secret"))
    }

    @Test
    fun `empty provider response is rejected`() {
        val sender = SolapiSmsSender(SolapiMessageClient { _, _, _ -> " " }, "0212345678")

        val ex = assertFailsWith<SmsDeliveryException> { sender.send(phone, code) }
        assertEquals(SmsFailureReason.INVALID_RESPONSE, ex.reason)
        assertNull(ex.cause)
    }

    @Test
    fun `invalid phone and code never call the provider`() {
        var calls = 0
        val sender = SolapiSmsSender(SolapiMessageClient { _, _, _ -> calls++; "group-test" }, "0212345678")

        assertFailsWith<IllegalArgumentException> { sender.send("not-a-phone", code) }
        assertFailsWith<IllegalArgumentException> { sender.send(phone, "123") }
        assertEquals(0, calls)
    }
}
