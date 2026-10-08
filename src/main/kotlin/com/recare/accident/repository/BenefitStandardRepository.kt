package com.recare.accident.repository

import com.recare.accident.domain.BenefitStandard
import org.springframework.data.jpa.repository.JpaRepository

interface BenefitStandardRepository : JpaRepository<BenefitStandard, Long> {
    fun findAllByOrderByYearAsc(): List<BenefitStandard>
    fun existsByYear(year: Int): Boolean
}
