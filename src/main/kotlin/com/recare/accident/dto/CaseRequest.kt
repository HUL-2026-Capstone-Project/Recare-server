package com.recare.accident.dto

import com.recare.accident.domain.AccidentType
import com.recare.accident.domain.CaseStatus
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.LocalDate

/** 케이스 생성. 진단 세션에서 이어 만들 수 있다. */
data class CreateCaseRequest(
    @field:NotBlank
    @field:Size(max = 150)
    val title: String,

    @field:NotNull
    val accidentType: AccidentType,

    @field:NotNull
    val accidentDate: LocalDate,

    @field:Size(max = 255)
    val incidentPlace: String? = null,

    @field:Size(max = 100)
    val jobType: String? = null,

    @field:Size(max = 100)
    val accidentDetail: String? = null,
    @field:Size(max = 150)
    val diagnosisName: String? = null,
    @field:Size(max = 100)
    val injuredBodyPart: String? = null,
    val diagnosisDate: LocalDate? = null,
    @field:Size(max = 150)
    val diagnosisHospitalName: String? = null,

    val treatmentStartDate: LocalDate? = null,
    val treatmentEndDate: LocalDate? = null,
    val hasWorkStop: Boolean = false,
    val description: String? = null,

    /** 자가진단에서 이어 만드는 경우의 세션 id */
    val diagnosisSessionId: Long? = null
)

/** 케이스 수정. 전부 선택값이며 보낸 항목만 바뀐다. 상태는 별도 API 로 변경한다. */
data class UpdateCaseRequest(
    @field:Size(max = 150)
    val title: String? = null,
    val accidentType: AccidentType? = null,
    val accidentDate: LocalDate? = null,
    @field:Size(max = 255)
    val incidentPlace: String? = null,
    @field:Size(max = 100)
    val jobType: String? = null,
    @field:Size(max = 100)
    val accidentDetail: String? = null,
    @field:Size(max = 150)
    val diagnosisName: String? = null,
    @field:Size(max = 100)
    val injuredBodyPart: String? = null,
    val diagnosisDate: LocalDate? = null,
    @field:Size(max = 150)
    val diagnosisHospitalName: String? = null,
    @field:Size(max = 50)
    val caseNumber: String? = null,
    val treatmentStartDate: LocalDate? = null,
    val treatmentEndDate: LocalDate? = null,
    val hasWorkStop: Boolean? = null,
    val description: String? = null
)

/** 케이스 상태 변경. */
data class ChangeCaseStatusRequest(
    @field:NotNull
    val status: CaseStatus
)
