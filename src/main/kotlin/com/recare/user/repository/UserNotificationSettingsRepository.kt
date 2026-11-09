package com.recare.user.repository

import com.recare.user.domain.UserNotificationSettings
import org.springframework.data.jpa.repository.JpaRepository

interface UserNotificationSettingsRepository : JpaRepository<UserNotificationSettings, Long> {
    fun findByUserId(userId: Long): UserNotificationSettings?
}
