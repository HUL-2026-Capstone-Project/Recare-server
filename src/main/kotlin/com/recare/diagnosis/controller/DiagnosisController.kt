package com.recare.diagnosis.controller

import com.recare.auth.security.CustomUserDetails
import com.recare.diagnosis.dto.CreateDiagnosisSessionRequest
import com.recare.diagnosis.dto.DiagnosisAnswerRequest
import com.recare.diagnosis.dto.DiagnosisAnswerResponse
import com.recare.diagnosis.dto.DiagnosisResultResponse
import com.recare.diagnosis.dto.DiagnosisSessionResponse
import com.recare.diagnosis.service.DiagnosisService
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.*

@Tag(name = "Diagnosis", description = "산재 자가진단 세션")
@RestController
@RequestMapping("/api/v1/diagnosis")
class DiagnosisController(
    private val diagnosisService: DiagnosisService
) {

    @Operation(summary = "진단 세션 생성")
    @PostMapping("/sessions")
    fun createSession(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @RequestBody request: CreateDiagnosisSessionRequest
    ): DiagnosisSessionResponse {
        return diagnosisService.createSession(
            userId = userDetails.user.id,
            request = request
        )
    }

    @Operation(summary = "진단 세션 조회")
    @GetMapping("/sessions/{id}")
    fun getSession(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long
    ): DiagnosisSessionResponse {
        return diagnosisService.getSession(
            userId = userDetails.user.id,
            sessionId = id
        )
    }

    @Operation(summary = "답변 목록 조회")
    @GetMapping("/sessions/{id}/answers")
    fun getAnswers(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long
    ): List<DiagnosisAnswerResponse> {
        return diagnosisService.getAnswers(
            userId = userDetails.user.id,
            sessionId = id
        )
    }

    @Operation(summary = "답변 저장")
    @PostMapping("/sessions/{id}/answers")
    fun saveAnswer(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @Valid @RequestBody request: DiagnosisAnswerRequest
    ): DiagnosisAnswerResponse {
        return diagnosisService.saveAnswer(
            userId = userDetails.user.id,
            sessionId = id,
            request = request
        )
    }

    @Operation(summary = "세션 완료 처리")
    @PatchMapping("/sessions/{id}/complete")
    fun completeSession(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long
    ): DiagnosisSessionResponse {
        return diagnosisService.completeSession(
            userId = userDetails.user.id,
            sessionId = id
        )
    }

    @Operation(summary = "진단 결과 조회")
    @GetMapping("/sessions/{id}/result")
    fun getResult(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long
    ): DiagnosisResultResponse {
        return diagnosisService.getResult(
            userId = userDetails.user.id,
            sessionId = id
        )
    }
}