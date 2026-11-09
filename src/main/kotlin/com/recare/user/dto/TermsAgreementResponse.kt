package com.recare.user.dto

import com.recare.user.domain.TermsAgreement
import java.time.LocalDateTime

data class TermsAgreementResponse(
    val id: Long,
    val termsType: String,
    val termsVersion: String,
    val agreed: Boolean,
    val agreedAt: LocalDateTime
) {
    companion object {
        fun from(termsAgreement: TermsAgreement): TermsAgreementResponse {
            return TermsAgreementResponse(
                id = termsAgreement.id,
                termsType = termsAgreement.termsType,
                termsVersion = termsAgreement.termsVersion,
                agreed = termsAgreement.isAgreed,
                agreedAt = termsAgreement.agreedAt
            )
        }
    }
}
