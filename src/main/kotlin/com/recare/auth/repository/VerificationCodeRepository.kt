package com.recare.auth.repository

import com.recare.auth.domain.VerificationCode
import com.recare.auth.domain.VerificationPurpose
import com.recare.auth.domain.VerificationType
import org.springframework.data.jpa.repository.JpaRepository

interface VerificationCodeRepository : JpaRepository<VerificationCode, Long> {
    fun findTopByTargetAndTypeAndPurposeOrderByCreatedAtDesc(
        target: String,
        type: VerificationType,
        purpose: VerificationPurpose
    ): VerificationCode?
}
