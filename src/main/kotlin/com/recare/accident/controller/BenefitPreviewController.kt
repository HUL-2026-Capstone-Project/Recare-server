package com.recare.accident.controller

import com.recare.accident.dto.BenefitCalculationResponse
import com.recare.accident.dto.BenefitPreviewRequest
import com.recare.accident.service.BenefitService
import com.recare.auth.security.CustomUserDetails
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@Tag(name = "Benefit", description = "휴업급여 — 법정 산식으로 최소 예상액 계산")
@RestController
@RequestMapping("/api/v1/benefit")
class BenefitPreviewController(
    private val benefitService: BenefitService
) {

    @Operation(
        summary = "휴업급여 미리 계산 — 케이스 없이, 저장·이력 없음",
        description = "홈 계산기용. 응답은 케이스 계산(POST /cases/{id}/benefit/calculate)과 같다. " +
            "재해일을 생략하면 요양 시작일을 재해일로 본다"
    )
    @PostMapping("/preview")
    fun preview(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @Valid @RequestBody request: BenefitPreviewRequest
    ): BenefitCalculationResponse = benefitService.preview(userDetails.user.id, request)
}
