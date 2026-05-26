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

    @Column(nullable = false, length = 500)
    var fileUrl: String = "",

    @Column(length = 255)
    var originalFileName: String? = null,

    @Column(nullable = false, length = 30)
    var status: String = "",

    @Column(columnDefinition = "TEXT")
    var extractedText: String? = null,

    val uploadedAt: LocalDateTime = LocalDateTime.now(),

    var updatedAt: LocalDateTime = LocalDateTime.now()
)
