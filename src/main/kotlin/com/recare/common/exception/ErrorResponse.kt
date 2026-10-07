package com.recare.common.exception

import java.time.LocalDateTime

data class ErrorResponse(
    val status: Int,
    val error: String,
    val message: String,
    val path: String,
    val fieldErrors: List<FieldError>? = null,
    val timestamp: LocalDateTime = LocalDateTime.now()
) {
    data class FieldError(
        val field: String,
        val message: String
    )
}
