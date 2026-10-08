package com.recare.accident.domain

import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime

@Entity
@Table(name = "case_timelines")
class CaseTimeline(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    val accidentCase: AccidentCase,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    var stepType: TimelineStepType = TimelineStepType.ETC,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    var stepStatus: TimelineStepStatus = TimelineStepStatus.PENDING,

    @Column(nullable = false, length = 100)
    var title: String = "",

    @Column(length = 255)
    var description: String? = null,

    var eventDate: LocalDate? = null,

    @Column(nullable = false)
    var sortOrder: Int = 0,

    val createdAt: LocalDateTime = LocalDateTime.now()
)
