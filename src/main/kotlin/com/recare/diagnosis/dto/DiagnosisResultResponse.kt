package com.recare.diagnosis.dto

data class DiagnosisResultResponse(
    val sessionId: Long,
    val resultSummary: String,
    val recommendedAction: String,
    val requiredDocuments: List<String>,
    val nextActions: List<String>
)