package com.recare.auth.service

import com.recare.auth.domain.VerificationPurpose
import com.recare.auth.repository.VerificationCodeRepository
import com.recare.auth.sms.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.stubbing.Answer
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.TransactionStatus
import org.springframework.transaction.TransactionSystemException
import org.springframework.transaction.support.SimpleTransactionStatus
import java.time.Clock
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*

class SmsTransactionFailureTest {
    @Test
    fun `database flush failure prevents external sending and hides database details`() {
        val repository = mock(VerificationCodeRepository::class.java, Answer { invocation ->
            if (invocation.method.name == "saveAndFlush") throw DataIntegrityViolationException("private DB details")
            null
        })
        val manager = TestTransactionManager()
        val service = SmsVerificationService(repository, SmsSender { _, _ -> fail("must not send") }, manager, Clock.systemUTC())
        val ex = assertFailsWith<SmsDeliveryException> { service.send("01012345678", VerificationPurpose.SIGNUP) }
        assertEquals(SmsFailureReason.PERSISTENCE, ex.reason)
        assertNull(ex.cause)
        assertFalse(ex.stackTraceToString().contains("private DB details"))
        assertEquals(1, manager.rollbacks)
    }

    @Test
    fun `commit failure after acceptance reports failure but cannot undo external send`() {
        val repository = mock(VerificationCodeRepository::class.java, Answer { invocation ->
            if (invocation.method.name == "saveAndFlush") invocation.arguments[0] else null
        })
        val sends = AtomicInteger()
        val service = SmsVerificationService(repository, SmsSender { _, _ ->
            sends.incrementAndGet()
            SmsAcceptance("accepted-before-commit-failure")
        }, TestTransactionManager(failCommit = true), Clock.systemUTC())
        val ex = assertFailsWith<SmsDeliveryException> { service.send("01012345678", VerificationPurpose.SIGNUP) }
        assertEquals(SmsFailureReason.PERSISTENCE, ex.reason)
        assertNull(ex.cause)
        assertEquals(1, sends.get())
    }

    private class TestTransactionManager(private val failCommit: Boolean = false) : PlatformTransactionManager {
        var rollbacks = 0
        override fun getTransaction(definition: TransactionDefinition?): TransactionStatus = SimpleTransactionStatus()
        override fun commit(status: TransactionStatus) {
            if (failCommit) throw TransactionSystemException("private commit details")
        }
        override fun rollback(status: TransactionStatus) { rollbacks++ }
    }
}
