package com.recare.auth.service

import com.recare.auth.domain.*
import com.recare.auth.dto.EmailVerifySendRequest
import com.recare.auth.dto.VerifySendRequest
import com.recare.auth.jwt.JwtTokenProvider
import com.recare.auth.repository.UserSessionRepository
import com.recare.auth.repository.VerificationCodeRepository
import com.recare.auth.sms.*
import com.recare.user.repository.TermsAgreementRepository
import com.recare.user.repository.UserNotificationSettingsRepository
import com.recare.user.repository.UserRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mockito.mock
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.time.*
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@ExtendWith(OutputCaptureExtension::class)
class AuthServiceSmsTest {
    @Autowired private lateinit var repository: VerificationCodeRepository
    @Autowired private lateinit var transactionManager: PlatformTransactionManager
    private val initial = Instant.parse("2026-10-12T03:00:00Z")
    private lateinit var clock: MutableClock
    private val phone = "01012345678"
    private val purpose = VerificationPurpose.SIGNUP

    @BeforeEach
    fun setup() {
        repository.deleteAll()
        clock = MutableClock(initial)
    }

    private fun auth(sender: SmsSender) = AuthService(
        mock(UserRepository::class.java), mock(UserSessionRepository::class.java),
        mock(PasswordEncoder::class.java), mock(JwtTokenProvider::class.java), repository,
        SmsVerificationService(repository, sender, transactionManager, clock),
        mock(TermsAgreementRepository::class.java), mock(UserNotificationSettingsRepository::class.java)
    )

    @Test
    fun `normalizes phone saves sent six digits with five minute expiry and no sensitive logs`(output: CapturedOutput) {
        var sentCode = ""
        auth(SmsSender { target, code ->
            assertEquals(phone, target)
            sentCode = code
            assertTrue(code.matches(Regex("[0-9]{6}")))
            SmsAcceptance("request-test")
        }).sendVerificationCode(VerifySendRequest("010-1234-5678"))
        val stored = repository.findAll().single()
        assertEquals(sentCode, stored.code)
        assertEquals(LocalDateTime.ofInstant(initial, ZoneOffset.UTC), stored.createdAt)
        assertEquals(stored.createdAt.plusMinutes(5), stored.expiresAt)
        assertEquals(phone, stored.target)
        assertEquals(VerificationType.PHONE, stored.type)
        assertFalse(stored.isVerified)
        assertFalse(output.all.contains(phone))
        assertFalse(output.all.contains(sentCode))
    }

    @Test
    fun `59 seconds is limited but exactly 60 seconds is allowed`() {
        val sends = AtomicInteger()
        val auth = auth(SmsSender { _, _ -> sends.incrementAndGet(); SmsAcceptance("request-test") })
        auth.sendVerificationCode(VerifySendRequest(phone))
        clock.current = initial.plusMillis(59500)
        assertEquals(1, assertFailsWith<SmsRateLimitException> { auth.sendVerificationCode(VerifySendRequest("010-1234-5678")) }.retryAfterSeconds)
        clock.current = initial.plusSeconds(60)
        auth.sendVerificationCode(VerifySendRequest(phone))
        assertEquals(2, sends.get())
        assertEquals(2, repository.count())
    }

    @Test
    fun `purposes and phone numbers have independent limits`() {
        val auth = auth(SmsSender { _, _ -> SmsAcceptance("request-test") })
        auth.sendVerificationCode(VerifySendRequest(phone))
        auth.sendVerificationCode(VerifySendRequest(phone, VerificationPurpose.FIND_ID))
        auth.sendVerificationCode(VerifySendRequest("01087654321"))
        assertEquals(3, repository.count())
    }

    @Test
    fun `sender failure rolls back flushed code and preserves previous code`() {
        val previous = repository.saveAndFlush(VerificationCode(target = phone, type = VerificationType.PHONE,
            purpose = purpose, code = "987654", createdAt = LocalDateTime.now(clock).minusSeconds(61),
            expiresAt = LocalDateTime.now(clock).plusMinutes(4)))
        val failing = auth(SmsSender { _, _ -> throw SmsDeliveryException(SmsFailureReason.TRANSPORT) })
        assertFailsWith<SmsDeliveryException> { failing.sendVerificationCode(VerifySendRequest(phone)) }
        assertEquals(previous.id, repository.findAll().single().id)
        auth(SmsSender { _, _ -> SmsAcceptance("retry-request") }).sendVerificationCode(VerifySendRequest(phone))
        assertEquals(2, repository.count())
    }

    @Test
    fun `disabled sender leaves no saved verification code`() {
        assertEquals(SmsFailureReason.DISABLED, assertFailsWith<SmsDeliveryException> {
            auth(DisabledSmsSender()).sendVerificationCode(VerifySendRequest(phone))
        }.reason)
        assertEquals(0, repository.count())
    }

    @Test
    fun `invalid raw phone is rejected before normalization or sending`() {
        val auth = auth(SmsSender { _, _ -> fail("must not send") })
        assertFailsWith<IllegalArgumentException> { auth.sendVerificationCode(VerifySendRequest("bad-$phone")) }
        assertEquals(0, repository.count())
    }

    @Test
    fun `concurrent first requests share one send and one committed code`() {
        val sends = AtomicInteger()
        val auth = auth(SmsSender { _, _ -> sends.incrementAndGet(); SmsAcceptance("concurrent-request") })
        val pool = Executors.newFixedThreadPool(8)
        val barrier = CyclicBarrier(8)
        try {
            val results = (1..8).map {
                pool.submit<Boolean> {
                    barrier.await(5, TimeUnit.SECONDS)
                    try {
                        auth.sendVerificationCode(VerifySendRequest(if (it % 2 == 0) phone else "010-1234-5678"))
                        true
                    } catch (_: SmsRateLimitException) { false }
                }
            }.map { it.get(10, TimeUnit.SECONDS) }
            assertEquals(1, results.count { it })
            assertEquals(1, sends.get())
            assertEquals(1, repository.count())
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun `email retains original issuance without calling SMS or applying SMS cooldown`() {
        val auth = auth(SmsSender { _, _ -> fail("email must not use SMS") })
        repeat(2) { auth.sendEmailVerificationCode(EmailVerifySendRequest("test@example.test")) }
        val stored = repository.findAll()
        assertEquals(2, stored.size)
        assertTrue(stored.all { it.type == VerificationType.EMAIL && it.code.matches(Regex("[0-9]{6}")) })
    }

    private class MutableClock(@Volatile var current: Instant) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = Clock.fixed(current, zone)
        override fun instant(): Instant = current
    }
}
