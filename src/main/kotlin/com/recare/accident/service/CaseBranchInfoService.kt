package com.recare.accident.service

import com.recare.accident.domain.CaseBranchInfo
import com.recare.accident.dto.CaseBranchInfoResponse
import com.recare.accident.dto.UpdateCaseBranchInfoRequest
import com.recare.accident.repository.CaseBranchInfoRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
@Transactional(readOnly = true)
class CaseBranchInfoService(
    private val caseAccess: CaseAccess,
    private val branchInfoRepository: CaseBranchInfoRepository
) {

    fun get(userId: Long, caseId: Long): CaseBranchInfoResponse {
        caseAccess.owned(userId, caseId)
        return branchInfoRepository.findByAccidentCaseId(caseId)
            ?.let(CaseBranchInfoResponse::from)
            ?: CaseBranchInfoResponse.empty()
    }

    @Transactional
    fun update(userId: Long, caseId: Long, request: UpdateCaseBranchInfoRequest): CaseBranchInfoResponse {
        val accidentCase = caseAccess.owned(userId, caseId)
        require(!request.isEmpty()) { "수정할 지사 정보가 하나 이상 필요합니다." }

        val info = branchInfoRepository.findByAccidentCaseId(caseId)
            ?: CaseBranchInfo(accidentCase = accidentCase)

        request.originalBranchName?.let { info.originalBranchName = it }
        request.currentBranchName?.let { info.currentBranchName = it }
        request.originalBranchDesc?.let { info.originalBranchDesc = it }
        request.currentBranchDesc?.let { info.currentBranchDesc = it }
        request.note?.let { info.note = it }
        info.updatedAt = LocalDateTime.now()

        return CaseBranchInfoResponse.from(branchInfoRepository.save(info))
    }
}
