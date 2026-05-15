package com.sanjae.auth.dto

data class AuthResponse(
    val accessToken: String,
    val tokenType: String = "Bearer"
)