package com.recare.accident.domain

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * 케이스별 휴업급여 계산 입력값과 마지막 계산 결과. 케이스당 1건.
 * 계산할 때마다 BenefitCalculationHistory 에 이력이 쌓인다.
 */
@Entity
@Table(name = "benefit_temporary_disabilities")
class BenefitTemporaryDisability(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false, unique = true)
    val accidentCase: AccidentCase,

    /** 평균임금 산정 방식 (상용 / 일용 / 복수 사업 단시간) */
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    var wageInputType: WageInputType? = null,

    /** 상용·복수 사업: 재해 전 3개월 임금 총액 */
    @Column(precision = 14, scale = 2)
    var wageTotal: BigDecimal? = null,

    /** 상용·복수 사업: 산정 기간 일수. 비우면 재해일 이전 3개월의 실제 일수 */
    var wagePeriodDays: Int? = null,

    /** 일용: 일당 */
    @Column(precision = 12, scale = 2)
    var dailyWage: BigDecimal? = null,

    /** 휴업급여 계산 기간 */
    var treatmentStartDate: LocalDate? = null,
    var treatmentEndDate: LocalDate? = null,

    /** 사용자가 날짜로 뺀 날. JSON 배열 ["2026-03-05", ...] */
    @Column(columnDefinition = "json")
    var excludedDates: String? = null,

    /** 날짜 없이 개수로만 뺀 날 */
    var excludedDayCount: Int? = null,

    /** 부분휴업일. JSON 배열 [{"date":"2026-03-05","wage":50000}, ...] */
    @Column(columnDefinition = "json")
    var partialWorkDays: String? = null,

    // ---- 마지막 계산 결과 ----

    /** 계산에 쓴 1일 평균임금 */
    @Column(precision = 12, scale = 2)
    var averageDailyWage: BigDecimal? = null,

    @Column(precision = 14, scale = 2)
    var currentEstimatedAmount: BigDecimal? = null,

    @Column(length = 255)
    var formulaNote: String? = null,

    /** 지급 대상 일수 */
    var totalRecognizedDays: Int? = null,

    val createdAt: LocalDateTime = LocalDateTime.now(),
    var updatedAt: LocalDateTime = LocalDateTime.now()
)
