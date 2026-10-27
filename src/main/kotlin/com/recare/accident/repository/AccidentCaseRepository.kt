package com.recare.accident.repository

import com.recare.accident.domain.AccidentCase
import com.recare.accident.domain.CaseStatus
import org.springframework.data.jpa.repository.JpaRepository

interface AccidentCaseRepository : JpaRepository<AccidentCase, Long> {
    fun findByUserId(userId: Long): List<AccidentCase>
    fun findByUserIdAndStatus(userId: Long, status: CaseStatus): List<AccidentCase>
    fun countByUserIdAndStatusNot(userId: Long, status: CaseStatus): Long
}
