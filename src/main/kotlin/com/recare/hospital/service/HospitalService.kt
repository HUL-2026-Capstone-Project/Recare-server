package com.recare.hospital.service

import com.recare.hospital.dto.HospitalResponse
import com.recare.hospital.repository.HospitalRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class HospitalService(
    private val hospitalRepository: HospitalRepository
) {

    fun search(
        keyword: String?,
        isDesignated: Boolean?,
        specialty: String?,
        lat: Double?,
        lng: Double?,
        radiusKm: Double = 5.0,
        page: Int = 0,
        size: Int = 20
    ): Page<HospitalResponse> {
        val pageable = PageRequest.of(page, size, Sort.by("name"))

        return if (lat != null && lng != null) {
            hospitalRepository.searchNearby(lat, lng, radiusKm, keyword, isDesignated, specialty, pageable)
                .map { hospital ->
                    val distance = calcDistance(lat, lng, hospital.latitude?.toDouble(), hospital.longitude?.toDouble())
                    HospitalResponse.from(hospital, distance)
                }
        } else {
            hospitalRepository.search(keyword, isDesignated, specialty, pageable)
                .map { HospitalResponse.from(it) }
        }
    }

    fun getById(id: Long): HospitalResponse {
        val hospital = hospitalRepository.findById(id)
            .orElseThrow { NoSuchElementException("병원을 찾을 수 없습니다. id=$id") }
        return HospitalResponse.from(hospital)
    }

    private fun calcDistance(lat1: Double, lng1: Double, lat2: Double?, lng2: Double?): Double? {
        if (lat2 == null || lng2 == null) return null
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = Math.sin(dLat / 2).let { it * it } +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLng / 2).let { it * it }
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    }
}
