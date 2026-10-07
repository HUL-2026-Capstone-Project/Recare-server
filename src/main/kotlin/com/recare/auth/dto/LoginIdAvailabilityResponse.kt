package com.recare.auth.dto

data class LoginIdAvailabilityResponse(
    val loginId: String,
    val available: Boolean
)
