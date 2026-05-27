package com.recare.user.dto

data class UserUpdateRequest(
    val name: String?,
    val gender: String?,
    val address: String?,
    val workAddress: String?,
    val jobType: String?,
    val workerType: String?,
    val language: String?
)