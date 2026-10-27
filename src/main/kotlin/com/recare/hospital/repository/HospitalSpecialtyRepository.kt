package com.recare.hospital.repository

import com.recare.hospital.domain.HospitalSpecialty
import org.springframework.data.jpa.repository.JpaRepository

interface HospitalSpecialtyRepository : JpaRepository<HospitalSpecialty, Long> {
    fun findByHospitalIdIn(hospitalIds: Collection<Long>): List<HospitalSpecialty>
}
