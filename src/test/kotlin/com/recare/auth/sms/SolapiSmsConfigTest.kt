package com.recare.auth.sms

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import kotlin.test.*

class SolapiSmsConfigTest {
    private val runner = ApplicationContextRunner().withUserConfiguration(SolapiSmsConfig::class.java)

    @Test
    fun `missing or disabled setting starts without credentials and refuses sending`() {
        for (properties in listOf(emptyArray(), arrayOf("recare.sms.enabled=false"))) {
            runner.withPropertyValues(*properties).run { context ->
                assertNull(context.startupFailure)
                val sender = context.getBean(SmsSender::class.java)
                assertIs<DisabledSmsSender>(sender)
                assertEquals(SmsFailureReason.DISABLED, assertFailsWith<SmsDeliveryException> { sender.send("01012345678", "123456") }.reason)
            }
        }
    }

    @Test
    fun `enabled setting binds SOLAPI credentials without sending a message`() {
        runner.withPropertyValues("recare.sms.enabled=true", "recare.sms.api-key=test-key",
            "recare.sms.api-secret=test-secret", "recare.sms.sender-number=0212345678"
        ).run { context ->
            assertNull(context.startupFailure)
            assertIs<SolapiSmsSender>(context.getBean(SmsSender::class.java))
            val properties = context.getBean(SmsProperties::class.java)
            assertFalse(properties.toString().contains("test-key"))
            assertFalse(properties.toString().contains("test-secret"))
        }
    }

    @Test
    fun `enabled setting fails startup when credentials missing`() {
        runner.withPropertyValues("recare.sms.enabled=true").run { context -> assertNotNull(context.startupFailure) }
    }

    @Test
    fun `invalid API credentials and sender number are rejected`() {
        val invalid = listOf(
            SmsProperties(enabled = true, apiKey = "", apiSecret = "secret", senderNumber = "0212345678"),
            SmsProperties(enabled = true, apiKey = "key", apiSecret = "", senderNumber = "0212345678"),
            SmsProperties(enabled = true, apiKey = "key", apiSecret = "secret", senderNumber = "02-1234-5678")
        )
        invalid.forEach { assertFailsWith<IllegalArgumentException> { it.validate() } }
    }
}
