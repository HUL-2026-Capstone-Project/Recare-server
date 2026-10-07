package com.recare.hospital.controller

import com.recare.hospital.dto.HospitalResponse
import com.recare.hospital.service.HospitalService
import org.springframework.data.domain.Page
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import io.swagger.v3.oas.annotations.security.SecurityRequirements
import org.springframework.web.bind.annotation.*

@Tag(name = "Hospital", description = "산재보험 지정의료기관 검색 (인증 불필요)")
@RestController
@RequestMapping("/api/v1/hospitals")
class HospitalController(
    private val hospitalService: HospitalService
) {

    @Operation(summary = "병원 검색 — 키워드/진료과목/위치 필터, 페이지네이션")
    @SecurityRequirements
    @GetMapping
    fun search(
        @RequestParam keyword: String? = null,
        @RequestParam isDesignated: Boolean? = null,
        @RequestParam specialty: String? = null,
        @RequestParam lat: Double? = null,
        @RequestParam lng: Double? = null,
        @RequestParam(defaultValue = "5.0") radiusKm: Double,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): Page<HospitalResponse> {
        return hospitalService.search(keyword, isDesignated, specialty, lat, lng, radiusKm, page, size)
    }

    @Operation(summary = "병원 상세 조회")
    @SecurityRequirements
    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): HospitalResponse {
        return hospitalService.getById(id)
    }
}
