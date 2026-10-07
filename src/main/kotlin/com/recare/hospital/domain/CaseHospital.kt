package com.recare.hospital.domain

import com.recare.accident.domain.AccidentCase
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "case_hospitals")
class CaseHospital(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    val accidentCase: AccidentCase,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hospital_id", nullable = false)
    val hospital: Hospital,

    @Column(nullable = false)
    var isCurrent: Boolean = true,

    val registeredAt: LocalDateTime = LocalDateTime.now()
)
