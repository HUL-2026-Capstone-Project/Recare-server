package com.recare.user.dto

import com.recare.user.domain.TermsType
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

data class TermsAgreementRequest(
    /** SERVICE(필수) · PRIVACY(필수) · SENSITIVE(민감정보, 지금은 선택 — 앱 반영 후 필수) · MARKETING(선택) */
    @field:NotNull
    val termsType: TermsType,

    /** 동의한 약관 문서의 버전. 예: "1.0" */
    @field:NotBlank
    @field:Size(max = 20)
    val termsVersion: String
)
