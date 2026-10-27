package com.recare.hospital.controller

import com.recare.hospital.dto.HospitalFiltersResponse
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

    @Operation(
        summary = "병원 검색 — 키워드/진료과목/종별/위치 필터, 페이지네이션",
        description = "specialty·hospitalType 은 여러 개 줄 수 있다 (?specialty=정형외과&specialty=재활의학과 또는 쉼표). " +
            "여러 개면 하나라도 맞는 병원. 고를 수 있는 값은 GET /hospitals/filters"
    )
    @SecurityRequirements
    @GetMapping
    fun search(
        @RequestParam keyword: String? = null,
        @RequestParam isDesignated: Boolean? = null,
        @RequestParam(required = false) specialty: List<String>? = null,
        @RequestParam(required = false) hospitalType: List<String>? = null,
        @RequestParam lat: Double? = null,
        @RequestParam lng: Double? = null,
        @RequestParam(defaultValue = "5.0") radiusKm: Double,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): Page<HospitalResponse> {
        return hospitalService.search(keyword, isDesignated, specialty, hospitalType, lat, lng, radiusKm, page, size)
    }

    @Operation(summary = "검색 필터 값 — 고를 수 있는 진료과목·종별 목록")
    @SecurityRequirements
    @GetMapping("/filters")
    fun filters(): HospitalFiltersResponse = hospitalService.filters()

    @Operation(summary = "병원 상세 조회")
    @SecurityRequirements
    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): HospitalResponse {
        return hospitalService.getById(id)
    }
}
