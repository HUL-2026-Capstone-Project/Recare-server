package com.recare.hospital.dto

import com.fasterxml.jackson.annotation.JsonProperty
import com.recare.hospital.domain.Hospital

data class HospitalResponse(
    val id: Long,
    val institutionCode: String,
    val name: String,
    val postalCode: String?,
    val address: String,
    val phone: String?,
    @get:JsonProperty("isDesignated")
    val isDesignated: Boolean,
    val specialty: String?,
    val supportsCompensation: Boolean,
    val latitude: Double?,
    val longitude: Double?,
    val distance: Double? = null
) {
    companion object {
        fun from(hospital: Hospital, distance: Double? = null) = HospitalResponse(
            id = hospital.id,
            institutionCode = hospital.institutionCode,
            name = hospital.name,
            postalCode = hospital.postalCode,
            address = hospital.address,
            phone = hospital.phone,
            isDesignated = hospital.isDesignated,
            specialty = hospital.specialty,
            supportsCompensation = hospital.supportsCompensation,
            latitude = hospital.latitude?.toDouble(),
            longitude = hospital.longitude?.toDouble(),
            distance = distance
        )
    }
}
