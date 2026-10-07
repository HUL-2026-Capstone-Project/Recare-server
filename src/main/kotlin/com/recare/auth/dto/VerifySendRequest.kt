package com.recare.auth.dto

import com.recare.auth.domain.VerificationPurpose
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

data class VerifySendRequest(
    @field:NotBlank
    @field:Pattern(regexp = "^01[0-9]{8,9}$", message = "휴대폰 번호 형식이 올바르지 않습니다.")
    val phone: String,

    val purpose: VerificationPurpose = VerificationPurpose.SIGNUP
)
