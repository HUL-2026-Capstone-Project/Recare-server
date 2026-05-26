package com.recare.diagnosis.domain

import com.recare.user.domain.User
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "diagnosis_sessions")
class DiagnosisSession(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User,

    @Column(nullable = false, length = 30)
    var status: String = "",

    @Column(length = 50)
    var entryPoint: String? = null,

    @Column(length = 50)
    var purposeType: String? = null,

    @Column(columnDefinition = "TEXT")
    var resultSummary: String? = null,

    @Column(length = 100)
    var recommendedAction: String? = null,

    val createdAt: LocalDateTime = LocalDateTime.now(),

    var updatedAt: LocalDateTime = LocalDateTime.now()
)
