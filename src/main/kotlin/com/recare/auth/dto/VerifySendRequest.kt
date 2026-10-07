package com.recare.auth.dto

import com.recare.common.PhoneNumber
import com.recare.auth.domain.VerificationPurpose
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

data class VerifySendRequest(
    @field:NotBlank
    @field:Pattern(regexp = PhoneNumber.PATTERN, message = PhoneNumber.MESSAGE)
    val phone: String,

    val purpose: VerificationPurpose = VerificationPurpose.SIGNUP
)
