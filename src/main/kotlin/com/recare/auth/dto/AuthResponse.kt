package com.recare.auth.dto

data class AuthResponse(
    val accessToken: String,
    val tokenType: String = "Bearer"
)