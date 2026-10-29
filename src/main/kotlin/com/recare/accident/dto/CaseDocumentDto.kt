package com.recare.accident.dto

import com.recare.accident.domain.CaseDocument
import com.recare.accident.domain.CaseDocumentStatus
import com.recare.accident.domain.DocumentType
import org.springframework.core.io.Resource
import java.time.LocalDateTime

data class CaseDocumentResponse(
    val id: Long,
    val documentTypeId: Long,
    val documentTypeCode: String,
    val documentTypeName: String,
    val originalFileName: String?,
    val contentType: String,
    val fileSizeBytes: Long,
    val status: String,
    val uploadedAt: LocalDateTime
) {
    companion object {
        fun from(document: CaseDocument) = CaseDocumentResponse(
            id = document.id,
            documentTypeId = document.documentType.id,
            documentTypeCode = document.documentType.code,
            documentTypeName = document.documentType.name,
            originalFileName = document.originalFileName,
            contentType = document.contentType,
            fileSizeBytes = document.fileSizeBytes,
            status = document.status,
            uploadedAt = document.uploadedAt
        )
    }
}

data class DocumentTypeResponse(
    val id: Long,
    val code: String,
    val name: String,
    val simpleDescription: String?,
    val requiredForStage: String?
) {
    companion object {
        fun from(type: DocumentType) = DocumentTypeResponse(
            id = type.id,
            code = type.code,
            name = type.name,
            simpleDescription = type.simpleDescription,
            requiredForStage = type.requiredForStage
        )
    }
}

data class DocumentDownload(
    val resource: Resource,
    val contentLength: Long,
    val originalFileName: String,
    val contentType: String
)

enum class AllowedDocumentMediaType(val mimeType: String, val extension: String) {
    PDF("application/pdf", "pdf"),
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png")
}

data class UpdateCaseDocumentStatusRequest(
    val status: CaseDocumentStatus
)
