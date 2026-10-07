package com.recare.accident.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "document_types")
class DocumentType(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false, unique = true, length = 50)
    var code: String = "",

    @Column(nullable = false, length = 100)
    var name: String = "",

    @Column(length = 255)
    var simpleDescription: String? = null,

    @Column(length = 50)
    var requiredForStage: String? = null,

    val createdAt: LocalDateTime = LocalDateTime.now()
)
