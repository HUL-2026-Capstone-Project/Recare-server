package com.recare.accident.domain

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(name = "benefit_calculation_histories")
class BenefitCalculationHistory(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "benefit_id", nullable = false)
    val benefit: BenefitTemporaryDisability,

    @Column(nullable = false)
    var selectedDays: Int = 0,

    @Column(nullable = false)
    var recognizedDays: Int = 0,

    @Column(nullable = false, precision = 14, scale = 2)
    var estimatedAmount: BigDecimal = BigDecimal.ZERO,

    @Column(length = 255)
    var formulaSnapshot: String? = null,

    val createdAt: LocalDateTime = LocalDateTime.now()
)
