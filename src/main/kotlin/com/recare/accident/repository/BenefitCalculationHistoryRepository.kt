package com.recare.accident.repository

import com.recare.accident.domain.BenefitCalculationHistory
import org.springframework.data.jpa.repository.JpaRepository

interface BenefitCalculationHistoryRepository : JpaRepository<BenefitCalculationHistory, Long> {
    fun findByBenefitIdOrderByCreatedAtDesc(benefitId: Long): List<BenefitCalculationHistory>
}
