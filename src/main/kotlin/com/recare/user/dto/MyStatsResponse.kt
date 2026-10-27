package com.recare.user.dto

/** 마이페이지 숫자 3개. 없으면 null 이 아니라 0 이다. */
data class MyStatsResponse(
    /** 진행 중 케이스 수 (종결이 아닌 내 케이스) */
    val activeCaseCount: Long,
    /** 제출 서류 수. 서류 기능 전까지 항상 0 */
    val submittedDocumentCount: Long,
    /** 받은 알림 수. 알림 기능 전까지 항상 0 */
    val notificationCount: Long
)
