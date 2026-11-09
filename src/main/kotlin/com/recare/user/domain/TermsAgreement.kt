package com.recare.user.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "terms_agreements")
class TermsAgreement(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User,

    @Column(name = "terms_type", nullable = false, length = 50)
    var termsType: String,

    @Column(name = "terms_version", nullable = false, length = 20)
    var termsVersion: String,

    /** 약관 동의 변경 이력. 기존 행은 DB 기본값 true 로 유지한다. */
    @Column(name = "is_agreed", nullable = false)
    var isAgreed: Boolean = true,

    @Column(name = "agreed_at", nullable = false)
    val agreedAt: LocalDateTime = LocalDateTime.now()
)
