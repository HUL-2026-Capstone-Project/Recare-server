package com.recare.user.repository

import com.recare.user.domain.PushToken
import org.springframework.data.jpa.repository.JpaRepository

interface PushTokenRepository : JpaRepository<PushToken, Long> {

    fun findByToken(token: String): PushToken?

    fun findByUserIdAndToken(userId: Long, token: String): PushToken?

    fun findAllByUserId(userId: Long): List<PushToken>

    fun deleteAllByUserId(userId: Long)
}