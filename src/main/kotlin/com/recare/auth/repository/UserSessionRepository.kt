package com.recare.auth.repository

import com.recare.auth.domain.UserSession
import org.springframework.data.jpa.repository.JpaRepository

interface UserSessionRepository : JpaRepository<UserSession, Long> {
    fun findByRefreshToken(refreshToken: String): UserSession?
    fun deleteByRefreshToken(refreshToken: String)
    fun deleteAllByUserId(userId: Long)
}