package com.recare.auth.dto

import jakarta.validation.constraints.NotBlank

data class VerifySendRequest(
    @field:NotBlank
    val phone: String
)