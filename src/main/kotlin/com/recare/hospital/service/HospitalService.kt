package com.recare.hospital.service

import com.recare.hospital.dto.HospitalResponse
import com.recare.hospital.domain.Hospital
import com.recare.hospital.domain.HospitalFilters
import com.recare.hospital.dto.HospitalFiltersResponse
import com.recare.hospital.repository.HospitalRepository
import com.recare.hospital.repository.HospitalSpecialtyRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class HospitalService(
    private val hospitalRepository: HospitalRepository,
    private val specialtyRepository: HospitalSpecialtyRepository
) {

    fun search(
        keyword: String?,
        isDesignated: Boolean?,
        specialties: List<String>?,
        hospitalTypes: List<String>?,
        lat: Double?,
        lng: Double?,
        radiusKm: Double = 5.0,
        page: Int = 0,
        size: Int = 20
    ): Page<HospitalResponse> {
        val pageable = PageRequest.of(page, size, Sort.by("name"))
        // 빈 목록을 IN 에 넘기면 SQL 이 깨지므로 "전체" 플래그와 자리채움 값을 같이 넘긴다
        val types = hospitalTypes.orEmpty().map(String::trim).filter(String::isNotEmpty)
        val specs = specialties.orEmpty().map(String::trim).filter(String::isNotEmpty)
        val typeArg = types.ifEmpty { listOf(NONE) }
        val specArg = specs.ifEmpty { listOf(NONE) }

        val hospitals = if (lat != null && lng != null) {
            hospitalRepository.searchNearby(lat, lng, radiusKm, keyword, isDesignated,
                types.isEmpty(), typeArg, specs.isEmpty(), specArg, pageable)
        } else {
            hospitalRepository.search(keyword, isDesignated, types.isEmpty(), typeArg, specs.isEmpty(), specArg, pageable)
        }
        val specialtiesById = specialtiesOf(hospitals.content)
        return hospitals.map { h ->
            val distance = if (lat != null && lng != null) {
                calcDistance(lat, lng, h.latitude?.toDouble(), h.longitude?.toDouble())
            } else null
            HospitalResponse.from(h, specialtiesById[h.id].orEmpty(), distance)
        }
    }

    /** 검색에서 고를 수 있는 진료과목·종별 목록 */
    fun filters() = HospitalFiltersResponse(
        specialties = HospitalFilters.SPECIALTIES.values.toList(),
        hospitalTypes = HospitalFilters.HOSPITAL_TYPES
    )

    /** 한 페이지 병원들의 진료과목을 쿼리 한 번으로 가져온다. 순서는 [HospitalFilters.SPECIALTIES] 순 */
    private fun specialtiesOf(hospitals: List<Hospital>): Map<Long, List<String>> {
        if (hospitals.isEmpty()) return emptyMap()
        val order = HospitalFilters.SPECIALTIES.values.withIndex().associate { it.value to it.index }
        return specialtyRepository.findByHospitalIdIn(hospitals.map { it.id })
            .groupBy({ it.hospital.id }, { it.name })
            .mapValues { (_, names) -> names.sortedBy { order[it] ?: Int.MAX_VALUE } }
    }

    fun getById(id: Long): HospitalResponse {
        val hospital = hospitalRepository.findById(id)
            .orElseThrow { NoSuchElementException("병원을 찾을 수 없습니다. id=$id") }
        return HospitalResponse.from(hospital, specialtiesOf(listOf(hospital))[hospital.id].orEmpty())
    }

    companion object {
        private const val NONE = "__NONE__"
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
