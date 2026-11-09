package com.recare.user.service

import jakarta.persistence.EntityManager
import com.recare.accident.repository.CaseDocumentRepository
import com.recare.accident.service.DocumentStorage
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager

/**
 * 회원 탈퇴. 사용자와 그 사용자가 만든 데이터를 **전부 지운다** (hard delete).
 *
 * 산재 케이스·진단 답변은 건강 정보라 탈퇴 후 남겨둘 이유가 없다. 법정 보관 의무가 있는
 * 데이터(결제 등)가 생기면 그 테이블만 따로 처리한다.
 *
 * 외래키 순서대로 자식부터 지운다. 하나라도 실패하면 트랜잭션 전체가 롤백되어
 * "반쯤 지워진 계정" 이 남지 않는다. 새 테이블이 users·accident_cases·diagnosis_sessions 를
 * 참조하게 되면 여기에도 추가해야 한다 — 빠지면 외래키 오류로 탈퇴가 실패한다.
 *
 */
@Service
class UserWithdrawalService(
    private val em: EntityManager,
    private val caseDocumentRepository: CaseDocumentRepository,
    private val documentFileStorage: DocumentStorage
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun withdraw(userId: Long) {
        val documentKeys = caseDocumentRepository.findAllByAccidentCaseUserId(userId).map { it.storageKey }
        val cases = "select c.id from AccidentCase c where c.user.id = :userId"
        val statements = listOf(
            // 케이스 하위 — 할 일이 서류·타임라인을 참조하므로 가장 먼저
            "delete from CaseTodo t where t.accidentCase.id in ($cases)",
            "delete from BenefitCalculationHistory h where h.benefit.id in " +
                "(select b.id from BenefitTemporaryDisability b where b.accidentCase.id in ($cases))",
            "delete from BenefitTemporaryDisability b where b.accidentCase.id in ($cases)",
            "delete from CaseTimeline t where t.accidentCase.id in ($cases)",
            "delete from CaseDocument d where d.accidentCase.id in ($cases)",
            "delete from CaseHospital h where h.accidentCase.id in ($cases)",
            "delete from CaseBranchInfo b where b.accidentCase.id in ($cases)",
            "delete from AccidentCase c where c.user.id = :userId",
            // 케이스가 진단 세션을 참조하므로 케이스 다음에
            "delete from DiagnosisAnswer a where a.session.id in " +
                "(select s.id from DiagnosisSession s where s.user.id = :userId)",
            "delete from DiagnosisSession s where s.user.id = :userId",
            // 계정 부속
            "delete from Notification n where n.user.id = :userId",
            "delete from UserNotificationSettings s where s.user.id = :userId",
            "delete from PushToken p where p.user.id = :userId",
            "delete from TermsAgreement t where t.user.id = :userId",
            "delete from UserSession s where s.userId = :userId",
            "delete from User u where u.id = :userId"
        )
        val deleted = statements.sumOf { em.createQuery(it).setParameter("userId", userId).executeUpdate() }
        TransactionSynchronizationManager.registerSynchronization(object : TransactionSynchronization {
            override fun afterCommit() {
                documentKeys.forEach { key ->
                    runCatching { documentFileStorage.delete(key) }
                        .onFailure { log.warn("회원 탈퇴 후 서류 파일 삭제 실패: userId={}, key={}", userId, key, it) }
                }
            }
        })
        log.info("회원 탈퇴: userId={} 삭제 행 {}건", userId, deleted)
    }
}
