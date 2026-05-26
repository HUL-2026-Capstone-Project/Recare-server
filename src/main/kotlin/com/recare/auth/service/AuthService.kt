package com.recare.auth.service

import com.recare.auth.domain.UserSession
import com.recare.auth.dto.AuthResponse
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

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val userSessionRepository: UserSessionRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtTokenProvider: JwtTokenProvider
) {

    @Transactional
    fun signUp(request: SignUpRequest): AuthResponse {
        if (userRepository.existsByPhone(request.phone)) {
            throw IllegalArgumentException("이미 가입된 전화번호입니다.")
        }

        val user = User(
            name = request.name,
            phone = request.phone,
            passwordHash = passwordEncoder.encode(request.password)!!,
            gender = request.gender,
            address = request.address,
            workAddress = request.workAddress,
            jobType = request.jobType,
            workerType = request.workerType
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
        val user = userRepository.findByPhone(request.phone)
            ?: throw IllegalArgumentException("가입되지 않은 전화번호입니다.")

        if (!passwordEncoder.matches(request.password, user.passwordHash)) {
            throw IllegalArgumentException("비밀번호가 일치하지 않습니다.")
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
}