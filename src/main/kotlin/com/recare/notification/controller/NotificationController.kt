package com.recare.notification.controller

import com.recare.auth.security.CustomUserDetails
import com.recare.notification.dto.MarkAllNotificationsReadResponse
import com.recare.notification.dto.NotificationListResponse
import com.recare.notification.dto.NotificationResponse
import com.recare.notification.service.NotificationService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notification", description = "알림 조회 및 읽음 처리")
class NotificationController(
    private val notificationService: NotificationService
) {
    @Operation(summary = "내 알림 목록 조회", description = "최신순으로 조회하며 읽지 않은 알림 수를 함께 반환합니다.")
    @GetMapping
    fun getNotifications(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): NotificationListResponse =
        notificationService.getNotifications(userDetails.user.id, page, size)

    @Operation(summary = "알림 읽음 처리")
    @PatchMapping("/{notificationId}/read")
    fun markAsRead(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable notificationId: Long
    ): NotificationResponse =
        notificationService.markAsRead(userDetails.user.id, notificationId)

    @Operation(summary = "전체 알림 읽음 처리")
    @PatchMapping("/read-all")
    fun markAllAsRead(
        @AuthenticationPrincipal userDetails: CustomUserDetails
    ): MarkAllNotificationsReadResponse =
        notificationService.markAllAsRead(userDetails.user.id)
}
