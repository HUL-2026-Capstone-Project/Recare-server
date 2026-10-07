package com.recare.auth.controller

import com.recare.auth.dto.*
import com.recare.auth.security.CustomUserDetails
import com.recare.auth.service.AuthService
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val authService: AuthService
) {

    // ---------- 가입 / 로그인 ----------

    /** 아이디 중복 확인 */
    @GetMapping("/check-id")
    fun checkLoginId(@RequestParam loginId: String): LoginIdAvailabilityResponse =
        authService.checkLoginIdAvailability(loginId)

    @PostMapping("/signup")
    fun signUp(@Valid @RequestBody request: SignUpRequest): AuthResponse =
        authService.signUp(request)

    @PostMapping("/signin")
    fun signIn(@Valid @RequestBody request: LoginRequest): AuthResponse =
        authService.signIn(request)

    @PostMapping("/logout")
    fun logout(@Valid @RequestBody request: TokenRefreshRequest) =
        authService.logout(request)

    @PostMapping("/token/refresh")
    fun refreshToken(@Valid @RequestBody request: TokenRefreshRequest): TokenRefreshResponse =
        authService.refreshToken(request)

    @PutMapping("/password")
    fun changePassword(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @Valid @RequestBody request: PasswordChangeRequest
    ) = authService.changePassword(userDetails.user.id, request)

    // ---------- 본인인증 ----------

    @PostMapping("/verify/send")
    fun sendVerificationCode(@Valid @RequestBody request: VerifySendRequest) =
        authService.sendVerificationCode(request)

    @PostMapping("/verify/check")
    fun checkVerificationCode(@Valid @RequestBody request: VerifyCheckRequest): VerifyCheckResponse =
        authService.checkVerificationCode(request)

    @PostMapping("/email/verify/send")
    fun sendEmailVerificationCode(@Valid @RequestBody request: EmailVerifySendRequest) =
        authService.sendEmailVerificationCode(request)

    @PostMapping("/email/verify/check")
    fun checkEmailVerificationCode(@Valid @RequestBody request: EmailVerifyCheckRequest): VerifyCheckResponse =
        authService.checkEmailVerificationCode(request)

    // ---------- 아이디 찾기 ----------

    @PostMapping("/find-id/phone")
    fun findIdByPhone(@Valid @RequestBody request: FindIdByPhoneRequest): FindIdResponse =
        authService.findIdByPhone(request)

    @PostMapping("/find-id/email")
    fun findIdByEmail(@Valid @RequestBody request: FindIdByEmailRequest): FindIdResponse =
        authService.findIdByEmail(request)

    // ---------- 비밀번호 재설정 ----------

    @PostMapping("/password/reset/verify/phone")
    fun verifyPasswordResetByPhone(
        @Valid @RequestBody request: PasswordResetVerifyByPhoneRequest
    ): PasswordResetTokenResponse = authService.verifyPasswordResetByPhone(request)

    @PostMapping("/password/reset/verify/email")
    fun verifyPasswordResetByEmail(
        @Valid @RequestBody request: PasswordResetVerifyByEmailRequest
    ): PasswordResetTokenResponse = authService.verifyPasswordResetByEmail(request)

    @PostMapping("/password/reset")
    fun resetPassword(@Valid @RequestBody request: PasswordResetRequest) =
        authService.resetPassword(request)
}
