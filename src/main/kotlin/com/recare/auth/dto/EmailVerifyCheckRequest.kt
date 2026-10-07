package com.recare.auth.dto

import com.recare.auth.domain.VerificationPurpose
import jakarta.validation.constraints.NotBlank

data class EmailVerifyCheckRequest(
    @field:NotBlank
    val email: String,

    @field:NotBlank
    val code: String,

    val purpose: VerificationPurpose = VerificationPurpose.FIND_ID
)
