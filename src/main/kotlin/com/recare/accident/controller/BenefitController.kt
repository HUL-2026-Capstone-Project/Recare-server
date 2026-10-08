package com.recare.accident.controller

import com.recare.accident.dto.*
import com.recare.accident.service.BenefitService
import com.recare.auth.security.CustomUserDetails
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@Tag(name = "Benefit", description = "휴업급여 — 법정 산식으로 최소 예상액 계산")
@RestController
@RequestMapping("/api/v1/cases/{id}/benefit")
class BenefitController(
    private val benefitService: BenefitService
) {

    @Operation(summary = "휴업급여 입력값·마지막 계산 결과 조회")
    @GetMapping
    fun get(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long
    ): BenefitResponse = benefitService.get(userDetails.user.id, id)

    @Operation(summary = "휴업급여 입력값 등록")
    @PostMapping
    fun create(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @Valid @RequestBody request: BenefitInputRequest
    ): BenefitResponse = benefitService.create(userDetails.user.id, id, request)

    @Operation(summary = "휴업급여 입력값 수정 — 보낸 항목만 변경")
    @PatchMapping
    fun update(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @Valid @RequestBody request: BenefitInputRequest
    ): BenefitResponse = benefitService.update(userDetails.user.id, id, request)

    @Operation(summary = "휴업급여 계산 실행 — 본문을 보내면 저장 후 계산. 이력이 남는다")
    @PostMapping("/calculate")
    fun calculate(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @Valid @RequestBody(required = false) request: BenefitInputRequest?
    ): BenefitCalculationResponse = benefitService.calculate(userDetails.user.id, id, request)

    @Operation(summary = "휴업급여 계산 이력 — 최신순")
    @GetMapping("/histories")
    fun histories(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long
    ): List<BenefitHistoryResponse> = benefitService.histories(userDetails.user.id, id)
}
