package com.recare.accident.repository

import com.recare.accident.domain.CaseDocument
import org.springframework.data.jpa.repository.JpaRepository

interface CaseDocumentRepository : JpaRepository<CaseDocument, Long> {
    fun findByAccidentCaseId(caseId: Long): List<CaseDocument>
    fun findByAccidentCaseIdAndStatus(caseId: Long, status: String): List<CaseDocument>
    fun findByIdAndAccidentCaseId(id: Long, caseId: Long): CaseDocument?
    fun findAllByAccidentCaseUserId(userId: Long): List<CaseDocument>
    fun countByAccidentCaseUserId(userId: Long): Long
}
