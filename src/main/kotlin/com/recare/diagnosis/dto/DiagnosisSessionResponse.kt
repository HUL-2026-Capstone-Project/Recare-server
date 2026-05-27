package com.recare.diagnosis.dto

import com.recare.diagnosis.domain.DiagnosisSession
import java.time.LocalDateTime

data class DiagnosisSessionResponse(
    val id: Long,
    val status: String,
    val entryPoint: String?,
    val purposeType: String?,
    val resultSummary: String?,
    val recommendedAction: String?,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
) {
    companion object {
        fun from(session: DiagnosisSession): DiagnosisSessionResponse {
            return DiagnosisSessionResponse(
                id = session.id,
                status = session.status,
                entryPoint = session.entryPoint,
                purposeType = session.purposeType,
                resultSummary = session.resultSummary,
                recommendedAction = session.recommendedAction,
                createdAt = session.createdAt,
                updatedAt = session.updatedAt
            )
        }
    }
}