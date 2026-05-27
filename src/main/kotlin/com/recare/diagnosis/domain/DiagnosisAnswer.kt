package com.recare.diagnosis.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "diagnosis_answers")
class DiagnosisAnswer(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    val session: DiagnosisSession,

    @Column(name = "question_key", nullable = false, length = 100)
    val questionKey: String,

    @Column(name = "answer_type", nullable = false, length = 30)
    val answerType: String,

    @Column(name = "answer_value", columnDefinition = "TEXT")
    val answerValue: String? = null,

    @Column(name = "created_at", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)