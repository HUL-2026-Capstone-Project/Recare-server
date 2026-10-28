package com.recare.accident.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "case_documents")
class CaseDocument(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    val accidentCase: AccidentCase,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_type_id", nullable = false)
    val documentType: DocumentType,

    /** 내부 저장 키만 보관한다. API 응답이나 다운로드 URL로 직접 노출하지 않는다. */
    @Column(name = "file_url", nullable = false, length = 500)
    var storageKey: String = "",

    @Column(length = 255)
    var originalFileName: String? = null,

    @Column(nullable = false, length = 30)
    var status: String = "",

    @Column(name = "content_type", nullable = false, length = 100)
    var contentType: String = "application/octet-stream",

    @Column(name = "file_size_bytes", nullable = false)
    var fileSizeBytes: Long = 0,

    @Column(columnDefinition = "TEXT")
    var extractedText: String? = null,

    val uploadedAt: LocalDateTime = LocalDateTime.now(),

    var updatedAt: LocalDateTime = LocalDateTime.now()
)
