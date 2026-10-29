package com.recare.accident.controller

import com.recare.accident.domain.CaseDocumentStatus
import com.recare.accident.dto.CaseDocumentResponse
import com.recare.accident.dto.DocumentTypeResponse
import com.recare.accident.dto.UpdateCaseDocumentStatusRequest
import com.recare.accident.service.CaseDocumentService
import com.recare.auth.security.CustomUserDetails
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.core.io.Resource
import org.springframework.http.CacheControl
import org.springframework.http.ContentDisposition
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.nio.charset.StandardCharsets

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Case Document", description = "케이스 서류 목록·첨부·다운로드")
class CaseDocumentController(
    private val caseDocumentService: CaseDocumentService
) {
    @Operation(summary = "서류 종류 목록")
    @GetMapping("/document-types")
    fun getDocumentTypes(): List<DocumentTypeResponse> = caseDocumentService.getDocumentTypes()

    @Operation(summary = "케이스 서류 목록", description = "status 를 지정하면 해당 상태만 조회합니다.")
    @GetMapping("/cases/{caseId}/documents")
    fun getDocuments(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable caseId: Long,
        @RequestParam(required = false) status: CaseDocumentStatus?
    ): List<CaseDocumentResponse> =
        caseDocumentService.getDocuments(userDetails.user.id, caseId, status)

    @Operation(summary = "케이스 서류 상세 및 상태 조회")
    @GetMapping("/cases/{caseId}/documents/{documentId}")
    fun getDocument(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable caseId: Long,
        @PathVariable documentId: Long
    ): CaseDocumentResponse =
        caseDocumentService.getDocument(userDetails.user.id, caseId, documentId)

    @Operation(summary = "케이스 서류 첨부", description = "PDF/JPEG/PNG, 최대 20MB")
    @PostMapping(
        "/cases/{caseId}/documents",
        consumes = [MediaType.MULTIPART_FORM_DATA_VALUE]
    )
    fun upload(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable caseId: Long,
        @RequestParam documentTypeId: Long,
        @RequestPart("file") file: MultipartFile
    ): CaseDocumentResponse =
        caseDocumentService.upload(userDetails.user.id, caseId, documentTypeId, file)

    @Operation(summary = "케이스 서류 삭제", description = "케이스 소유자가 업로드 직후 또는 반려된 서류를 삭제합니다.")
    @DeleteMapping("/cases/{caseId}/documents/{documentId}")
    fun deleteDocument(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable caseId: Long,
        @PathVariable documentId: Long
    ): ResponseEntity<Void> {
        caseDocumentService.delete(userDetails.user.id, caseId, documentId)
        return ResponseEntity.noContent().build()
    }

    @Operation(
        summary = "케이스 서류 상태 변경",
        description = "케이스 소유자는 업로드 또는 보완 요청된 서류를 검토 요청(PROCESSING) 상태로 변경할 수 있습니다."
    )
    @PatchMapping("/cases/{caseId}/documents/{documentId}/status")
    fun updateDocumentStatus(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable caseId: Long,
        @PathVariable documentId: Long,
        @RequestBody request: UpdateCaseDocumentStatusRequest
    ): CaseDocumentResponse = caseDocumentService.updateStatus(
        userId = userDetails.user.id,
        caseId = caseId,
        documentId = documentId,
        status = request.status
    )

    @Operation(summary = "케이스 서류 다운로드")
    @GetMapping("/cases/{caseId}/documents/{documentId}/download")
    fun download(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable caseId: Long,
        @PathVariable documentId: Long
    ): ResponseEntity<Resource> {
        val document = caseDocumentService.download(userDetails.user.id, caseId, documentId)
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(document.contentType))
            .contentLength(document.contentLength)
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment()
                    .filename(document.originalFileName, StandardCharsets.UTF_8)
                    .build()
                    .toString()
            )
            .header("X-Content-Type-Options", "nosniff")
            .cacheControl(CacheControl.noStore())
            .body(document.resource)
    }
}
