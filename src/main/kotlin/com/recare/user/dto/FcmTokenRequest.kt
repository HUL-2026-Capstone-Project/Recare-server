package com.recare.user.dto

import jakarta.validation.constraints.NotBlank

data class FcmTokenRequest(
    @field:NotBlank
    val token: String,

    val deviceType: String? = null
)