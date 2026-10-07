package com.recare.auth.domain

import jakarta.persistence.*
import java.time.LocalDateTime

enum class VerificationType { PHONE, EMAIL }

/** 본인인증 목적. 가입·아이디찾기·비밀번호찾기에서 같은 코드 체계를 쓰되 목적이 다르면 서로 통용되지 않는다. */
enum class VerificationPurpose { SIGNUP, FIND_ID, RESET_PASSWORD }

@Entity
@Table(name = "verification_codes")
class VerificationCode(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    /** 인증 대상. 휴대폰 번호 또는 이메일 주소. */
    @Column(nullable = false, length = 100)
    val target: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    val type: VerificationType,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    val purpose: VerificationPurpose,

    @Column(nullable = false, length = 10)
    val code: String,

    @Column(name = "is_verified", nullable = false)
    var isVerified: Boolean = false,

    @Column(name = "expires_at", nullable = false)
    val expiresAt: LocalDateTime,

    @Column(name = "created_at", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)
