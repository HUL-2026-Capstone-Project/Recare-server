package com.recare.notification.service

import com.recare.notification.dto.MarkAllNotificationsReadResponse
import com.recare.notification.dto.NotificationListResponse
import com.recare.notification.dto.NotificationResponse
import com.recare.notification.repository.NotificationRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class NotificationService(
    private val notificationRepository: NotificationRepository
) {
    @Transactional(readOnly = true)
    fun getNotifications(userId: Long, page: Int, size: Int): NotificationListResponse {
        require(page >= 0) { "page must be zero or greater" }
        require(size in 1..100) { "size must be between 1 and 100" }

        val pageable = PageRequest.of(
            page,
            size,
            Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        )
        val notifications = notificationRepository.findAllByUserId(userId, pageable)

        return NotificationListResponse(
            items = notifications.content.map(NotificationResponse::from),
            page = notifications.number,
            size = notifications.size,
            totalElements = notifications.totalElements,
            totalPages = notifications.totalPages,
            unreadCount = notificationRepository.countUnreadByUserId(userId)
        )
    }

    @Transactional
    fun markAsRead(userId: Long, notificationId: Long): NotificationResponse {
        val notification = notificationRepository.findByIdAndUserId(notificationId, userId)
            ?: throw NoSuchElementException("Notification not found")
        notification.isRead = true
        return NotificationResponse.from(notification)
    }

    @Transactional
    fun markAllAsRead(userId: Long): MarkAllNotificationsReadResponse =
        MarkAllNotificationsReadResponse(
            updatedCount = notificationRepository.markAllAsReadByUserId(userId)
        )
}
