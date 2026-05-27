package com.recare.diagnosis.repository

import com.recare.diagnosis.domain.DiagnosisSession
import org.springframework.data.jpa.repository.JpaRepository

interface DiagnosisSessionRepository : JpaRepository<DiagnosisSession, Long> {
    fun findAllByUserId(userId: Long): List<DiagnosisSession>
    fun findByIdAndUserId(id: Long, userId: Long): DiagnosisSession?
}