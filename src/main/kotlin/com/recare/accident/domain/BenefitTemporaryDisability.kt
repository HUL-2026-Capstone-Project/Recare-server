package com.recare.accident.domain

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

@Entity
@Table(name = "benefit_temporary_disabilities")
class BenefitTemporaryDisability(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false, unique = true)
    val accidentCase: AccidentCase,

    @Column(precision = 12, scale = 2)
    var averageDailyWage: BigDecimal? = null,

    @Column(length = 30)
    var wageInputType: String? = null,

    @Column(precision = 14, scale = 2)
    var currentEstimatedAmount: BigDecimal? = null,

    @Column(length = 255)
    var formulaNote: String? = null,

    var treatmentStartDate: LocalDate? = null,

    var treatmentEndDate: LocalDate? = null,

    @Column(columnDefinition = "json")
    var excludedDates: String? = null,

    var totalRecognizedDays: Int? = null,

    val createdAt: LocalDateTime = LocalDateTime.now(),

    var updatedAt: LocalDateTime = LocalDateTime.now()
)
