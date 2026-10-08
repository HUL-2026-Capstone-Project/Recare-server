package com.recare.accident.dto

import com.recare.accident.domain.AccidentCase
import com.recare.accident.domain.AccidentType
import com.recare.accident.domain.CaseStatus
import java.time.LocalDate
import java.time.LocalDateTime

/** 목록용. 상세보다 가볍게 돌려준다. */
data class CaseSummaryResponse(
    val id: Long,
    val title: String,
    val caseNumber: String?,
    val accidentType: AccidentType,
    val accidentDate: LocalDate,
    val status: CaseStatus,
    val hasWorkStop: Boolean,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
) {
    companion object {
        fun from(c: AccidentCase) = CaseSummaryResponse(
            id = c.id,
            title = c.title,
            caseNumber = c.caseNumber,
            accidentType = c.accidentType,
            accidentDate = c.accidentDate,
            status = c.status,
            hasWorkStop = c.hasWorkStop,
            createdAt = c.createdAt,
            updatedAt = c.updatedAt
        )
    }
}

data class CaseResponse(
    val id: Long,
    val title: String,
    val caseNumber: String?,
    val accidentType: AccidentType,
    val accidentDate: LocalDate,
    val incidentPlace: String?,
    val jobType: String?,
    val status: CaseStatus,
    val treatmentStartDate: LocalDate?,
    val treatmentEndDate: LocalDate?,
    val hasWorkStop: Boolean,
    val description: String?,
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
            accidentDate = c.accidentDate,
            incidentPlace = c.incidentPlace,
            jobType = c.jobType,
            status = c.status,
            treatmentStartDate = c.treatmentStartDate,
            treatmentEndDate = c.treatmentEndDate,
            hasWorkStop = c.hasWorkStop,
            description = c.description,
            diagnosisSessionId = c.diagnosisSession?.id,
            createdAt = c.createdAt,
            updatedAt = c.updatedAt
        )
    }
}
