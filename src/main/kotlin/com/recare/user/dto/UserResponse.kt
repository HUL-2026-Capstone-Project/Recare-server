package com.recare.user.dto

import com.recare.user.domain.User

data class UserResponse(
    val id: Long,
    val name: String,
    val phone: String,
    val gender: String?,
    val language: String
) {
    companion object {
        fun from(user: User): UserResponse {
            return UserResponse(
                id = user.id,
                name = user.name,
                phone = user.phone,
                gender = user.gender,
                language = user.language
            )
        }
    }
}