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
    var status: String = "IN_PROGRESS",

    @Column(name = "entry_point", length = 50)
    var entryPoint: String? = null,

    @Column(name = "purpose_type", length = 50)
    var purposeType: String? = null,

    @Column(name = "result_summary", columnDefinition = "TEXT")
    var resultSummary: String? = null,

    @Column(name = "recommended_action", length = 100)
    var recommendedAction: String? = null,

    @Column(name = "created_at", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now()
)