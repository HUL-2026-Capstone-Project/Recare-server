package com.recare.accident.dto

import com.recare.accident.domain.CaseBranchInfo
import jakarta.validation.constraints.Size
import java.time.LocalDateTime

data class UpdateCaseBranchInfoRequest(
    @field:Size(max = 100)
    val originalBranchName: String? = null,

    @field:Size(max = 100)
    val currentBranchName: String? = null,

    @field:Size(max = 255)
    val originalBranchDesc: String? = null,

    @field:Size(max = 255)
    val currentBranchDesc: String? = null,

    @field:Size(max = 255)
    val note: String? = null
) {
    fun isEmpty(): Boolean = originalBranchName == null && currentBranchName == null &&
        originalBranchDesc == null && currentBranchDesc == null && note == null
}

data class CaseBranchInfoResponse(
    val originalBranchName: String?,
    val currentBranchName: String?,
    val originalBranchDesc: String?,
    val currentBranchDesc: String?,
    val note: String?,
    val updatedAt: LocalDateTime?
) {
    companion object {
        fun from(info: CaseBranchInfo) = CaseBranchInfoResponse(
            originalBranchName = info.originalBranchName,
            currentBranchName = info.currentBranchName,
            originalBranchDesc = info.originalBranchDesc,
            currentBranchDesc = info.currentBranchDesc,
            note = info.note,
            updatedAt = info.updatedAt
        )

        fun empty() = CaseBranchInfoResponse(
            originalBranchName = null,
            currentBranchName = null,
            originalBranchDesc = null,
            currentBranchDesc = null,
            note = null,
            updatedAt = null
        )
    }
}
