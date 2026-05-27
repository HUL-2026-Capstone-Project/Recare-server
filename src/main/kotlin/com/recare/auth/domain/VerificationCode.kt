package com.recare.auth.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "verification_codes")
class VerificationCode(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false, length = 30)
    val phone: String,

    @Column(nullable = false, length = 10)
    val code: String,

    @Column(name = "is_verified", nullable = false)
    var isVerified: Boolean = false,

    @Column(name = "expires_at", nullable = false)
    val expiresAt: LocalDateTime,

    @Column(name = "created_at", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)