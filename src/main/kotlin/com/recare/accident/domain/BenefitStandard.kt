package com.recare.accident.domain

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

/**
 * 연도별 휴업급여 산정 고시값.
 *
 * 매년 고용노동부가 고시하는 값이라 코드에 박지 않고 DB 로 관리한다.
 * 새 연도 고시가 나오면 행을 추가하면 되고 재배포는 필요 없다.
 *
 * 아직 고시되지 않은 값은 null 로 두며, 계산 시 직전 연도 값을 쓴다.
 * 직전 연도 값은 대개 더 낮아 결과가 보수적으로(적게) 나온다.
 */
@Entity
@Table(name = "benefit_standards")
class BenefitStandard(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    /** 적용 연도. 고시 적용기간은 해당 보험연도 1.1 ~ 12.31 (시행령 제26조③). */
    @Column(name = "standard_year", nullable = false, unique = true)
    val year: Int,

    /** 최고 보상기준 금액(1일). 평균임금 상한 (법 제36조⑦). */
    @Column(precision = 12, scale = 2)
    var maxCompensationDaily: BigDecimal? = null,

    /** 최저 보상기준 금액(1일). 휴업급여에선 저소득 특례 판정에만 쓴다 (법 제36조⑦ 단서, 제54조). */
    @Column(precision = 12, scale = 2)
    var minCompensationDaily: BigDecimal? = null,

    /** 최저임금 시간급. 법상 "최저임금액" 은 이 값 × 8 (법 제36조⑦). */
    @Column(precision = 12, scale = 2)
    var minimumWageHourly: BigDecimal? = null,

    /** 일용근로자 통상근로계수 (시행령 제24조①1호). 예: 0.7300 */
    @Column(precision = 6, scale = 4)
    var ordinaryWorkCoefficient: BigDecimal? = null,

    /** 근거 고시 번호 등 */
    @Column(length = 255)
    var legalBasis: String? = null,

    val createdAt: LocalDateTime = LocalDateTime.now(),
    var updatedAt: LocalDateTime = LocalDateTime.now()
)
