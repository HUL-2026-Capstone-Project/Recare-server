package com.recare.accident.benefit

import com.recare.accident.benefit.TemporaryDisabilityCalculator.DayKind
import com.recare.accident.benefit.TemporaryDisabilityCalculator.Input
import com.recare.accident.benefit.TemporaryDisabilityCalculator.Rule
import com.recare.accident.domain.BenefitStandard
import com.recare.accident.domain.WageInputType
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 기대값은 전부 조문을 보고 손으로 계산한 값이다.
 * 2026년 고시: 최고 268,299 / 최저 82,560 / 최저임금 10,320(×8 = 82,560) / 통상근로계수 0.73
 * 저소득 판정선 = 최저 보상기준 × 80% = 66,048
 */
class TemporaryDisabilityCalculatorTest {

    private val standards = listOf(
        std(2025, 258_132, 80_240, 10_030),
        std(2026, 268_299, 82_560, 10_320),
        BenefitStandard(year = 2027, minimumWageHourly = BigDecimal(10_700), ordinaryWorkCoefficient = BigDecimal("0.7300"))
    )
    private val calc = TemporaryDisabilityCalculator(standards)

    private fun std(y: Int, max: Long, min: Long, wage: Long) = BenefitStandard(
        year = y, maxCompensationDaily = BigDecimal(max), minCompensationDaily = BigDecimal(min),
        minimumWageHourly = BigDecimal(wage), ordinaryWorkCoefficient = BigDecimal("0.7300")
    )

    /** 재해일 2026-03-01 → 산정기간 2025-12-01 ~ 2026-02-28 = 90일. 평균임금 × 90 을 총액으로 준다. */
    private fun regular(
        avg: Long,
        start: String = "2026-03-02",
        end: String = "2026-03-11",
        birth: String? = "1980-01-01",
        accident: String = "2026-03-01",
        block: Input.() -> Input = { this }
    ) = Input(
        wageInputType = WageInputType.REGULAR,
        accidentDate = LocalDate.parse(accident),
        treatmentStart = LocalDate.parse(start),
        treatmentEnd = LocalDate.parse(end),
        birthDate = birth?.let(LocalDate::parse),
        wageTotal = BigDecimal(avg * 90),
        wagePeriodDays = 90
    ).block()

    private fun won(v: Long) = BigDecimal(v)
    private fun assertWon(expected: Long, actual: BigDecimal) = assertEquals(0, won(expected).compareTo(actual), "기대 $expected, 실제 $actual")

    @Nested
    inner class 기본_산식_제52조 {
        @Test
        fun `평균임금의 70퍼센트 × 휴업일수`() {
            val r = calc.calculate(regular(avg = 150_000))     // 105,000 × 10일
            assertWon(1_050_000, r.totalAmount)
            assertEquals(10, r.paidDays)
            assertTrue(Rule.STANDARD_70 in r.segments.single().rules)
        }

        @Test
        fun `평균임금 산정기간을 생략하면 재해일 이전 3개월 실제 일수로 나눈다`() {
            val r = calc.calculate(regular(avg = 150_000).copy(wagePeriodDays = null))  // 2025-12-01~2026-02-28 = 90일
            assertWon(150_000, r.averageDailyWage)
        }

        @Test
        fun `휴업 3일 이내면 0원 — 처음 3일 공제가 아니다`() {
            val three = calc.calculate(regular(avg = 150_000, end = "2026-03-04"))
            assertWon(0, three.totalAmount)
            assertTrue(Rule.WAITING_PERIOD in three.segments.single().rules)

            // 4일이면 첫날부터 전부 지급
            val four = calc.calculate(regular(avg = 150_000, end = "2026-03-05"))
            assertWon(420_000, four.totalAmount)
        }
    }

    @Nested
    inner class 최고_보상기준_제36조 {
        @Test
        fun `평균임금이 최고 보상기준을 넘으면 상한 적용`() {
            // min(400,000, 268,299) × 0.7 = 187,809.3 → 187,809
            val r = calc.calculate(regular(avg = 400_000, end = "2026-03-02").copy(treatmentEnd = LocalDate.parse("2026-03-05")))
            assertWon(187_809 * 4, r.totalAmount)
            assertTrue(Rule.MAX_COMPENSATION_CAP in r.segments.first().rules)
        }
    }

    @Nested
    inner class 저소득_특례_제54조 {
        @Test
        fun `90퍼센트가 판정선 이하면 본문 적용 후 최저임금액 보장`() {
            // 70,000 × 0.7 = 49,000 ≤ 66,048 → 90% = 63,000 ≤ 66,048 → 본문 → 63,000 < 82,560 → 82,560
            val r = calc.calculate(regular(avg = 70_000))
            assertWon(82_560 * 10, r.totalAmount)
            assertTrue(Rule.MIN_WAGE_FLOOR in r.segments.single().rules)
        }

        @Test
        fun `90퍼센트가 판정선을 넘으면 단서 — 최저 보상기준의 80퍼센트, 최저임금 보장 없음`() {
            // 80,000 × 0.7 = 56,000 ≤ 66,048 → 90% = 72,000 > 66,048 → 단서 → 66,048
            // 제54조②는 "제1항 본문" 만 가리켜 이 구간엔 최저임금 보장이 적용되지 않는다 (조문 그대로).
            val r = calc.calculate(regular(avg = 80_000))
            assertWon(66_048 * 10, r.totalAmount)
            assertTrue(Rule.LOW_INCOME_CAP in r.segments.single().rules)
        }
    }

    @Nested
    inner class 일용근로자_시행령_제24조 {
        @Test
        fun `일당 × 통상근로계수 73퍼센트`() {
            // 150,000 × 0.73 = 109,500 → × 0.7 = 76,650 (> 66,048, 기본 산식)
            val r = calc.calculate(
                Input(
                    wageInputType = WageInputType.DAILY,
                    accidentDate = LocalDate.parse("2026-03-01"),
                    treatmentStart = LocalDate.parse("2026-03-02"),
                    treatmentEnd = LocalDate.parse("2026-03-11"),
                    birthDate = LocalDate.parse("1980-01-01"),
                    dailyWage = won(150_000)
                )
            )
            assertWon(109_500, r.averageDailyWage)
            assertWon(76_650 * 10, r.totalAmount)
            assertEquals(Rule.AVG_WAGE_DAILY, r.averageWageRule)
        }
    }

    @Nested
    inner class 고령자_감액_제55조_별표1 {
        @Test
        fun `기본 산식 62세 — 66을 70으로가 아니라 62를 70으로`() {
            // 재해 당시 60세(유예 없음), 요양 기간엔 62세. 105,000 × 62/70 = 93,000
            // 제3호 비교값 82,560 × 0.8 × 82/90 = 60,177.06 보다 크므로 93,000
            val r = calc.calculate(regular(avg = 150_000, birth = "1964-01-01", accident = "2024-06-01").copy(wagePeriodDays = 90))
            assertWon(93_000 * 10, r.totalAmount)
            assertTrue(Rule.ELDERLY_62 in r.segments.single().rules)
        }

        @Test
        fun `최저임금 보장 구간 65세 이후 — 70을 90으로`() {
            // 재해 당시 60세(유예 없음), 장기 요양 중 65세. 82,560 × 70/90 = 64,213.33 → 64,213
            val r = calc.calculate(regular(avg = 70_000, birth = "1961-01-01", accident = "2021-06-01").copy(wagePeriodDays = 90))
            assertWon(64_213 * 10, r.totalAmount)
            assertTrue(Rule.ELDERLY_65 in r.segments.single().rules)
        }

        @Test
        fun `저소득 단서 구간 61세 — 최저 보상기준 × 80퍼센트 × 86을 90으로`() {
            // 82,560 × 0.8 × 86/90 = 63,112.53 → 63,112
            val r = calc.calculate(regular(avg = 80_000, birth = "1965-01-01", accident = "2024-06-01").copy(wagePeriodDays = 90))
            assertWon(63_112 * 10, r.totalAmount)
        }

        @Test
        fun `61세 이후 재해면 요양 시작부터 2년간 감액 유예 — 시행령 제51조`() {
            // 재해 당시 이미 62세 → 유예 → 105,000 그대로
            val r = calc.calculate(regular(avg = 150_000, birth = "1964-01-01"))
            assertWon(105_000 * 10, r.totalAmount)
            assertTrue(Rule.ELDERLY_DEFERRED in r.segments.single().rules)
        }

        @Test
        fun `유예 기간은 계산 기간이 아니라 최초 요양 시작일부터 2년`() {
            // 63세 재해, 요양은 2026-01-01 시작. 계산 기간은 2년이 지난 2028-03 → 유예 끝, 감액 적용
            // 재해 당시 63세라 유예 대상이지만 2028-01-01 이후는 감액. 2028년엔 66세 → 65세 이후 50/70
            // 2028년 고시값 없음 → 2026년 보상기준 / 2027년 최저임금 사용
            val r = calc.calculate(
                regular(avg = 150_000, birth = "1962-06-01", accident = "2025-12-31", start = "2028-03-02", end = "2028-03-11")
                    .copy(careStartDate = LocalDate.parse("2026-01-01"))
            )
            // 105,000 × 50/70 = 75,000 (제3호 비교값 82,560×0.8×70/90 = 51,370.66 보다 큼)
            assertWon(75_000 * 10, r.totalAmount)
            assertTrue(Rule.ELDERLY_65 in r.segments.single().rules)
        }

        @Test
        fun `요양 시작일을 모르면 재해일 기준 — 보수적`() {
            // careStartDate 없음 → 재해일(2025-12-31) + 2년 = 2027-12-31 이후 감액
            val r = calc.calculate(regular(avg = 150_000, birth = "1962-06-01", accident = "2025-12-31", start = "2028-03-02", end = "2028-03-11"))
            assertWon(75_000 * 10, r.totalAmount)
        }

        @Test
        fun `60세면 감액 없음`() {
            val r = calc.calculate(regular(avg = 150_000, birth = "1966-01-01"))
            assertWon(105_000 * 10, r.totalAmount)
        }
    }

    @Nested
    inner class 부분휴업급여_제53조 {
        @Test
        fun `일한 날은 평균임금에서 그날 임금을 뺀 금액의 80퍼센트`() {
            // 하루 부분휴업: (150,000 − 50,000) × 0.8 = 80,000 / 나머지 9일 105,000
            val r = calc.calculate(regular(avg = 150_000).copy(partialWorkDays = mapOf(LocalDate.parse("2026-03-05") to won(50_000))))
            assertWon(105_000 * 9 + 80_000, r.totalAmount)
            assertEquals(1, r.partialDays)
            assertEquals(DayKind.PARTIAL, r.segments.first { it.startDate == LocalDate.parse("2026-03-05") }.kind)
        }

        @Test
        fun `최저임금 보장 대상이면 최저임금액에서 그날 임금을 뺀다`() {
            // 82,560 − 30,000 = 52,560
            val r = calc.calculate(regular(avg = 70_000).copy(partialWorkDays = mapOf(LocalDate.parse("2026-03-05") to won(30_000))))
            assertWon(82_560 * 9 + 52_560, r.totalAmount)
        }

        @Test
        fun `그날 임금이 더 많으면 0원이지 음수가 아니다`() {
            val r = calc.calculate(regular(avg = 150_000).copy(partialWorkDays = mapOf(LocalDate.parse("2026-03-05") to won(500_000))))
            assertWon(105_000 * 9, r.totalAmount)
        }
    }

    @Nested
    inner class 제외일 {
        @Test
        fun `날짜로 지정한 제외일은 0원`() {
            val r = calc.calculate(regular(avg = 150_000).copy(excludedDates = setOf(LocalDate.parse("2026-03-05"), LocalDate.parse("2026-03-06"))))
            assertWon(105_000 * 8, r.totalAmount)
            assertEquals(2, r.excludedDays)
        }

        @Test
        fun `개수로만 준 제외일은 가장 많이 받는 날부터 뺀다 — 보수적`() {
            // 2025-12-29 ~ 2026-01-02 (5일), 저소득 최저임금 보장: 2025년 80,240 ×3, 2026년 82,560 ×2
            // 1일 제외 → 비싼 2026년 하루를 뺀다 (남은 4일이라 3일 규정에 안 걸린다)
            val r = calc.calculate(regular(avg = 70_000, start = "2025-12-29", end = "2026-01-02", accident = "2025-12-28").copy(excludedDayCount = 1))
            assertWon(80_240 * 3 + 82_560, r.totalAmount)
            assertEquals(1, r.excludedDays)
        }
    }

    @Nested
    inner class 연도별_고시값 {
        @Test
        fun `연도가 바뀌면 그 해 고시값으로 계산`() {
            val r = calc.calculate(regular(avg = 70_000, start = "2025-12-30", end = "2026-01-02", accident = "2025-12-29"))
            assertWon(80_240 * 2 + 82_560 * 2, r.totalAmount)
        }

        @Test
        fun `미고시 연도는 직전 연도 값을 쓰고 경고한다`() {
            // 2027년: 보상기준 미고시 → 2026년 값, 최저임금은 2027년 10,700 × 8 = 85,600
            val r = calc.calculate(regular(avg = 70_000, start = "2027-01-04", end = "2027-01-08", accident = "2027-01-03"))
            assertWon(85_600 * 5, r.totalAmount)
            assertTrue(r.warnings.any { "2027년" in it && "2026년" in it })
        }
    }
}
