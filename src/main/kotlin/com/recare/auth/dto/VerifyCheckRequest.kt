package com.recare.auth.dto

import com.recare.auth.domain.VerificationPurpose
import jakarta.validation.constraints.NotBlank

data class VerifyCheckRequest(
    @field:NotBlank
    val phone: String,

    @field:NotBlank
    val code: String,

    val purpose: VerificationPurpose = VerificationPurpose.SIGNUP
)
