package com.recare.accident.repository

import com.recare.accident.domain.DocumentType
import org.springframework.data.jpa.repository.JpaRepository

interface DocumentTypeRepository : JpaRepository<DocumentType, Long> {
    fun findByCode(code: String): DocumentType?
}
