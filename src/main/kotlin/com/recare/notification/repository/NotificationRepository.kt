package com.recare.notification.repository

import com.recare.notification.domain.Notification
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface NotificationRepository : JpaRepository<Notification, Long> {
    fun findAllByUserId(userId: Long, pageable: Pageable): Page<Notification>

    fun findByIdAndUserId(id: Long, userId: Long): Notification?

    @Query("select count(n) from Notification n where n.user.id = :userId and n.isRead = false")
    fun countUnreadByUserId(@Param("userId") userId: Long): Long

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Notification n set n.isRead = true where n.user.id = :userId and n.isRead = false")
    fun markAllAsReadByUserId(@Param("userId") userId: Long): Int
}
