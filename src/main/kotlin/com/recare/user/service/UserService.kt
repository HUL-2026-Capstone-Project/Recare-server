package com.recare.user.service

import com.recare.accident.domain.CaseStatus
import com.recare.accident.repository.AccidentCaseRepository
import com.recare.accident.repository.CaseDocumentRepository
import com.recare.notification.repository.NotificationRepository
import com.recare.user.domain.PushToken
import com.recare.user.domain.TermsAgreement
import com.recare.user.domain.User
import com.recare.user.dto.FcmTokenRequest
import com.recare.user.dto.MyStatsResponse
import com.recare.user.dto.TermsAgreementRequest
import com.recare.user.dto.TermsAgreementResponse
import com.recare.user.dto.UserResponse
import com.recare.user.dto.UserUpdateRequest
import com.recare.user.repository.PushTokenRepository
import com.recare.user.repository.TermsAgreementRepository
import com.recare.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class UserService(
    private val userRepository: UserRepository,
    private val pushTokenRepository: PushTokenRepository,
    private val termsAgreementRepository: TermsAgreementRepository,
    private val userWithdrawalService: UserWithdrawalService,
    private val caseRepository: AccidentCaseRepository,
    private val caseDocumentRepository: CaseDocumentRepository,
    private val notificationRepository: NotificationRepository
) {

    @Transactional(readOnly = true)
    fun getMyProfile(userId: Long): UserResponse {
        val user = getUser(userId)
        return UserResponse.from(user)
    }

    /** 마이페이지 숫자. notificationCount 는 읽지 않은 알림 수다. */
    @Transactional(readOnly = true)
    fun getMyStats(userId: Long) = MyStatsResponse(
        activeCaseCount = caseRepository.countByUserIdAndStatusNot(userId, CaseStatus.CLOSED),
        submittedDocumentCount = caseDocumentRepository.countByAccidentCaseUserId(userId),
        notificationCount = notificationRepository.countUnreadByUserId(userId)
    )

    @Transactional
    fun updateProfile(userId: Long, request: UserUpdateRequest): UserResponse {
        val user = getUser(userId)

        request.name?.let { user.name = it }
        request.gender?.let { user.gender = it }
        request.language?.let { user.language = it }
        request.address?.let { user.address = it }
        request.carrier?.let { user.carrier = it }
        request.email?.let { user.email = it }

        user.updatedAt = LocalDateTime.now()

        return UserResponse.from(user)
    }

    /** 회원 탈퇴. 케이스·진단·세션까지 전부 지운다. 상세는 [UserWithdrawalService]. */
    @Transactional
    fun deleteUser(userId: Long) {
        getUser(userId)
        userWithdrawalService.withdraw(userId)
    }

    @Transactional
    fun registerFcmToken(userId: Long, request: FcmTokenRequest) {
        val user = getUser(userId)

        val existingToken = pushTokenRepository.findByToken(request.token)

        if (existingToken != null) {
            // 같은 기기에서 다른 계정으로 로그인하면 토큰 주인을 지금 사용자로 옮긴다.
            // 안 옮기면 이전 계정의 알림이 이 기기로 간다.
            existingToken.user = user
            existingToken.isActive = true
            existingToken.deviceType = request.deviceType
            existingToken.updatedAt = LocalDateTime.now()
            return
        }

        val pushToken = PushToken(
            user = user,
            token = request.token,
            deviceType = request.deviceType,
            isActive = true
        )

        pushTokenRepository.save(pushToken)
    }

    @Transactional
    fun deleteFcmToken(userId: Long, request: FcmTokenRequest) {
        val token = pushTokenRepository.findByUserIdAndToken(userId, request.token)
            ?: throw IllegalArgumentException("등록된 FCM 토큰을 찾을 수 없습니다.")

        token.isActive = false
        token.updatedAt = LocalDateTime.now()
    }

    @Transactional
    fun saveTermsAgreement(userId: Long, request: TermsAgreementRequest) {
        val user = getUser(userId)

        val agreement = TermsAgreement(
            user = user,
            termsType = request.termsType.name,
            termsVersion = request.termsVersion,
            agreedAt = LocalDateTime.now()
        )

        termsAgreementRepository.save(agreement)
    }

    @Transactional(readOnly = true)
    fun getTermsAgreements(userId: Long): List<TermsAgreementResponse> {
        return termsAgreementRepository.findAllByUserId(userId)
            .map { TermsAgreementResponse.from(it) }
    }

    private fun getUser(userId: Long): User {
        return userRepository.findById(userId)
            .orElseThrow { IllegalArgumentException("사용자를 찾을 수 없습니다.") }
    }
}
