package com.recare.auth.sms

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import java.time.Duration
import kotlin.test.*

class SensHttpConfigTest {
    private val runner = ApplicationContextRunner().withUserConfiguration(SensHttpConfig::class.java)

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
    fun `enabled setting binds credentials and durations without contacting SENS`() {
        runner.withPropertyValues("recare.sms.enabled=true", "recare.sms.provider=SENS", "recare.sms.sens.service-id=ncp:sms:kr:123:test",
            "recare.sms.sens.access-key=test-access", "recare.sms.sens.secret-key=test-secret",
            "recare.sms.sens.from=0212345678", "recare.sms.sens.connect-timeout=3s", "recare.sms.sens.read-timeout=5s"
        ).run { context ->
            assertNull(context.startupFailure)
            assertIs<SensSmsSender>(context.getBean(SmsSender::class.java))
            val properties = context.getBean(SmsProperties::class.java)
            assertEquals(Duration.ofSeconds(3), properties.sens.connectTimeout)
            assertEquals(Duration.ofSeconds(5), properties.sens.readTimeout)
            assertFalse(properties.sens.toString().contains("test-secret"))
        }
    }

    @Test
    fun `solapi provider binds credentials without contacting SOLAPI`() {
        runner.withPropertyValues("recare.sms.enabled=true", "recare.sms.provider=SOLAPI",
            "recare.sms.solapi.api-key=test-key", "recare.sms.solapi.api-secret=test-secret",
            "recare.sms.solapi.from=0212345678"
        ).run { context ->
            assertNull(context.startupFailure)
            assertIs<SolapiSmsSender>(context.getBean(SmsSender::class.java))
            assertFalse(context.getBean(SmsProperties::class.java).solapi.toString().contains("test-secret"))
        }
    }

    @Test
    fun `enabled setting fails startup when credentials missing`() {
        runner.withPropertyValues("recare.sms.enabled=true").run { context -> assertNotNull(context.startupFailure) }
    }

    @Test
    fun `invalid sender service path and nonpositive timeouts are rejected`() {
        val invalid = listOf(
            SmsProperties.Sens("bad/path", "access", "secret", "0212345678"),
            SmsProperties.Sens("valid", "access", "secret", "02-1234-5678"),
            SmsProperties.Sens("valid", "access", "secret", "0212345678", Duration.ZERO),
            SmsProperties.Sens("valid", "access", "secret", "0212345678", readTimeout = Duration.ofSeconds(-1))
        )
        invalid.forEach { assertFailsWith<IllegalArgumentException> { it.validate() } }
    }
}
