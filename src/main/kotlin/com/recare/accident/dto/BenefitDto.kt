package com.recare.accident.dto

import com.recare.accident.benefit.TemporaryDisabilityCalculator
import com.recare.accident.benefit.TemporaryDisabilityCalculator.DayKind
import com.recare.accident.domain.BenefitCalculationHistory
import com.recare.accident.domain.WageInputType
import jakarta.validation.Valid
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.PositiveOrZero
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * 휴업급여 입력. 등록·수정·계산 요청에 공통으로 쓴다. 전부 선택값이고 보낸 항목만 반영된다.
 * 계산 시점에 근로 형태별 필수값이 빠져 있으면 400 이다.
 */
data class BenefitInputRequest(
    /** REGULAR(상용) / DAILY(일용) / MULTIPLE_PART_TIME(복수 사업 단시간) */
    val wageInputType: WageInputType? = null,

    /** 상용·복수 사업: 재해 전 3개월 동안 받은 임금 총액 */
    @field:PositiveOrZero
    val wageTotal: BigDecimal? = null,

    /** 상용·복수 사업: 산정 기간 일수. 생략하면 재해일 이전 3개월의 실제 일수 */
    @field:Positive
    val wagePeriodDays: Int? = null,

    /** 일용: 일당 */
    @field:PositiveOrZero
    val dailyWage: BigDecimal? = null,

    /** 휴업급여 계산 기간 */
    val treatmentStartDate: LocalDate? = null,
    val treatmentEndDate: LocalDate? = null,

    /** 직접 뺄 날짜 (그날은 0원) */
    val excludedDates: List<LocalDate>? = null,

    /** 날짜 없이 개수로만 뺄 일수 — 가장 많이 받는 날부터 뺀다 */
    @field:PositiveOrZero
    val excludedDayCount: Int? = null,

    /** 요양 중 일한 날과 그날 받은 임금 → 부분휴업급여 */
    @field:Valid
    val partialWorkDays: List<PartialWorkDay>? = null
)

/**
 * 케이스 없이 계산만 할 때(홈 계산기). 저장하지 않으므로 이번 계산에 쓸 값을 전부 보낸다.
 * 필수: wageInputType, treatmentStartDate, treatmentEndDate, 그리고 근로 형태별 금액(wageTotal 또는 dailyWage).
 */
data class BenefitPreviewRequest(
    /** REGULAR(상용) / DAILY(일용) / MULTIPLE_PART_TIME(복수 사업 단시간) */
    val wageInputType: WageInputType? = null,
    /** 상용·복수 사업: 재해 전 3개월 동안 받은 임금 총액 (한 달 치가 아니다) */
    @field:PositiveOrZero
    val wageTotal: BigDecimal? = null,
    @field:Positive
    val wagePeriodDays: Int? = null,
    /** 일용: 일당 */
    @field:PositiveOrZero
    val dailyWage: BigDecimal? = null,
    val treatmentStartDate: LocalDate? = null,
    val treatmentEndDate: LocalDate? = null,
    /** 재해일. 모르면 생략 — 요양 시작일을 재해일로 본다 */
    val accidentDate: LocalDate? = null,
    val excludedDates: List<LocalDate>? = null,
    @field:PositiveOrZero
    val excludedDayCount: Int? = null,
    @field:Valid
    val partialWorkDays: List<PartialWorkDay>? = null
)

data class PartialWorkDay(
    @field:NotNull
    val date: LocalDate,

    @field:NotNull
    @field:PositiveOrZero
    val wage: BigDecimal
)

/** 저장된 입력값 + 마지막 계산 결과 요약 */
data class BenefitResponse(
    val caseId: Long,
    val wageInputType: WageInputType?,
    val wageTotal: BigDecimal?,
    val wagePeriodDays: Int?,
    val dailyWage: BigDecimal?,
    val treatmentStartDate: LocalDate?,
    val treatmentEndDate: LocalDate?,
    val excludedDates: List<LocalDate>,
    val excludedDayCount: Int,
    val partialWorkDays: List<PartialWorkDay>,
    val averageDailyWage: BigDecimal?,
    val estimatedAmount: BigDecimal?,
    val recognizedDays: Int?,
    val updatedAt: LocalDateTime
)

data class RuleDto(val code: String, val label: String, val basis: String) {
    companion object {
        fun from(r: TemporaryDisabilityCalculator.Rule) = RuleDto(r.name, r.label, r.basis)
    }
}

data class SegmentDto(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val days: Int,
    /** FULL: 전일 휴업 / PARTIAL: 부분휴업 */
    val kind: DayKind,
    val dailyAmount: BigDecimal,
    val subtotal: BigDecimal,
    val rules: List<RuleDto>
)

/** 계산 결과 상세. 화면의 금액 카드와 산식 내역을 이걸로 그린다. */
data class BenefitCalculationResponse(
    /** **최소 예상 수령액**. 1원 미만 버림, 애매하면 낮은 쪽으로 계산한 값 */
    val estimatedAmount: BigDecimal,
    val averageDailyWage: BigDecimal,
    val averageWageRule: RuleDto,
    /** 가장 긴 구간에 적용된 산식 — 화면 헤더 문구용 (예: "평균임금의 70%") */
    val headlineRule: RuleDto?,
    val totalDays: Int,
    val excludedDays: Int,
    val partialDays: Int,
    val paidDays: Int,
    val segments: List<SegmentDto>,
    val appliedRules: List<RuleDto>,
    val warnings: List<String>,
    val notice: String,
    val calculatedAt: LocalDateTime
) {
    companion object {
        const val NOTICE = "법령과 고용노동부 고시값으로 계산한 최소 예상액입니다. " +
            "실제 지급액은 근로복지공단의 평균임금 산정 결과에 따라 달라질 수 있습니다."

        fun from(r: TemporaryDisabilityCalculator.Result, at: LocalDateTime): BenefitCalculationResponse {
            val headline = r.segments.filter { it.kind == DayKind.FULL }.maxByOrNull { it.days }
                // 규칙은 적용 순서대로 쌓이므로, 금액을 최종 결정한 건 마지막 산식이다
                // (예: 저소득 90% → 최저임금 보장이면 '최저임금액 보장')
                ?.rules?.lastOrNull { it in RATE_RULES }
            return BenefitCalculationResponse(
                estimatedAmount = r.totalAmount,
                averageDailyWage = r.averageDailyWage,
                averageWageRule = RuleDto.from(r.averageWageRule),
                headlineRule = headline?.let(RuleDto::from),
                totalDays = r.totalDays,
                excludedDays = r.excludedDays,
                partialDays = r.partialDays,
                paidDays = r.paidDays,
                segments = r.segments.map { s ->
                    SegmentDto(s.startDate, s.endDate, s.days, s.kind, s.dailyAmount, s.subtotal, s.rules.map(RuleDto::from))
                },
                appliedRules = (listOf(r.averageWageRule) + r.segments.flatMap { it.rules }).distinct().map(RuleDto::from),
                warnings = r.warnings,
                notice = NOTICE,
                calculatedAt = at
            )
        }

        private val RATE_RULES = setOf(
            TemporaryDisabilityCalculator.Rule.STANDARD_70,
            TemporaryDisabilityCalculator.Rule.LOW_INCOME_90,
            TemporaryDisabilityCalculator.Rule.LOW_INCOME_CAP,
            TemporaryDisabilityCalculator.Rule.MIN_WAGE_FLOOR,
            TemporaryDisabilityCalculator.Rule.WAITING_PERIOD
        )
    }
}

data class BenefitHistoryResponse(
    val id: Long,
    val estimatedAmount: BigDecimal,
    val selectedDays: Int,
    val recognizedDays: Int,
    val formulaSnapshot: String?,
    val createdAt: LocalDateTime
) {
    companion object {
        fun from(h: BenefitCalculationHistory) = BenefitHistoryResponse(
            id = h.id,
            estimatedAmount = h.estimatedAmount.setScale(0, java.math.RoundingMode.DOWN),
            selectedDays = h.selectedDays,
            recognizedDays = h.recognizedDays,
            formulaSnapshot = h.formulaSnapshot,
            createdAt = h.createdAt
        )
    }
}
