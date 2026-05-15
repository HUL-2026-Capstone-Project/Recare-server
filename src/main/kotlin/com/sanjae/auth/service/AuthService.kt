package com.sanjae.auth.service

import com.sanjae.auth.dto.AuthResponse
import com.sanjae.auth.dto.LoginRequest
import com.sanjae.auth.dto.SignUpRequest
import com.sanjae.auth.jwt.JwtTokenProvider
import com.sanjae.user.domain.User
import com.sanjae.user.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional


@Service
class AuthService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtTokenProvider: JwtTokenProvider
) {

    @Transactional
    fun signUp(request: SignUpRequest): AuthResponse {
        if (userRepository.existsByPhone(request.phone)) {
            throw IllegalArgumentException("이미 가입된 전화번호입니다.")
        }

        val encodedPassword = passwordEncoder.encode(request.password)
            ?: throw IllegalStateException("비밀번호 암호화에 실패했습니다.")

        val user = User(
            name = request.name,
            phone = request.phone,
            passwordHash = encodedPassword,
            gender = request.gender,
            address = request.address,
            workAddress = request.workAddress,
            jobType = request.jobType,
            workerType = request.workerType
        )

        val savedUser = userRepository.save(user)
        val token = jwtTokenProvider.createToken(savedUser.id)

        return AuthResponse(accessToken = token)
    }

    @Transactional(readOnly = true)
    fun login(request: LoginRequest): AuthResponse {
        val user = userRepository.findByPhone(request.phone)
            ?: throw IllegalArgumentException("가입되지 않은 전화번호입니다.")

        if (!passwordEncoder.matches(request.password, user.passwordHash)) {
            throw IllegalArgumentException("비밀번호가 일치하지 않습니다.")
        }

        val token = jwtTokenProvider.createToken(user.id)

        return AuthResponse(accessToken = token)
    }
}