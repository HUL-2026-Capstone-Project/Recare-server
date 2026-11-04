package com.recare.accident.controller

import com.recare.accident.dto.CaseBranchInfoResponse
import com.recare.accident.dto.UpdateCaseBranchInfoRequest
import com.recare.accident.service.CaseBranchInfoService
import com.recare.auth.security.CustomUserDetails
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@Tag(name = "Case Branch", description = "케이스 지사 정보 관리")
@RestController
@RequestMapping("/api/v1/cases/{id}/branch")
class CaseBranchInfoController(
    private val branchInfoService: CaseBranchInfoService
) {

    @Operation(
        summary = "케이스 지사 정보 조회",
        description = "저장된 정보가 없으면 각 정보와 updatedAt이 null인 응답을 반환합니다."
    )
    @GetMapping
    fun get(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long
    ): CaseBranchInfoResponse = branchInfoService.get(userDetails.user.id, id)

    @Operation(
        summary = "케이스 지사 정보 수정",
        description = "보낸 항목만 수정합니다. 정보가 아직 없으면 첫 요청에서 생성합니다. null 또는 생략한 항목은 변경하지 않습니다."
    )
    @PatchMapping
    fun update(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateCaseBranchInfoRequest
    ): CaseBranchInfoResponse = branchInfoService.update(userDetails.user.id, id, request)
}
