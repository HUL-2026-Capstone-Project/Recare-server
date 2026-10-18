package com.recare.accident.dto

import com.recare.accident.domain.AccidentCase
import com.recare.accident.domain.AccidentType
import com.recare.accident.domain.CaseGroup
import com.recare.accident.domain.CaseStatus
import java.time.LocalDate
import java.time.LocalDateTime

/** 상태 표시용 묶음. 목록·상세에 같이 들어간다. */
data class CaseProgress(
    /** 상태 칩 라벨 (예: 심사 중) */
    val statusLabel: String,
    /** 5단계 중 현재 단계 (1~5) */
    val stage: Int,
    /** 현재 단계 이름 (발생/접수/심사/승인/종결) */
    val stageLabel: String,
    val totalStages: Int,
    /** ACTIVE(진행 중) / CLOSED(종결) */
    val group: CaseGroup
) {
    companion object {
        fun of(status: CaseStatus) = CaseProgress(
            statusLabel = status.label,
            stage = status.stage,
            stageLabel = status.stageLabel,
            totalStages = CaseStatus.TOTAL_STAGES,
            group = status.group
        )
    }
}

/** 목록용. 상세보다 가볍게 돌려준다. */
data class CaseSummaryResponse(
    val id: Long,
    val title: String,
    /** 공단 접수번호. 사용자가 입력하기 전에는 null */
    val caseNumber: String?,
    val accidentType: AccidentType,
    val accidentTypeLabel: String,
    val accidentDate: LocalDate,
    val status: CaseStatus,
    val progress: CaseProgress,
    val hasWorkStop: Boolean,
    val treatmentStartDate: LocalDate?,
    val treatmentEndDate: LocalDate?,
    /** 사고 경위 앞부분 (최대 60자). 경위가 없으면 null */
    val summary: String?,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
) {
    companion object {
        private const val SUMMARY_LENGTH = 60

        fun from(c: AccidentCase) = CaseSummaryResponse(
            id = c.id,
            title = c.title,
            caseNumber = c.caseNumber,
            accidentType = c.accidentType,
            accidentTypeLabel = c.accidentType.label,
            accidentDate = c.accidentDate,
            status = c.status,
            progress = CaseProgress.of(c.status),
            hasWorkStop = c.hasWorkStop,
            treatmentStartDate = c.treatmentStartDate,
            treatmentEndDate = c.treatmentEndDate,
            summary = c.description?.trim()?.takeIf { it.isNotEmpty() }?.let {
                val oneLine = it.replace(Regex("\\s+"), " ")
                if (oneLine.length > SUMMARY_LENGTH) oneLine.take(SUMMARY_LENGTH) + "…" else oneLine
            },
            createdAt = c.createdAt,
            updatedAt = c.updatedAt
        )
    }
}

data class CaseResponse(
    val id: Long,
    val title: String,
    /** 공단 접수번호. 사용자가 입력하기 전에는 null */
    val caseNumber: String?,
    val accidentType: AccidentType,
    val accidentTypeLabel: String,
    /** 세부 재해 유형 (예: 추락) */
    val accidentDetail: String?,
    val accidentDate: LocalDate,
    val incidentPlace: String?,
    val jobType: String?,
    val status: CaseStatus,
    val progress: CaseProgress,
    val treatmentStartDate: LocalDate?,
    val treatmentEndDate: LocalDate?,
    val hasWorkStop: Boolean,
    val description: String?,
    val diagnosisName: String?,
    val injuredBodyPart: String?,
    val diagnosisDate: LocalDate?,
    val diagnosisHospitalName: String?,
    val diagnosisSessionId: Long?,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
) {
    companion object {
        fun from(c: AccidentCase) = CaseResponse(
            id = c.id,
            title = c.title,
            caseNumber = c.caseNumber,
            accidentType = c.accidentType,
            accidentTypeLabel = c.accidentType.label,
            accidentDetail = c.accidentDetail,
            accidentDate = c.accidentDate,
            incidentPlace = c.incidentPlace,
            jobType = c.jobType,
            status = c.status,
            progress = CaseProgress.of(c.status),
            treatmentStartDate = c.treatmentStartDate,
            treatmentEndDate = c.treatmentEndDate,
            hasWorkStop = c.hasWorkStop,
            description = c.description,
            diagnosisName = c.diagnosisName,
            injuredBodyPart = c.injuredBodyPart,
            diagnosisDate = c.diagnosisDate,
            diagnosisHospitalName = c.diagnosisHospitalName,
            diagnosisSessionId = c.diagnosisSession?.id,
            createdAt = c.createdAt,
            updatedAt = c.updatedAt
        )
    }
}
