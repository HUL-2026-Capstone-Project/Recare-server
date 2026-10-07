package com.recare.auth.dto

import com.recare.common.PhoneNumber
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

/** 비밀번호 찾기 1단계 — 휴대폰 인증으로 본인 확인 */
data class PasswordResetVerifyByPhoneRequest(
    @field:NotBlank val loginId: String,
    @field:NotBlank val carrier: String,
    @field:Pattern(regexp = PhoneNumber.PATTERN, message = PhoneNumber.MESSAGE)
    @field:NotBlank val phone: String,
    @field:NotBlank val code: String
)

/** 비밀번호 찾기 1단계 — 이메일 인증으로 본인 확인 */
data class PasswordResetVerifyByEmailRequest(
    @field:NotBlank val loginId: String,
    @field:NotBlank @field:Email val email: String,
    @field:NotBlank val code: String
)

/** 비밀번호 찾기 2단계 — 재설정 */
data class PasswordResetRequest(
    @field:NotBlank val resetToken: String,

    @field:NotBlank
    @field:Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE)
    val newPassword: String
)

/** 1단계 통과 시 발급되는 단기 토큰 */
data class PasswordResetTokenResponse(
    val resetToken: String,
    val expiresInSeconds: Long
)
