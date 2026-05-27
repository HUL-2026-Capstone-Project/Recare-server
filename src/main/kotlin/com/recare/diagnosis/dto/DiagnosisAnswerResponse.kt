package com.recare.diagnosis.dto

import com.recare.diagnosis.domain.DiagnosisAnswer
import java.time.LocalDateTime

data class DiagnosisAnswerResponse(
    val id: Long,
    val questionKey: String,
    val answerType: String,
    val answerValue: String?,
    val createdAt: LocalDateTime
) {
    companion object {
        fun from(answer: DiagnosisAnswer): DiagnosisAnswerResponse {
            return DiagnosisAnswerResponse(
                id = answer.id,
                questionKey = answer.questionKey,
                answerType = answer.answerType,
                answerValue = answer.answerValue,
                createdAt = answer.createdAt
            )
        }
    }
}