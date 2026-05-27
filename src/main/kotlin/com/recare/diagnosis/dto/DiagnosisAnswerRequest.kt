package com.recare.diagnosis.dto

import jakarta.validation.constraints.NotBlank

data class DiagnosisAnswerRequest(
    @field:NotBlank
    val questionKey: String,

    @field:NotBlank
    val answerType: String,

    val answerValue: String?
)