package com.recare.accident.repository

import com.recare.accident.domain.BenefitTemporaryDisability
import org.springframework.data.jpa.repository.JpaRepository

interface BenefitTemporaryDisabilityRepository : JpaRepository<BenefitTemporaryDisability, Long> {
    fun findByAccidentCaseId(caseId: Long): BenefitTemporaryDisability?
}
