package com.recare.auth.service

import com.recare.auth.dto.AuthResponse
import com.recare.auth.dto.LoginRequest
import com.recare.auth.dto.SignUpRequest
import com.recare.auth.jwt.JwtTokenProvider
import com.recare.user.domain.User
import com.recare.user.repository.UserRepository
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