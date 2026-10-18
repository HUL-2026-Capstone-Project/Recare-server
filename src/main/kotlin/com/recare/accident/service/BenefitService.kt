package com.recare.accident.service

import com.recare.accident.benefit.TemporaryDisabilityCalculator
import com.recare.accident.domain.AccidentCase
import com.recare.accident.domain.BenefitCalculationHistory
import com.recare.accident.domain.BenefitTemporaryDisability
import com.recare.accident.domain.WageInputType
import com.recare.accident.dto.*
import com.recare.accident.repository.BenefitCalculationHistoryRepository
import com.recare.accident.repository.BenefitStandardRepository
import com.recare.accident.repository.BenefitTemporaryDisabilityRepository
import com.recare.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.time.LocalDate
import java.time.LocalDateTime

@Service
@Transactional(readOnly = true)
class BenefitService(
    private val caseAccess: CaseAccess,
    private val benefitRepository: BenefitTemporaryDisabilityRepository,
    private val historyRepository: BenefitCalculationHistoryRepository,
    private val standardRepository: BenefitStandardRepository,
    private val userRepository: UserRepository
) {

    fun get(userId: Long, caseId: Long): BenefitResponse {
        caseAccess.owned(userId, caseId)
        return toResponse(caseId, existing(caseId))
    }

    @Transactional
    fun create(userId: Long, caseId: Long, request: BenefitInputRequest): BenefitResponse {
        val case = caseAccess.owned(userId, caseId)
        if (benefitRepository.findByAccidentCaseId(caseId) != null) {
            throw IllegalArgumentException("이미 휴업급여 정보가 등록돼 있습니다. 수정(PATCH)을 이용하세요.")
        }
        val benefit = benefitRepository.save(BenefitTemporaryDisability(accidentCase = case))
        apply(benefit, request)
        return toResponse(caseId, benefit)
    }

    @Transactional
    fun update(userId: Long, caseId: Long, request: BenefitInputRequest): BenefitResponse {
        caseAccess.owned(userId, caseId)
        val benefit = existing(caseId)
        apply(benefit, request)
        return toResponse(caseId, benefit)
    }

    /**
     * 계산 실행. 본문을 보내면 먼저 입력값에 반영(없으면 새로 만듦)한 뒤 계산한다.
     * 화면의 "예상 수령액 확인" 버튼 하나로 저장과 계산을 함께 처리하기 위함이다.
     * 결과는 마지막 계산값으로 저장되고 이력에도 남는다.
     */
    @Transactional
    fun calculate(userId: Long, caseId: Long, request: BenefitInputRequest?): BenefitCalculationResponse {
        val case = caseAccess.owned(userId, caseId)
        val benefit = benefitRepository.findByAccidentCaseId(caseId)
            ?: benefitRepository.save(BenefitTemporaryDisability(accidentCase = case))
        request?.let { apply(benefit, it) }

        val result = TemporaryDisabilityCalculator(standardRepository.findAllByOrderByYearAsc())
            .calculate(toInput(case, benefit))

        val now = LocalDateTime.now()
        val response = BenefitCalculationResponse.from(result, now)
        val snapshot = snapshot(benefit.wageInputType!!, response)

        benefit.averageDailyWage = result.averageDailyWage
        benefit.currentEstimatedAmount = result.totalAmount
        benefit.totalRecognizedDays = result.paidDays
        benefit.formulaNote = snapshot
        benefit.updatedAt = now

        historyRepository.save(
            BenefitCalculationHistory(
                benefit = benefit,
                selectedDays = result.totalDays,
                recognizedDays = result.paidDays,
                estimatedAmount = result.totalAmount,
                formulaSnapshot = snapshot
            )
        )
        return response
    }

    /**
     * 케이스 없이 계산만 한다. 저장도 이력도 남기지 않는다 (홈의 계산기용).
     * 재해일을 모르면 요양 시작일을 재해일로 본다. 생년월일은 로그인한 사용자 정보를 쓴다.
     */
    fun preview(userId: Long, r: BenefitPreviewRequest): BenefitCalculationResponse {
        val user = userRepository.findById(userId).orElseThrow { NoSuchElementException("사용자를 찾을 수 없습니다.") }
        val input = buildInput(
            type = r.wageInputType, wageTotal = r.wageTotal, wagePeriodDays = r.wagePeriodDays, dailyWage = r.dailyWage,
            start = r.treatmentStartDate, end = r.treatmentEndDate,
            accidentDate = r.accidentDate ?: r.treatmentStartDate,
            birthDate = user.birthDate,
            excludedDates = r.excludedDates.orEmpty().toSet(),
            excludedDayCount = r.excludedDayCount ?: 0,
            partialWorkDays = r.partialWorkDays.orEmpty().associate { it.date to it.wage },
            careStartDate = r.treatmentStartDate
        )
        val result = TemporaryDisabilityCalculator(standardRepository.findAllByOrderByYearAsc()).calculate(input)
        return BenefitCalculationResponse.from(result, LocalDateTime.now())
    }

    fun histories(userId: Long, caseId: Long): List<BenefitHistoryResponse> {
        caseAccess.owned(userId, caseId)
        val benefit = benefitRepository.findByAccidentCaseId(caseId) ?: return emptyList()
        return historyRepository.findByBenefitIdOrderByCreatedAtDesc(benefit.id).map(BenefitHistoryResponse::from)
    }

    // ---------- 내부 ----------

    private fun existing(caseId: Long) = benefitRepository.findByAccidentCaseId(caseId)
        ?: throw NoSuchElementException("등록된 휴업급여 정보가 없습니다.")

    private fun apply(b: BenefitTemporaryDisability, r: BenefitInputRequest) {
        r.wageInputType?.let { b.wageInputType = it }
        r.wageTotal?.let { b.wageTotal = it }
        r.wagePeriodDays?.let { b.wagePeriodDays = it }
        r.dailyWage?.let { b.dailyWage = it }
        r.treatmentStartDate?.let { b.treatmentStartDate = it }
        r.treatmentEndDate?.let { b.treatmentEndDate = it }
        r.excludedDates?.let { b.excludedDates = Json.writeDates(it) }
        r.excludedDayCount?.let { b.excludedDayCount = it }
        r.partialWorkDays?.let { b.partialWorkDays = Json.writePartial(it) }
        b.updatedAt = LocalDateTime.now()
    }

    private fun toInput(case: AccidentCase, b: BenefitTemporaryDisability) = buildInput(
        type = b.wageInputType, wageTotal = b.wageTotal, wagePeriodDays = b.wagePeriodDays, dailyWage = b.dailyWage,
        start = b.treatmentStartDate, end = b.treatmentEndDate,
        accidentDate = case.accidentDate,
        birthDate = case.user.birthDate,
        excludedDates = Json.readDates(b.excludedDates).toSet(),
        excludedDayCount = b.excludedDayCount ?: 0,
        partialWorkDays = Json.readPartial(b.partialWorkDays).associate { it.date to it.wage },
        // 고령자 감액 유예의 기산점. 케이스에 최초 요양 시작일이 없으면 계산기가 재해일로 본다(보수적)
        careStartDate = case.treatmentStartDate
    )

    /** 근로 형태별 필수값을 확인하고 계산기 입력을 만든다. 케이스 계산과 미리보기가 같이 쓴다. */
    private fun buildInput(
        type: WageInputType?, wageTotal: BigDecimal?, wagePeriodDays: Int?, dailyWage: BigDecimal?,
        start: LocalDate?, end: LocalDate?, accidentDate: LocalDate?, birthDate: LocalDate?,
        excludedDates: Set<LocalDate>, excludedDayCount: Int, partialWorkDays: Map<LocalDate, BigDecimal>,
        careStartDate: LocalDate?
    ): TemporaryDisabilityCalculator.Input {
        type ?: throw IllegalArgumentException("근로 형태(wageInputType)를 입력해주세요.")
        start ?: throw IllegalArgumentException("요양 시작일(treatmentStartDate)을 입력해주세요.")
        end ?: throw IllegalArgumentException("요양 종료일(treatmentEndDate)을 입력해주세요.")
        when (type) {
            WageInputType.DAILY ->
                if (dailyWage == null) throw IllegalArgumentException("일용근로자는 일당(dailyWage)을 입력해주세요.")
            else ->
                if (wageTotal == null) throw IllegalArgumentException("재해 전 3개월 임금 총액(wageTotal)을 입력해주세요.")
        }
        return TemporaryDisabilityCalculator.Input(
            wageInputType = type,
            accidentDate = accidentDate ?: start,
            treatmentStart = start,
            treatmentEnd = end,
            birthDate = birthDate,
            wageTotal = wageTotal,
            wagePeriodDays = wagePeriodDays,
            dailyWage = dailyWage,
            excludedDates = excludedDates,
            excludedDayCount = excludedDayCount,
            partialWorkDays = partialWorkDays,
            careStartDate = careStartDate
        )
    }

    private fun toResponse(caseId: Long, b: BenefitTemporaryDisability) = BenefitResponse(
        caseId = caseId,
        wageInputType = b.wageInputType,
        wageTotal = b.wageTotal,
        wagePeriodDays = b.wagePeriodDays,
        dailyWage = b.dailyWage,
        treatmentStartDate = b.treatmentStartDate,
        treatmentEndDate = b.treatmentEndDate,
        excludedDates = Json.readDates(b.excludedDates),
        excludedDayCount = b.excludedDayCount ?: 0,
        partialWorkDays = Json.readPartial(b.partialWorkDays),
        averageDailyWage = b.averageDailyWage,
        // DB 는 소수 둘째 자리까지 저장하지만 금액은 원 단위로 내려준다 (계산 시 이미 1원 미만 버림)
        estimatedAmount = b.currentEstimatedAmount?.setScale(0, RoundingMode.DOWN),
        recognizedDays = b.totalRecognizedDays,
        updatedAt = b.updatedAt
    )

    private fun snapshot(type: WageInputType, r: BenefitCalculationResponse): String {
        val won = DecimalFormat("#,###")
        val typeLabel = when (type) {
            WageInputType.REGULAR -> "상용"
            WageInputType.DAILY -> "일용"
            WageInputType.MULTIPLE_PART_TIME -> "복수사업"
        }
        return listOfNotNull(
            typeLabel,
            "평균임금 ${won.format(r.averageDailyWage)}원",
            r.headlineRule?.label,
            "지급 ${r.paidDays}일 / 전체 ${r.totalDays}일",
            "${won.format(r.estimatedAmount)}원"
        ).joinToString(" | ").take(255)
    }

    /**
     * JSON 컬럼 직렬화. 형식이 고정돼 있어 라이브러리 없이 처리한다.
     * MySQL 이 JSON 을 저장하며 공백·키 순서를 바꿀 수 있어 읽을 때는 정규식으로 뽑는다.
     */
    private object Json {
        private val DATE = Regex("""\d{4}-\d{2}-\d{2}""")
        private val OBJ = Regex("""\{[^}]*\}""")
        private val WAGE = Regex(""""wage"\s*:\s*"?([0-9.]+)""")

        fun writeDates(dates: List<LocalDate>) = dates.distinct().sorted().joinToString(",", "[", "]") { "\"$it\"" }
        fun readDates(json: String?) = json?.let { DATE.findAll(it).map { m -> LocalDate.parse(m.value) }.toList() } ?: emptyList()

        fun writePartial(days: List<PartialWorkDay>) = days.distinctBy { it.date }.sortedBy { it.date }
            .joinToString(",", "[", "]") { "{\"date\":\"${it.date}\",\"wage\":${it.wage.toPlainString()}}" }

        fun readPartial(json: String?): List<PartialWorkDay> = json?.let {
            OBJ.findAll(it).mapNotNull { o ->
                val date = DATE.find(o.value)?.value ?: return@mapNotNull null
                val wage = WAGE.find(o.value)?.groupValues?.get(1) ?: return@mapNotNull null
                PartialWorkDay(LocalDate.parse(date), BigDecimal(wage))
            }.toList()
        } ?: emptyList()
    }
}
