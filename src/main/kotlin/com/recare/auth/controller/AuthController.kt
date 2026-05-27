package com.recare.auth.controller

import com.recare.auth.dto.AuthResponse
import com.recare.auth.dto.LoginRequest
import com.recare.auth.dto.PasswordChangeRequest
import com.recare.auth.dto.SignUpRequest
import com.recare.auth.dto.TokenRefreshRequest
import com.recare.auth.dto.TokenRefreshResponse
import com.recare.auth.security.CustomUserDetails
import com.recare.auth.service.AuthService
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*
import com.recare.auth.dto.VerifyCheckRequest
import com.recare.auth.dto.VerifyCheckResponse
import com.recare.auth.dto.VerifySendRequest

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
    fun signIn(
        @Valid @RequestBody request: LoginRequest
    ): AuthResponse {
        return authService.signIn(request)
    }

    @PostMapping("/logout")
    fun logout(
        @Valid @RequestBody request: TokenRefreshRequest
    ) {
        authService.logout(request)
    }

    @PostMapping("/token/refresh")
    fun refreshToken(
        @Valid @RequestBody request: TokenRefreshRequest
    ): TokenRefreshResponse {
        return authService.refreshToken(request)
    }

    @PutMapping("/password")
    fun changePassword(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @Valid @RequestBody request: PasswordChangeRequest
    ) {
        authService.changePassword(
            userId = userDetails.user.id,
            request = request
        )
    }

    @PostMapping("/verify/send")
    fun sendVerificationCode(
        @Valid @RequestBody request: VerifySendRequest
    ) {
        authService.sendVerificationCode(request)
    }

    @PostMapping("/verify/check")
    fun checkVerificationCode(
        @Valid @RequestBody request: VerifyCheckRequest
    ): VerifyCheckResponse {
        return authService.checkVerificationCode(request)
    }
}