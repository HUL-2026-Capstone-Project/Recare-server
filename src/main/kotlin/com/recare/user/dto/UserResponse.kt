package com.recare.user.dto

import com.fasterxml.jackson.annotation.JsonProperty
import com.recare.user.domain.User
import java.time.LocalDate

data class UserResponse(
    val id: Long,
    val loginId: String,
    val name: String,
    val birthDate: LocalDate?,
    val gender: String?,
    val phone: String,
    val carrier: String?,
    val email: String?,
    val address: String?,
    val language: String,
    @get:JsonProperty("isVerified")
    val isVerified: Boolean
) {
    companion object {
        fun from(user: User) = UserResponse(
            id = user.id,
            loginId = user.loginId,
            name = user.name,
            birthDate = user.birthDate,
            gender = user.gender,
            phone = user.phone,
            carrier = user.carrier,
            email = user.email,
            address = user.address,
            language = user.language,
            isVerified = user.isVerified
        )
    }
}
