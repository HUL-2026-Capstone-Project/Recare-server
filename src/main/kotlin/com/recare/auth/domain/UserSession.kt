package com.recare.auth.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "user_sessions")
class UserSession(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false)
    val userId: Long,

    @Column(nullable = false, length = 512)
    val refreshToken: String,

    @Column(length = 255)
    val deviceInfo: String? = null,

    @Column(nullable = false)
    val expiresAt: LocalDateTime,

    val createdAt: LocalDateTime = LocalDateTime.now()
)