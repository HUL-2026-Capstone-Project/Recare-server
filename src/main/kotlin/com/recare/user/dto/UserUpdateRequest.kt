package com.recare.user.dto

import jakarta.validation.constraints.Email

/** 전부 선택값. 넘어온 항목만 바꾼다. 아이디와 생년월일은 변경 대상이 아니다. */
data class UserUpdateRequest(
    val name: String? = null,
    val gender: String? = null,
    val language: String? = null,
    val address: String? = null,
    val carrier: String? = null,

    @field:Email(message = "이메일 형식이 올바르지 않습니다.")
    val email: String? = null
)
