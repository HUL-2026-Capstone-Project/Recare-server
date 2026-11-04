package com.recare.hospital.controller

import com.recare.auth.security.CustomUserDetails
import com.recare.hospital.dto.CaseHospitalResponse
import com.recare.hospital.dto.ConnectCaseHospitalRequest
import com.recare.hospital.service.CaseHospitalService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@Tag(name = "Case Hospital", description = "케이스에 연결된 병원 관리")
@RestController
@RequestMapping("/api/v1/cases/{id}/hospitals")
class CaseHospitalController(
    private val caseHospitalService: CaseHospitalService
) {

    @Operation(summary = "케이스 연결 병원 목록")
    @GetMapping
    fun list(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long
    ): List<CaseHospitalResponse> = caseHospitalService.list(userDetails.user.id, id)

    @Operation(
        summary = "케이스에 병원 연결",
        description = "아직 현재 병원이 없으면 첫 연결을 현재 병원으로 지정합니다. 이미 연결된 병원은 중복 연결할 수 없습니다."
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun connect(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @Valid @RequestBody request: ConnectCaseHospitalRequest
    ): CaseHospitalResponse = caseHospitalService.connect(userDetails.user.id, id, request.hospitalId)

    @Operation(
        summary = "케이스의 현재 병원 변경",
        description = "이미 케이스에 연결된 병원만 현재 병원으로 지정할 수 있습니다."
    )
    @PatchMapping("/{hospital_id}")
    fun changeCurrent(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @PathVariable("hospital_id") hospitalId: Long
    ): CaseHospitalResponse = caseHospitalService.changeCurrent(userDetails.user.id, id, hospitalId)

    @Operation(
        summary = "케이스에서 병원 연결 해제",
        description = "현재 병원을 해제해도 다른 병원을 자동으로 현재 병원으로 지정하지 않습니다."
    )
    @DeleteMapping("/{hospital_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun disconnect(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @PathVariable("hospital_id") hospitalId: Long
    ) = caseHospitalService.disconnect(userDetails.user.id, id, hospitalId)
}
