package com.recare.accident.repository

import com.recare.accident.domain.AccidentCase
import org.springframework.data.jpa.repository.JpaRepository

interface AccidentCaseRepository : JpaRepository<AccidentCase, Long> {
    fun findByUserId(userId: Long): List<AccidentCase>
    fun findByUserIdAndStatus(userId: Long, status: String): List<AccidentCase>
}
