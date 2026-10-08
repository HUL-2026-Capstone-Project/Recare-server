package com.recare.accident.config

import com.recare.accident.domain.BenefitStandard
import com.recare.accident.repository.BenefitStandardRepository
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

/**
 * 고시값 초기 적재. **없는 연도만** 넣는다 — DB 에 이미 있는 행은 건드리지 않으므로
 * 운영에서 값을 고쳐도 재기동 때 덮어쓰지 않는다. 이후의 연도는 DB 에 직접 추가한다.
 *
 * 모든 값은 국가법령정보센터 고시 원문으로 확인했다.
 *  - 최고·최저 보상기준 금액: 고용노동부고시 제2022-89호, 제2023-74호, 제2024-65호, 제2025-84호
 *  - 통상근로계수 73/100: 고용노동부고시 제2025-90호 (2009년 이후 동일)
 *  - 최저임금: 최저임금위원회 연도별 결정현황, 2027년분은 고용노동부고시 제2026-60호
 *  교차검증: 각 연도 최저 보상기준 = 최저임금 × 8 (법 제36조⑦에 따라 최저임금액으로 상향)
 */
@Component
class BenefitStandardSeeder(
    private val repository: BenefitStandardRepository
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(javaClass)

    private data class Seed(
        val year: Int,
        val max: Long?,
        val min: Long?,
        val minWageHourly: Long?,
        val basis: String
    )

    private val seeds = listOf(
        Seed(2023, 246_036, 76_960, 9_620, "보상기준 고시 제2022-89호 / 통상근로계수 고시 제2017-82호"),
        Seed(2024, 253_354, 78_880, 9_860, "보상기준 고시 제2023-74호 / 통상근로계수 고시 제2017-82호"),
        Seed(2025, 258_132, 80_240, 10_030, "보상기준 고시 제2024-65호 / 통상근로계수 고시 제2017-82호"),
        Seed(2026, 268_299, 82_560, 10_320, "보상기준 고시 제2025-84호 / 통상근로계수 고시 제2025-90호"),
        // 2027 보상기준은 2026년 말 고시 예정. 최저임금만 확정(고시 제2026-60호)
        Seed(2027, null, null, 10_700, "최저임금 고시 제2026-60호 / 보상기준 미고시")
    )

    @Transactional
    override fun run(args: ApplicationArguments) {
        val added = seeds.filterNot { repository.existsByYear(it.year) }.map {
            repository.save(
                BenefitStandard(
                    year = it.year,
                    maxCompensationDaily = it.max?.let(BigDecimal::valueOf),
                    minCompensationDaily = it.min?.let(BigDecimal::valueOf),
                    minimumWageHourly = it.minWageHourly?.let(BigDecimal::valueOf),
                    ordinaryWorkCoefficient = BigDecimal("0.7300"),
                    legalBasis = it.basis
                )
            ).year
        }
        if (added.isNotEmpty()) log.info("휴업급여 고시값 적재: {}", added)
    }
}
