package com.recare.auth.dto

data class TokenRefreshResponse(
    val accessToken: String,
    val tokenType: String = "Bearer"
)