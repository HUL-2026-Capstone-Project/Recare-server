package com.recare.diagnosis.dto

data class CreateDiagnosisSessionRequest(
    val entryPoint: String? = "CHATBOT",
    val purposeType: String? = "CHECK_ELIGIBILITY"
)