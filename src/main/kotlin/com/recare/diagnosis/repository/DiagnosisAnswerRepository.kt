package com.recare.diagnosis.repository

import com.recare.diagnosis.domain.DiagnosisAnswer
import org.springframework.data.jpa.repository.JpaRepository

interface DiagnosisAnswerRepository : JpaRepository<DiagnosisAnswer, Long> {
    fun findAllBySessionId(sessionId: Long): List<DiagnosisAnswer>
}