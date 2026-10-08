package com.recare.accident.benefit

import com.recare.accident.domain.BenefitStandard
import com.recare.accident.domain.WageInputType
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

/**
 * 휴업급여 계산기.
 *
 * 근거: 산업재해보상보험법 [시행 2026.7.1.] 제36조·제52조~제55조, 별표 1
 *       같은 법 시행령 [시행 2026.7.1.] 제23조·제24조·제26조·제49조·제51조
 *
 * 원칙: **항상 받을 수 있는 최소 금액으로 고지한다.**
 *  - 1원 미만은 버린다.
 *  - 입력이 애매해 두 해석이 가능하면 낮은 쪽을 쓴다.
 *  - 다만 법이 보장하는 하한(최저임금액 등)은 지킨다. 그보다 낮추면 "틀린" 안내가 된다.
 *
 * 범위에서 뺀 것 (보수적이라 결과가 실제보다 크게 나오지 않는다):
 *  - 평균임금 증감(제36조③) — 임금 상승률·물가가 양수라 미적용이 더 낮다
 *  - 재요양(제56조), 노무제공자 특례
 *
 * 스프링·DB 에 의존하지 않는 순수 로직이라 조문별로 단위 테스트한다.
 */
class TemporaryDisabilityCalculator(standards: List<BenefitStandard>) {

    private val byYear = standards.associateBy { it.year }
    private val years = standards.map { it.year }.sorted()

    init {
        require(standards.isNotEmpty()) { "휴업급여 고시값(benefit_standards)이 비어 있습니다." }
    }

    fun calculate(input: Input): Result {
        val warnings = mutableListOf<String>()
        require(!input.treatmentEnd.isBefore(input.treatmentStart)) { "요양 종료일이 시작일보다 빠릅니다." }

        val averageWage = averageDailyWage(input, warnings)

        // 날짜별로 분류: 제외일 / 부분휴업일 / 전일 휴업일
        val allDays = generateSequence(input.treatmentStart) { it.plusDays(1) }
            .takeWhile { !it.isAfter(input.treatmentEnd) }.toList()
        val excluded = input.excludedDates.filter { it in input.treatmentStart..input.treatmentEnd }.toSet()
        val partial = input.partialWorkDays.filterKeys { it in input.treatmentStart..input.treatmentEnd && it !in excluded }

        val dayResults = allDays.mapNotNull { d ->
            when {
                d in excluded -> null
                d in partial -> partialDay(d, averageWage, partial.getValue(d), input, warnings)
                else -> fullDay(d, averageWage, input, warnings)
            }
        }.toMutableList()

        // 날짜 없이 개수로만 뺀 제외일 → 가장 많이 받는 전일 휴업일부터 뺀다 (보수적)
        var droppedByCount = 0
        if (input.excludedDayCount > 0) {
            val drop = dayResults.filter { it.kind == DayKind.FULL }
                .sortedByDescending { it.amount }.take(input.excludedDayCount).map { it.date }.toSet()
            dayResults.removeAll { it.date in drop }
            droppedByCount = drop.size
            if (drop.size < input.excludedDayCount) {
                warnings += "제외일수(${input.excludedDayCount}일)가 휴업일수보다 많아 ${drop.size}일만 제외했습니다."
            }
        }

        // 제52조 단서: 취업하지 못한 기간이 3일 이내면 지급하지 않는다.
        // "처음 3일 공제" 가 아니라 기간 전체가 3일 이하일 때 0원이다.
        val fullDays = dayResults.count { it.kind == DayKind.FULL }
        val waitingRuleApplied = fullDays in 1..3
        if (waitingRuleApplied) {
            dayResults.replaceAll { if (it.kind == DayKind.FULL) it.copy(amount = BigDecimal.ZERO, rules = it.rules + Rule.WAITING_PERIOD) else it }
        }

        val total = dayResults.fold(BigDecimal.ZERO) { acc, r -> acc + r.amount }

        return Result(
            averageDailyWage = averageWage.value,
            averageWageRule = averageWage.rule,
            totalAmount = total,
            totalDays = allDays.size,
            excludedDays = excluded.size + droppedByCount,
            partialDays = dayResults.count { it.kind == DayKind.PARTIAL },
            paidDays = dayResults.count { it.amount > BigDecimal.ZERO },
            segments = segments(dayResults),
            warnings = warnings.distinct()
        )
    }

    // ---------- 평균임금 ----------

    private data class AverageWage(val value: BigDecimal, val rule: Rule)

    private fun averageDailyWage(input: Input, warnings: MutableList<String>): AverageWage = when (input.wageInputType) {
        WageInputType.REGULAR, WageInputType.MULTIPLE_PART_TIME -> {
            val total = requireNotNull(input.wageTotal) { "재해 전 3개월 임금 총액(wageTotal)이 필요합니다." }
            // 산정 기간: 사유 발생일(재해일) 이전 3개월. 재해일 당일은 포함하지 않는다.
            val days = input.wagePeriodDays
                ?: ChronoUnit.DAYS.between(input.accidentDate.minusMonths(3), input.accidentDate).toInt()
            require(days > 0) { "임금 산정 기간 일수가 0 이하입니다." }
            AverageWage(
                total.divide(BigDecimal(days), 2, RoundingMode.DOWN),
                if (input.wageInputType == WageInputType.REGULAR) Rule.AVG_WAGE_REGULAR else Rule.AVG_WAGE_MULTIPLE
            )
        }
        WageInputType.DAILY -> {
            val daily = requireNotNull(input.dailyWage) { "일용근로자는 일당(dailyWage)이 필요합니다." }
            val coef = resolve(input.accidentDate.year, warnings, "통상근로계수") { it.ordinaryWorkCoefficient }
            AverageWage(daily.multiply(coef).setScale(2, RoundingMode.DOWN), Rule.AVG_WAGE_DAILY)
        }
    }

    // ---------- 1일 산정 ----------

    /** 제52조·제54조 분기 결과. 별표 1 에서 어느 표를 쓸지가 이것으로 정해진다. */
    private enum class Branch { STANDARD, LOW_INCOME_90, LOW_INCOME_CAP, MIN_WAGE }

    private data class Base(val amount: BigDecimal, val branch: Branch, val rules: List<Rule>, val minWageDaily: BigDecimal)

    private fun baseDaily(d: LocalDate, averageWage: AverageWage, warnings: MutableList<String>): Base {
        val rules = mutableListOf<Rule>()
        val maxComp = resolve(d.year, warnings, "최고 보상기준 금액") { it.maxCompensationDaily }
        val minComp = resolve(d.year, warnings, "최저 보상기준 금액") { it.minCompensationDaily }
        val minWageDaily = resolve(d.year, warnings, "최저임금") { it.minimumWageHourly } * BigDecimal(8)

        // 제36조⑦: 평균임금이 최고 보상기준을 넘으면 상한 적용. 최저 보상기준 하한은 휴업급여에 적용하지 않는다.
        var avg = averageWage.value
        if (avg > maxComp) { avg = maxComp; rules += Rule.MAX_COMPENSATION_CAP }

        val base = avg * RATE_70                       // 제52조
        val lowIncomeLine = minComp * RATE_80          // 최저 보상기준 × 80/100

        if (base > lowIncomeLine) return Base(base, Branch.STANDARD, rules + Rule.STANDARD_70, minWageDaily)

        // 제54조①: 70% 금액이 최저 보상기준의 80% 이하 → 평균임금의 90%
        val avg90 = avg * RATE_90
        if (avg90 > lowIncomeLine) {
            // 제54조① 단서: 90% 가 최저 보상기준 80% 보다 많으면 최저 보상기준 80%
            // 이 경우 제54조②(최저임금 보장)가 적용되지 않는다 — 조문이 "제1항 본문" 만 가리킨다.
            return Base(lowIncomeLine, Branch.LOW_INCOME_CAP, rules + Rule.LOW_INCOME_CAP, minWageDaily)
        }
        // 제54조②: 제1항 본문 금액이 최저임금액보다 적으면 최저임금액
        if (avg90 < minWageDaily) return Base(minWageDaily, Branch.MIN_WAGE, rules + Rule.LOW_INCOME_90 + Rule.MIN_WAGE_FLOOR, minWageDaily)
        return Base(avg90, Branch.LOW_INCOME_90, rules + Rule.LOW_INCOME_90, minWageDaily)
    }

    private fun fullDay(d: LocalDate, averageWage: AverageWage, input: Input, warnings: MutableList<String>): DayResult {
        val base = baseDaily(d, averageWage, warnings)
        val (amount, elderlyRule) = applyElderly(d, base, input, warnings)
        return DayResult(d, DayKind.FULL, amount.setScale(0, RoundingMode.DOWN), base.rules + listOfNotNull(elderlyRule))
    }

    /**
     * 제53조 부분휴업급여: (평균임금 − 그날 임금) × 80/100.
     * 단 제54조②로 최저임금액이 1일 지급액이면 (최저임금액[별표1 제2호 감액 시 감액액] − 그날 임금).
     * 시행령 제49조 요건(취업처·업무 확정, 의사 소견)을 갖췄다는 전제로 계산한다.
     */
    private fun partialDay(d: LocalDate, averageWage: AverageWage, wage: BigDecimal, input: Input, warnings: MutableList<String>): DayResult {
        val base = baseDaily(d, averageWage, warnings)
        val amount = if (base.branch == Branch.MIN_WAGE) {
            val (reduced, _) = applyElderly(d, base, input, warnings)
            reduced - wage
        } else {
            val maxComp = resolve(d.year, warnings, "최고 보상기준 금액") { it.maxCompensationDaily }
            (averageWage.value.min(maxComp) - wage) * RATE_80
        }
        return DayResult(d, DayKind.PARTIAL, amount.max(BigDecimal.ZERO).setScale(0, RoundingMode.DOWN), base.rules + Rule.PARTIAL_WORK)
    }

    // ---------- 고령자 감액 (제55조, 별표 1) ----------

    private fun applyElderly(d: LocalDate, base: Base, input: Input, warnings: MutableList<String>): Pair<BigDecimal, Rule?> {
        val birth = input.birthDate ?: run {
            warnings += "생년월일이 없어 고령자 감액(제55조) 여부를 판단하지 못했습니다."
            return base.amount to null
        }
        val age = Period.between(birth, d).years
        if (age < 61) return base.amount to null

        // 제55조 단서 + 시행령 제51조: 61세 이후 취업 중 재해로 요양하면 "요양을 시작한 날" 부터 2년간 감액 유예.
        // 계산 기간 시작일이 아니라 최초 요양 시작일 기준이다. 모르면 재해일을 쓴다 —
        // 유예가 가장 일찍 끝나 금액이 낮게 나오므로 보수적이다.
        val ageAtAccident = Period.between(birth, input.accidentDate).years
        val careStart = input.careStartDate ?: input.accidentDate
        if (ageAtAccident >= 61 && d.isBefore(careStart.plusYears(2))) {
            return base.amount to Rule.ELDERLY_DEFERRED
        }

        val idx = (age - 61).coerceAtMost(4)                   // 61,62,63,64,65세 이후
        val minComp = resolve(d.year, warnings, "최저 보상기준 금액") { it.minCompensationDaily }
        val table3 = fraction(minComp * RATE_80, TABLE_90[idx], 90)

        val reduced = when (base.branch) {
            // 별표 1 제1호: × 66/70 … 50/70. 그 금액이 제3호보다 적으면 제3호
            Branch.STANDARD -> fraction(base.amount, TABLE_70[idx], 70).max(table3)
            // 별표 1 제2호: 제54조① 본문·제54조② → × 86/90 … 70/90
            Branch.LOW_INCOME_90, Branch.MIN_WAGE -> fraction(base.amount, TABLE_90[idx], 90)
            // 별표 1 제3호: 제54조① 단서 → 최저 보상기준 × 80/100 × 86/90 …
            Branch.LOW_INCOME_CAP -> table3
        }
        return reduced to ELDERLY_RULES[idx]
    }

    /** amount × num / den. 나눗셈을 마지막에 해서 중간 절사 오차를 없앤다. */
    private fun fraction(amount: BigDecimal, num: Int, den: Int): BigDecimal =
        amount.multiply(BigDecimal(num)).divide(BigDecimal(den), 2, RoundingMode.DOWN)

    // ---------- 고시값 조회 ----------

    /** 해당 연도 값이 없으면 직전 연도 중 값이 있는 해를 쓴다. 그것도 없으면 가장 이른 해. */
    private fun resolve(year: Int, warnings: MutableList<String>, label: String, pick: (BenefitStandard) -> BigDecimal?): BigDecimal {
        byYear[year]?.let(pick)?.let { return it }
        val fallback = years.filter { it < year }.reversed().firstNotNullOfOrNull { y -> byYear[y]?.let(pick)?.let { y to it } }
            ?: years.firstNotNullOfOrNull { y -> byYear[y]?.let(pick)?.let { y to it } }
            ?: error("$label 고시값이 하나도 없습니다.")
        warnings += "${year}년 $label 고시값이 없어 ${fallback.first}년 값을 사용했습니다."
        return fallback.second
    }

    // ---------- 결과 묶기 ----------

    private fun segments(days: List<DayResult>): List<Segment> {
        val out = mutableListOf<Segment>()
        for (r in days.sortedBy { it.date }) {
            val last = out.lastOrNull()
            if (last != null && last.kind == r.kind && last.dailyAmount == r.amount && last.rules == r.rules &&
                last.endDate.plusDays(1) == r.date) {
                out[out.lastIndex] = last.copy(endDate = r.date, days = last.days + 1, subtotal = last.subtotal + r.amount)
            } else {
                out += Segment(r.date, r.date, 1, r.kind, r.amount, r.amount, r.rules)
            }
        }
        return out
    }

    // ---------- 타입 ----------

    data class Input(
        val wageInputType: WageInputType,
        val accidentDate: LocalDate,
        val treatmentStart: LocalDate,
        val treatmentEnd: LocalDate,
        val birthDate: LocalDate?,
        /** REGULAR·MULTIPLE: 재해 전 3개월 임금 총액 */
        val wageTotal: BigDecimal? = null,
        /** 산정 기간 일수. 생략하면 재해일 이전 3개월의 실제 일수 */
        val wagePeriodDays: Int? = null,
        /** DAILY: 일당 */
        val dailyWage: BigDecimal? = null,
        /** 사용자가 날짜로 지정한 제외일 — 그날은 0원 */
        val excludedDates: Set<LocalDate> = emptySet(),
        /** 날짜 없이 개수로만 준 제외일 — 가장 많이 받는 날부터 뺀다 */
        val excludedDayCount: Int = 0,
        /** 부분휴업일 → 그날 받은 임금 */
        val partialWorkDays: Map<LocalDate, BigDecimal> = emptyMap(),
        /** 최초 요양 시작일. 고령자 감액 유예(2년) 기산점. 없으면 재해일로 본다 */
        val careStartDate: LocalDate? = null
    )

    enum class DayKind { FULL, PARTIAL }

    data class DayResult(val date: LocalDate, val kind: DayKind, val amount: BigDecimal, val rules: List<Rule>)

    data class Segment(
        val startDate: LocalDate,
        val endDate: LocalDate,
        val days: Int,
        val kind: DayKind,
        val dailyAmount: BigDecimal,
        val subtotal: BigDecimal,
        val rules: List<Rule>
    )

    data class Result(
        val averageDailyWage: BigDecimal,
        val averageWageRule: Rule,
        val totalAmount: BigDecimal,
        val totalDays: Int,
        val excludedDays: Int,
        val partialDays: Int,
        val paidDays: Int,
        val segments: List<Segment>,
        val warnings: List<String>
    )

    /** 적용된 규칙. 화면에 그대로 보여줄 수 있게 설명과 근거를 함께 둔다. */
    enum class Rule(val label: String, val basis: String) {
        AVG_WAGE_REGULAR("평균임금: 3개월 임금 총액 ÷ 총일수", "근로기준법 제2조①6호"),
        AVG_WAGE_DAILY("평균임금: 일당 × 통상근로계수", "시행령 제24조①1호, 고용노동부고시 제2025-90호"),
        AVG_WAGE_MULTIPLE("평균임금: 모든 사업 임금 합산 ÷ 총일수", "시행령 제24조①2호"),
        MAX_COMPENSATION_CAP("최고 보상기준 금액 상한 적용", "법 제36조⑦"),
        STANDARD_70("평균임금의 70%", "법 제52조"),
        LOW_INCOME_90("저소득 근로자 특례: 평균임금의 90%", "법 제54조①"),
        LOW_INCOME_CAP("저소득 근로자 특례: 최저 보상기준 금액의 80%", "법 제54조① 단서"),
        MIN_WAGE_FLOOR("최저임금액 보장", "법 제54조②"),
        PARTIAL_WORK("부분휴업급여: (평균임금 − 그날 임금) × 80%", "법 제53조"),
        WAITING_PERIOD("휴업 기간 3일 이내 — 지급 안 함", "법 제52조 단서"),
        ELDERLY_61("고령자 감액 (61세)", "법 제55조, 별표 1"),
        ELDERLY_62("고령자 감액 (62세)", "법 제55조, 별표 1"),
        ELDERLY_63("고령자 감액 (63세)", "법 제55조, 별표 1"),
        ELDERLY_64("고령자 감액 (64세)", "법 제55조, 별표 1"),
        ELDERLY_65("고령자 감액 (65세 이후)", "법 제55조, 별표 1"),
        ELDERLY_DEFERRED("고령자 감액 유예 (61세 이후 재해, 요양 2년 이내)", "법 제55조 단서, 시행령 제51조")
    }

    private companion object {
        val RATE_70 = BigDecimal("0.70")
        val RATE_80 = BigDecimal("0.80")
        val RATE_90 = BigDecimal("0.90")
        /** 별표 1 제1호 분자 (분모 70) — 61,62,63,64,65세 이후 */
        val TABLE_70 = listOf(66, 62, 58, 54, 50)
        /** 별표 1 제2·3호 분자 (분모 90) */
        val TABLE_90 = listOf(86, 82, 78, 74, 70)
        val ELDERLY_RULES = listOf(Rule.ELDERLY_61, Rule.ELDERLY_62, Rule.ELDERLY_63, Rule.ELDERLY_64, Rule.ELDERLY_65)
    }
}
