package com.recare.accident.service

import org.springframework.core.io.Resource

interface DocumentStorage {
    fun store(caseId: Long, extension: String, bytes: ByteArray): String
    fun load(key: String): StoredDocumentFile
    fun delete(key: String)
}

data class StoredDocumentFile(
    val resource: Resource,
    val contentLength: Long
)
