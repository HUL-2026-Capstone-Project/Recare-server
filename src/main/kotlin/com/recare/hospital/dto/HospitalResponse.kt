package com.recare.hospital.dto

import com.recare.hospital.domain.Hospital
import io.swagger.v3.oas.annotations.media.Schema

data class HospitalResponse(
    val id: Long,
    val institutionCode: String,
    val name: String,
    val postalCode: String?,
    val address: String,
    val phone: String?,
    @get:Schema(name = "isDesignated")
    val isDesignated: Boolean,
    /** 진료과목을 쉼표로 이은 문자열 (예: "정형외과,재활의학과"). 없으면 null. 새 코드는 [specialties] 를 쓴다 */
    val specialty: String?,
    /** 진료과목 목록. 없으면 빈 배열 */
    val specialties: List<String> = emptyList(),
    /** 심평원 종별 (상급종합, 종합병원, 병원, 의원 …). 모르면 null */
    val hospitalType: String? = null,
    val supportsCompensation: Boolean,
    val latitude: Double?,
    val longitude: Double?,
    val distance: Double? = null
) {
    companion object {
        fun from(hospital: Hospital, specialties: List<String> = emptyList(), distance: Double? = null) = HospitalResponse(
            id = hospital.id,
            institutionCode = hospital.institutionCode,
            name = hospital.name,
            postalCode = hospital.postalCode,
            address = hospital.address,
            phone = hospital.phone,
            isDesignated = hospital.isDesignated,
            specialty = specialties.joinToString(",").ifEmpty { null },
            specialties = specialties,
            hospitalType = hospital.hospitalType,
            supportsCompensation = hospital.supportsCompensation,
            latitude = hospital.latitude?.toDouble(),
            longitude = hospital.longitude?.toDouble(),
            distance = distance
        )
    }
}
