package com.recare.accident.service

import com.recare.accident.domain.CaseDocument
import com.recare.accident.domain.CaseDocumentStatus
import com.recare.accident.dto.AllowedDocumentMediaType
import com.recare.accident.dto.CaseDocumentResponse
import com.recare.accident.dto.DocumentDownload
import com.recare.accident.dto.DocumentTypeResponse
import com.recare.accident.repository.CaseDocumentRepository
import com.recare.accident.repository.DocumentTypeRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import org.springframework.web.multipart.MultipartFile
import java.time.LocalDateTime

@Service
@Transactional(readOnly = true)
class CaseDocumentService(
    private val caseAccess: CaseAccess,
    private val caseDocumentRepository: CaseDocumentRepository,
    private val documentTypeRepository: DocumentTypeRepository,
    private val documentFileStorage: DocumentStorage
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun getDocumentTypes(): List<DocumentTypeResponse> =
        documentTypeRepository.findAll().sortedBy { it.name }.map(DocumentTypeResponse::from)

    fun getDocuments(userId: Long, caseId: Long, status: CaseDocumentStatus?): List<CaseDocumentResponse> {
        caseAccess.owned(userId, caseId)
        val documents = if (status == null) {
            caseDocumentRepository.findByAccidentCaseId(caseId)
        } else {
            caseDocumentRepository.findByAccidentCaseIdAndStatus(caseId, status.name)
        }
        return documents.sortedWith(compareByDescending<CaseDocument> { it.uploadedAt }.thenByDescending { it.id })
            .map(CaseDocumentResponse::from)
    }

    fun getDocument(userId: Long, caseId: Long, documentId: Long): CaseDocumentResponse {
        caseAccess.owned(userId, caseId)
        val document = caseDocumentRepository.findByIdAndAccidentCaseId(documentId, caseId)
            ?: throw NoSuchElementException("케이스 서류를 찾을 수 없습니다.")
        return CaseDocumentResponse.from(document)
    }

    @Transactional
    fun upload(
        userId: Long,
        caseId: Long,
        documentTypeId: Long,
        file: MultipartFile
    ): CaseDocumentResponse {
        val accidentCase = caseAccess.owned(userId, caseId)
        require(!file.isEmpty) { "빈 파일은 첨부할 수 없습니다." }
        require(file.size <= MAX_FILE_SIZE_BYTES) { "파일은 20MB 이하만 첨부할 수 있습니다." }

        val originalFileName = sanitizeFileName(file.originalFilename)
        val bytes = file.bytes
        val mediaType = detectMediaType(bytes)
        validateFileExtension(originalFileName, mediaType)
        val documentType = documentTypeRepository.findById(documentTypeId)
            .orElseThrow { NoSuchElementException("서류 종류를 찾을 수 없습니다.") }
        val key = documentFileStorage.store(caseId, mediaType.extension, bytes)

        try {
            val saved = caseDocumentRepository.saveAndFlush(
                CaseDocument(
                    accidentCase = accidentCase,
                    documentType = documentType,
                    storageKey = key,
                    originalFileName = originalFileName,
                    status = CaseDocumentStatus.UPLOADED.name,
                    contentType = mediaType.mimeType,
                    fileSizeBytes = bytes.size.toLong()
                )
            )
            return CaseDocumentResponse.from(saved)
        } catch (exception: RuntimeException) {
            documentFileStorage.delete(key)
            throw exception
        }
    }

    @Transactional
    fun delete(userId: Long, caseId: Long, documentId: Long) {
        caseAccess.owned(userId, caseId)
        val document = caseDocumentRepository.findByIdAndAccidentCaseIdForUpdate(documentId, caseId)
            ?: throw NoSuchElementException("케이스 서류를 찾을 수 없습니다.")

        check(document.status in DELETABLE_STATUSES) {
            "업로드 직후 또는 반려된 서류만 삭제할 수 있습니다."
        }

        val storageKey = document.storageKey
        caseDocumentRepository.delete(document)
        TransactionSynchronizationManager.registerSynchronization(object : TransactionSynchronization {
            override fun afterCommit() {
                runCatching { documentFileStorage.delete(storageKey) }
                    .onFailure {
                        log.error(
                            "서류 DB 삭제 후 파일 정리에 실패했습니다: caseId={}, documentId={}",
                            caseId,
                            documentId,
                            it
                        )
                    }
            }
        })
    }

    @Transactional
    fun updateStatus(
        userId: Long,
        caseId: Long,
        documentId: Long,
        status: CaseDocumentStatus
    ): CaseDocumentResponse {
        caseAccess.owned(userId, caseId)
        val document = caseDocumentRepository.findByIdAndAccidentCaseIdForUpdate(documentId, caseId)
            ?: throw NoSuchElementException("케이스 서류를 찾을 수 없습니다.")

        check(status == CaseDocumentStatus.PROCESSING) {
            "케이스 소유자는 검토 요청(PROCESSING) 상태로만 변경할 수 있습니다."
        }
        if (document.status == status.name) {
            return CaseDocumentResponse.from(document)
        }
        check(document.status in OWNER_RESUBMITTABLE_STATUSES) {
            "업로드 또는 보완 요청된 서류만 검토 요청으로 변경할 수 있습니다."
        }

        document.status = status.name
        document.updatedAt = LocalDateTime.now()
        return CaseDocumentResponse.from(document)
    }

    fun download(userId: Long, caseId: Long, documentId: Long): DocumentDownload {
        caseAccess.owned(userId, caseId)
        val document = caseDocumentRepository.findByIdAndAccidentCaseId(documentId, caseId)
            ?: throw NoSuchElementException("케이스 서류를 찾을 수 없습니다.")
        val fileName = document.originalFileName ?: "document"
        val storedFile = documentFileStorage.load(document.storageKey)
        return DocumentDownload(
            resource = storedFile.resource,
            contentLength = storedFile.contentLength,
            originalFileName = fileName,
            contentType = document.contentType
        )
    }

    private fun sanitizeFileName(fileName: String?): String {
        val sanitized = fileName.orEmpty()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .filterNot { it.isISOControl() }
            .trim()
        require(sanitized.isNotBlank()) { "파일명이 필요합니다." }
        return sanitized.take(255)
    }

    private fun validateFileExtension(fileName: String, mediaType: AllowedDocumentMediaType) {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        if (extension.isNotBlank()) {
            val accepted = when (mediaType) {
                AllowedDocumentMediaType.PDF -> setOf("pdf")
                AllowedDocumentMediaType.JPEG -> setOf("jpg", "jpeg")
                AllowedDocumentMediaType.PNG -> setOf("png")
            }
            require(extension in accepted) { "파일 확장자와 실제 파일 형식이 일치하지 않습니다." }
        }
    }

    private fun detectMediaType(bytes: ByteArray): AllowedDocumentMediaType {
        val type = when {
            bytes.size >= 5 && bytes.copyOfRange(0, 5).decodeToString() == "%PDF-" -> AllowedDocumentMediaType.PDF
            bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte() ->
                AllowedDocumentMediaType.JPEG
            bytes.size >= 8 && bytes.copyOfRange(0, 8).contentEquals(PNG_SIGNATURE) -> AllowedDocumentMediaType.PNG
            else -> throw IllegalArgumentException("PDF, JPEG, PNG 파일만 첨부할 수 있습니다.")
        }
        return type
    }

    companion object {
        const val MAX_FILE_SIZE_BYTES = 20L * 1024 * 1024
        private val DELETABLE_STATUSES = setOf(
            CaseDocumentStatus.UPLOADED.name,
            CaseDocumentStatus.REJECTED.name
        )
        private val OWNER_RESUBMITTABLE_STATUSES = setOf(
            CaseDocumentStatus.UPLOADED.name,
            CaseDocumentStatus.REVIEW_REQUIRED.name
        )
        private val PNG_SIGNATURE = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        )
    }
}
