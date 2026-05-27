package com.recare.auth.dto

import jakarta.validation.constraints.NotBlank

data class SignUpRequest(
    @field:NotBlank
    val name: String,

    @field:NotBlank
    val phone: String,

    @field:NotBlank
    val password: String,

    val gender: String? = null,
)