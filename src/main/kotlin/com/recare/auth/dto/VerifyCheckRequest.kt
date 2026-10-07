package com.recare.auth.dto

import com.recare.common.PhoneNumber
import com.recare.auth.domain.VerificationPurpose
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

data class VerifyCheckRequest(
    @field:NotBlank
    @field:Pattern(regexp = PhoneNumber.PATTERN, message = PhoneNumber.MESSAGE)
    val phone: String,

    @field:NotBlank
    val code: String,

    val purpose: VerificationPurpose = VerificationPurpose.SIGNUP
)
