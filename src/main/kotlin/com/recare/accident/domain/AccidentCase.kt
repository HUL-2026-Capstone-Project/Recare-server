package com.recare.accident.domain

import com.recare.diagnosis.domain.DiagnosisSession
import com.recare.user.domain.User
import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime

@Entity
@Table(name = "accident_cases")
class AccidentCase(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "diagnosis_session_id")
    val diagnosisSession: DiagnosisSession? = null,

    @Column(length = 50)
    var caseNumber: String? = null,

    @Column(nullable = false, length = 150)
    var title: String = "",

    @Column(nullable = false)
    var accidentDate: LocalDate = LocalDate.now(),

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    var accidentType: AccidentType = AccidentType.ACCIDENT,

    @Column(length = 255)
    var incidentPlace: String? = null,

    @Column(length = 100)
    var jobType: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    var status: CaseStatus = CaseStatus.DRAFT,

    var treatmentStartDate: LocalDate? = null,

    var treatmentEndDate: LocalDate? = null,

    @Column(nullable = false)
    var hasWorkStop: Boolean = false,

    @Column(columnDefinition = "TEXT")
    var description: String? = null,

    val createdAt: LocalDateTime = LocalDateTime.now(),

    var updatedAt: LocalDateTime = LocalDateTime.now()
)
