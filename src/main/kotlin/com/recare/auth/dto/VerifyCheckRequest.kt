package com.recare.auth.dto

import jakarta.validation.constraints.NotBlank

data class VerifyCheckRequest(
    @field:NotBlank
    val phone: String,

    @field:NotBlank
    val code: String
)