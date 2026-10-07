package com.recare.auth.dto

import com.recare.auth.domain.VerificationPurpose
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank

data class EmailVerifySendRequest(
    @field:NotBlank
    @field:Email(message = "이메일 형식이 올바르지 않습니다.")
    val email: String,

    val purpose: VerificationPurpose = VerificationPurpose.FIND_ID
)
