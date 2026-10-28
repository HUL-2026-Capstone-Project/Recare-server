package com.recare.notification.dto

import com.recare.notification.domain.Notification
import com.recare.notification.domain.NotificationCategory
import java.time.LocalDateTime

data class NotificationResponse(
    val id: Long,
    val category: NotificationCategory,
    val title: String,
    val message: String,
    val read: Boolean,
    val createdAt: LocalDateTime,
    val link: String?
) {
    companion object {
        fun from(notification: Notification) = NotificationResponse(
            id = notification.id,
            category = notification.category,
            title = notification.title,
            message = notification.message,
            read = notification.isRead,
            createdAt = notification.createdAt,
            link = notification.link
        )
    }
}

data class NotificationListResponse(
    val items: List<NotificationResponse>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
    val unreadCount: Long
)

data class MarkAllNotificationsReadResponse(
    val updatedCount: Int
)
