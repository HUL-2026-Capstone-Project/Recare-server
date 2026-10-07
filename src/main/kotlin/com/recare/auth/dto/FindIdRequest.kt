package com.recare.auth.dto

import com.recare.common.PhoneNumber
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

/** 아이디 찾기 — 휴대폰 인증 */
data class FindIdByPhoneRequest(
    @field:NotBlank val name: String,
    @field:NotBlank val carrier: String,
    @field:Pattern(regexp = PhoneNumber.PATTERN, message = PhoneNumber.MESSAGE)
    @field:NotBlank val phone: String,
    @field:NotBlank val code: String
)

/** 아이디 찾기 — 이메일 인증 */
data class FindIdByEmailRequest(
    @field:NotBlank val name: String,
    @field:NotBlank @field:Email val email: String,
    @field:NotBlank val code: String
)
