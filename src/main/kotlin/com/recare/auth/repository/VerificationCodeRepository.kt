package com.recare.auth.repository

import com.recare.auth.domain.VerificationCode
import org.springframework.data.jpa.repository.JpaRepository

interface VerificationCodeRepository : JpaRepository<VerificationCode, Long> {
    fun findTopByPhoneOrderByCreatedAtDesc(phone: String): VerificationCode?
}