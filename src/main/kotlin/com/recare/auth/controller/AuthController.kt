package com.recare.auth.controller

import com.recare.auth.dto.*
import com.recare.auth.security.CustomUserDetails
import com.recare.auth.service.AuthService
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import io.swagger.v3.oas.annotations.security.SecurityRequirements
import org.springframework.web.bind.annotation.*

@Tag(name = "Auth", description = "회원가입 · 로그인 · 본인인증 · 아이디/비밀번호 찾기")
@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val authService: AuthService
) {

    // ---------- 가입 / 로그인 ----------

    /** 아이디 중복 확인 */
    @Operation(summary = "아이디 중복 확인")
    @SecurityRequirements
    @GetMapping("/check-id")
    fun checkLoginId(@RequestParam loginId: String): LoginIdAvailabilityResponse =
        authService.checkLoginIdAvailability(loginId)

    @Operation(summary = "회원가입 (휴대폰 인증 선행 필요)")
    @SecurityRequirements
    @PostMapping("/signup")
    fun signUp(@Valid @RequestBody request: SignUpRequest): AuthResponse =
        authService.signUp(request)

    @Operation(summary = "로그인 (아이디 + 비밀번호)")
    @SecurityRequirements
    @PostMapping("/signin")
    fun signIn(@Valid @RequestBody request: LoginRequest): AuthResponse =
        authService.signIn(request)

    @Operation(summary = "로그아웃 (refreshToken 폐기)")
    @PostMapping("/logout")
    fun logout(@Valid @RequestBody request: TokenRefreshRequest) =
        authService.logout(request)

    @Operation(summary = "액세스 토큰 재발급")
    @SecurityRequirements
    @PostMapping("/token/refresh")
    fun refreshToken(@Valid @RequestBody request: TokenRefreshRequest): TokenRefreshResponse =
        authService.refreshToken(request)

    @Operation(summary = "비밀번호 변경 (로그인 상태)")
    @PutMapping("/password")
    fun changePassword(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @Valid @RequestBody request: PasswordChangeRequest
    ) = authService.changePassword(userDetails.user.id, request)

    // ---------- 본인인증 ----------

    @Operation(
        summary = "휴대폰 인증번호 발송 요청",
        description = "정상 응답은 SOLAPI 접수 완료이며 단말 수신 완료가 아닙니다. " +
            "동일 번호·목적은 60초 간격. 제한 시 429, 비활성/발송 실패 시 503."
    )
    @SecurityRequirements
    @PostMapping("/verify/send")
    fun sendVerificationCode(@Valid @RequestBody request: VerifySendRequest) =
        authService.sendVerificationCode(request)

    @Operation(summary = "휴대폰 인증번호 확인")
    @SecurityRequirements
    @PostMapping("/verify/check")
    fun checkVerificationCode(@Valid @RequestBody request: VerifyCheckRequest): VerifyCheckResponse =
        authService.checkVerificationCode(request)

    @Operation(summary = "이메일 인증번호 발송 — 코드는 서버 로그 출력")
    @SecurityRequirements
    @PostMapping("/email/verify/send")
    fun sendEmailVerificationCode(@Valid @RequestBody request: EmailVerifySendRequest) =
        authService.sendEmailVerificationCode(request)

    @Operation(summary = "이메일 인증번호 확인")
    @SecurityRequirements
    @PostMapping("/email/verify/check")
    fun checkEmailVerificationCode(@Valid @RequestBody request: EmailVerifyCheckRequest): VerifyCheckResponse =
        authService.checkEmailVerificationCode(request)

    // ---------- 아이디 찾기 ----------

    @Operation(summary = "아이디 찾기 (휴대폰 인증) — 마스킹된 목록 반환")
    @SecurityRequirements
    @PostMapping("/find-id/phone")
    fun findIdByPhone(@Valid @RequestBody request: FindIdByPhoneRequest): FindIdResponse =
        authService.findIdByPhone(request)

    @Operation(summary = "아이디 찾기 (이메일 인증) — 마스킹된 목록 반환")
    @SecurityRequirements
    @PostMapping("/find-id/email")
    fun findIdByEmail(@Valid @RequestBody request: FindIdByEmailRequest): FindIdResponse =
        authService.findIdByEmail(request)

    // ---------- 비밀번호 재설정 ----------

    @Operation(summary = "비밀번호 재설정 1단계 — 휴대폰 본인확인")
    @SecurityRequirements
    @PostMapping("/password/reset/verify/phone")
    fun verifyPasswordResetByPhone(
        @Valid @RequestBody request: PasswordResetVerifyByPhoneRequest
    ): PasswordResetTokenResponse = authService.verifyPasswordResetByPhone(request)

    @Operation(summary = "비밀번호 재설정 1단계 — 이메일 본인확인")
    @SecurityRequirements
    @PostMapping("/password/reset/verify/email")
    fun verifyPasswordResetByEmail(
        @Valid @RequestBody request: PasswordResetVerifyByEmailRequest
    ): PasswordResetTokenResponse = authService.verifyPasswordResetByEmail(request)

    @Operation(summary = "비밀번호 재설정 2단계 — resetToken 으로 변경")
    @SecurityRequirements
    @PostMapping("/password/reset")
    fun resetPassword(@Valid @RequestBody request: PasswordResetRequest) =
        authService.resetPassword(request)
}
