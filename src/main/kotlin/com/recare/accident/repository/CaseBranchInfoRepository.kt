package com.recare.accident.repository

import com.recare.accident.domain.CaseBranchInfo
import org.springframework.data.jpa.repository.JpaRepository

interface CaseBranchInfoRepository : JpaRepository<CaseBranchInfo, Long> {
    fun findByAccidentCaseId(caseId: Long): CaseBranchInfo?
}
