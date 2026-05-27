package com.recare.user.repository

import com.recare.user.domain.TermsAgreement
import org.springframework.data.jpa.repository.JpaRepository

interface TermsAgreementRepository : JpaRepository<TermsAgreement, Long> {

    fun findAllByUserId(userId: Long): List<TermsAgreement>

    fun deleteAllByUserId(userId: Long)
}