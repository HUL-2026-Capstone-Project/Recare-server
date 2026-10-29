package com.recare.accident.repository

import com.recare.accident.domain.CaseDocument
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface CaseDocumentRepository : JpaRepository<CaseDocument, Long> {
    fun findByAccidentCaseId(caseId: Long): List<CaseDocument>
    fun findByAccidentCaseIdAndStatus(caseId: Long, status: String): List<CaseDocument>
    fun findByIdAndAccidentCaseId(id: Long, caseId: Long): CaseDocument?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select document from CaseDocument document where document.id = :documentId and document.accidentCase.id = :caseId")
    fun findByIdAndAccidentCaseIdForUpdate(
        @Param("documentId") documentId: Long,
        @Param("caseId") caseId: Long
    ): CaseDocument?

    fun findAllByAccidentCaseUserId(userId: Long): List<CaseDocument>
    fun countByAccidentCaseUserId(userId: Long): Long
}
