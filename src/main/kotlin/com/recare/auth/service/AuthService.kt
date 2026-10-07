package com.recare.auth.service

import com.recare.auth.domain.UserSession
import com.recare.auth.dto.AuthResponse
import com.recare.common.exception.UnauthorizedException
import com.recare.auth.dto.LoginRequest
import com.recare.auth.dto.PasswordChangeRequest
import com.recare.auth.dto.SignUpRequest
import com.recare.auth.dto.TokenRefreshRequest
import com.recare.auth.dto.TokenRefreshResponse
import com.recare.auth.jwt.JwtTokenProvider
import com.recare.auth.repository.UserSessionRepository
import com.recare.user.domain.User
import com.recare.user.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import com.recare.auth.domain.VerificationCode
import com.recare.auth.dto.VerifyCheckRequest
import com.recare.auth.dto.VerifyCheckResponse
import com.recare.auth.dto.VerifySendRequest
import com.recare.auth.repository.VerificationCodeRepository
import kotlin.random.Random

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val userSessionRepository: UserSessionRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtTokenProvider: JwtTokenProvider,
    private val verificationCodeRepository: VerificationCodeRepository
) {

    @Transactional
    fun signUp(request: SignUpRequest): AuthResponse {
        if (userRepository.existsByPhone(request.phone)) {
            throw IllegalArgumentException("이미 가입된 전화번호입니다.")
        }

        val verificationCode = verificationCodeRepository
            .findTopByPhoneOrderByCreatedAtDesc(request.phone)
            ?: throw IllegalArgumentException("전화번호 인증이 필요합니다.")

        if (!verificationCode.isVerified) {
            throw IllegalArgumentException("전화번호 인증이 완료되지 않았습니다.")
        }

        val user = User(
            name = request.name,
            phone = request.phone,
            passwordHash = passwordEncoder.encode(request.password)!!,
            gender = request.gender,
            isVerified = true
        )

        val savedUser = userRepository.save(user)

        val accessToken = jwtTokenProvider.createToken(savedUser.id)
        val refreshToken = jwtTokenProvider.createRefreshToken(savedUser.id)

        saveRefreshToken(savedUser.id, refreshToken)

        return AuthResponse(
            accessToken = accessToken,
            refreshToken = refreshToken
        )
    }

    @Transactional
    fun signIn(request: LoginRequest): AuthResponse {
        // 전화번호 존재 여부가 드러나지 않도록 두 경우 모두 같은 메시지로 응답한다.
        val user = userRepository.findByPhone(request.phone)
            ?: throw UnauthorizedException("전화번호 또는 비밀번호가 일치하지 않습니다.")

        if (!passwordEncoder.matches(request.password, user.passwordHash)) {
            throw UnauthorizedException("전화번호 또는 비밀번호가 일치하지 않습니다.")
        }

        val accessToken = jwtTokenProvider.createToken(user.id)
        val refreshToken = jwtTokenProvider.createRefreshToken(user.id)

        saveRefreshToken(user.id, refreshToken)

        return AuthResponse(
            accessToken = accessToken,
            refreshToken = refreshToken
        )
    }

    @Transactional
    fun logout(request: TokenRefreshRequest) {
        userSessionRepository.deleteByRefreshToken(request.refreshToken)
    }

    @Transactional
    fun refreshToken(request: TokenRefreshRequest): TokenRefreshResponse {
        val refreshToken = request.refreshToken

        if (!jwtTokenProvider.validateToken(refreshToken)) {
            throw IllegalArgumentException("유효하지 않은 리프레시 토큰입니다.")
        }

        val session = userSessionRepository.findByRefreshToken(refreshToken)
            ?: throw IllegalArgumentException("저장된 세션이 없습니다.")

        if (session.expiresAt.isBefore(LocalDateTime.now())) {
            userSessionRepository.delete(session)
            throw IllegalArgumentException("만료된 리프레시 토큰입니다.")
        }

        val userId = jwtTokenProvider.getUserId(refreshToken)
        val accessToken = jwtTokenProvider.createToken(userId)

        return TokenRefreshResponse(
            accessToken = accessToken,
            tokenType = "Bearer"
        )
    }

    @Transactional
    fun changePassword(userId: Long, request: PasswordChangeRequest) {
        val user = userRepository.findById(userId)
            .orElseThrow { IllegalArgumentException("사용자를 찾을 수 없습니다.") }

        if (!passwordEncoder.matches(request.currentPassword, user.passwordHash)) {
            throw IllegalArgumentException("현재 비밀번호가 일치하지 않습니다.")
        }

        user.passwordHash = passwordEncoder.encode(request.newPassword)!!

        // 비밀번호 변경 후 기존 세션 전부 만료
        userSessionRepository.deleteAllByUserId(userId)
    }

    private fun saveRefreshToken(userId: Long, refreshToken: String) {
        val session = UserSession(
            userId = userId,
            refreshToken = refreshToken,
            expiresAt = LocalDateTime.now().plusDays(14)
        )

        userSessionRepository.save(session)
    }

    @Transactional
    fun sendVerificationCode(request: VerifySendRequest) {
        val code = Random.nextInt(100000, 999999).toString()

        val verificationCode = VerificationCode(
            phone = request.phone,
            code = code,
            expiresAt = LocalDateTime.now().plusMinutes(5)
        )

        verificationCodeRepository.save(verificationCode)

        // MVP mock: 실제 SMS 대신 서버 로그 출력
        println("[인증번호] phone=${request.phone}, code=$code")
    }

    @Transactional
    fun checkVerificationCode(request: VerifyCheckRequest): VerifyCheckResponse {
        val verificationCode = verificationCodeRepository
            .findTopByPhoneOrderByCreatedAtDesc(request.phone)
            ?: throw IllegalArgumentException("인증번호를 먼저 발송해주세요.")

        if (verificationCode.expiresAt.isBefore(LocalDateTime.now())) {
            throw IllegalArgumentException("인증번호가 만료되었습니다.")
        }

        if (verificationCode.code != request.code) {
            throw IllegalArgumentException("인증번호가 일치하지 않습니다.")
        }

        verificationCode.isVerified = true

        return VerifyCheckResponse(verified = true)
    }
}