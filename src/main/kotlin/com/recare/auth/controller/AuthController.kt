package com.recare.auth.controller

import com.recare.auth.dto.AuthResponse
import com.recare.auth.dto.LoginRequest
import com.recare.auth.dto.SignUpRequest
import com.recare.auth.service.AuthService
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val authService: AuthService
) {

    @PostMapping("/signup")
    fun signUp(
        @Valid @RequestBody request: SignUpRequest
    ): AuthResponse {
        return authService.signUp(request)
    }

    @PostMapping("/signin")
    fun login(
        @Valid @RequestBody request: LoginRequest
    ): AuthResponse {
        return authService.login(request)
    }
}