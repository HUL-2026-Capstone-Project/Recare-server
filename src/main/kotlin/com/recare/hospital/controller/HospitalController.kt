package com.recare.hospital.controller

import com.recare.hospital.dto.HospitalResponse
import com.recare.hospital.service.HospitalService
import org.springframework.data.domain.Page
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/hospitals")
class HospitalController(
    private val hospitalService: HospitalService
) {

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

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): HospitalResponse {
        return hospitalService.getById(id)
    }
}
