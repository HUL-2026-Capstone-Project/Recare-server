package com.recare.user.dto

import jakarta.validation.constraints.NotBlank

data class TermsAgreementRequest(
    @field:NotBlank
    val termsType: String,

    @field:NotBlank
    val termsVersion: String
)