package com.recare.auth.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

data class PasswordChangeRequest(
    @field:NotBlank
    val currentPassword: String,

    @field:NotBlank
    @field:Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE)
    val newPassword: String
)
