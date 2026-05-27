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
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/diagnosis")
class DiagnosisController(
    private val diagnosisService: DiagnosisService
) {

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