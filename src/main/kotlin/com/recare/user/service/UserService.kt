package com.recare.user.service

import com.recare.user.domain.PushToken
import com.recare.user.domain.TermsAgreement
import com.recare.user.domain.User
import com.recare.user.dto.FcmTokenRequest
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
    private val termsAgreementRepository: TermsAgreementRepository
) {

    @Transactional(readOnly = true)
    fun getMyProfile(userId: Long): UserResponse {
        val user = getUser(userId)
        return UserResponse.from(user)
    }

    @Transactional
    fun updateProfile(userId: Long, request: UserUpdateRequest): UserResponse {
        val user = getUser(userId)

        request.name?.let { user.name = it }
        request.gender?.let { user.gender = it }
        request.address?.let { user.address = it }
        request.workAddress?.let { user.workAddress = it }
        request.jobType?.let { user.jobType = it }
        request.workerType?.let { user.workerType = it }
        request.language?.let { user.language = it }

        user.updatedAt = LocalDateTime.now()

        return UserResponse.from(user)
    }

    @Transactional
    fun deleteUser(userId: Long) {
        val user = getUser(userId)

        pushTokenRepository.deleteAllByUserId(userId)
        termsAgreementRepository.deleteAllByUserId(userId)

        userRepository.delete(user)
    }

    @Transactional
    fun registerFcmToken(userId: Long, request: FcmTokenRequest) {
        val user = getUser(userId)

        val existingToken = pushTokenRepository.findByToken(request.token)

        if (existingToken != null) {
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
            termsType = request.termsType,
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