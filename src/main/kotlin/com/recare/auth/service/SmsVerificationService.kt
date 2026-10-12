package com.recare.auth.service

import com.recare.auth.domain.VerificationCode
import com.recare.auth.domain.VerificationPurpose
import com.recare.auth.domain.VerificationType
import com.recare.auth.repository.VerificationCodeRepository
import com.recare.auth.sms.*
import com.recare.common.PhoneNumber
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.dao.DataAccessException
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.TransactionException
import org.springframework.transaction.support.TransactionTemplate
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

@Service
class SmsVerificationService(
    private val repository: VerificationCodeRepository,
    private val sender: SmsSender,
    transactionManager: PlatformTransactionManager,
    @Qualifier("smsClock") private val clock: Clock
) {
    private val random = SecureRandom()
    private val log = LoggerFactory.getLogger(javaClass)
    // 개수 고정으로 번호별 잠금 Map의 메모리 증가를 피한다. 다중 JVM 잠금은 별도 과제.
    private val locks = Array(256) { ReentrantLock() }
    private val transaction = TransactionTemplate(transactionManager).apply {
        propagationBehavior = TransactionDefinition.PROPAGATION_REQUIRES_NEW
    }

    fun send(rawPhone: String, purpose: VerificationPurpose) {
        require(rawPhone.matches(Regex(PhoneNumber.PATTERN))) { PhoneNumber.MESSAGE }
        val phone = PhoneNumber.normalize(rawPhone)
        val lock = locks[(31 * phone.hashCode() + purpose.ordinal).and(Int.MAX_VALUE) % locks.size]
        lock.withLock {
            try {
                // 잠금은 트랜잭션 커밋/롤백까지 유지한다. 첫 요청도 다음 요청과 직렬화된다.
                transaction.executeWithoutResult {
                    val now = LocalDateTime.now(clock)
                    val latest = repository.findTopByTargetAndTypeAndPurposeOrderByCreatedAtDesc(phone, VerificationType.PHONE, purpose)
                    if (latest != null) {
                        val remaining = Duration.between(now, latest.createdAt.plusSeconds(60))
                        if (!remaining.isNegative && !remaining.isZero) {
                            throw SmsRateLimitException((remaining.seconds + if (remaining.nano > 0) 1 else 0).coerceAtLeast(1))
                        }
                    }
                    val code = (100000 + random.nextInt(900000)).toString()
                    // 먼저 flush해서 DB 오류로 불필요한 발송을 하는 경우를 줄인다. 원자성을 보장하지는 않는다.
                    repository.saveAndFlush(VerificationCode(
                        target = phone, type = VerificationType.PHONE, purpose = purpose,
                        code = code, expiresAt = now.plusMinutes(5), createdAt = now
                    ))
                    val accepted = sender.send(phone, code)
                    // 개인정보/코드/키/공급자 본문은 출력하지 않는다. DB 커밋 성공 또는 수신 완료를 뜻하지 않는다.
                    log.info("SENS request accepted: requestId={}", accepted.requestId)
                }
            } catch (_: DataAccessException) {
                throw SmsDeliveryException(SmsFailureReason.PERSISTENCE)
            } catch (_: TransactionException) {
                throw SmsDeliveryException(SmsFailureReason.PERSISTENCE)
            }
        }
    }
}
