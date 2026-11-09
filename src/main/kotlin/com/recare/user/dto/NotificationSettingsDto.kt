package com.recare.user.dto

data class NotificationSettingsRequest(
    /** null 또는 생략 시 변경하지 않는다. */
    val pushEnabled: Boolean? = null,
    val case: Boolean? = null,
    val doc: Boolean? = null,
    val pay: Boolean? = null,
    val info: Boolean? = null,
    /** 마케팅 약관 동의/철회와 함께 처리한다. */
    val marketing: Boolean? = null
)

data class NotificationSettingsResponse(
    val pushEnabled: Boolean,
    val case: Boolean,
    val doc: Boolean,
    val pay: Boolean,
    val info: Boolean,
    val marketing: Boolean
)
