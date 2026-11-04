package com.recare.hospital.repository

import com.recare.hospital.domain.CaseHospital
import org.springframework.data.jpa.repository.JpaRepository

interface CaseHospitalRepository : JpaRepository<CaseHospital, Long> {
    fun findByAccidentCaseId(caseId: Long): List<CaseHospital>
    fun findAllByAccidentCaseIdOrderByRegisteredAtAscIdAsc(caseId: Long): List<CaseHospital>
    fun findByAccidentCaseIdAndIsCurrentTrue(caseId: Long): CaseHospital?
    fun findByAccidentCaseIdAndHospitalId(caseId: Long, hospitalId: Long): CaseHospital?
    fun existsByAccidentCaseIdAndHospitalId(caseId: Long, hospitalId: Long): Boolean
}
