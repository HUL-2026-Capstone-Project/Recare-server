package com.recare.hospital.repository

import com.recare.hospital.domain.Hospital
import org.springframework.data.jpa.repository.JpaRepository

interface HospitalRepository : JpaRepository<Hospital, Long> {
    fun existsByInstitutionCode(institutionCode: String): Boolean
    fun findByIsDesignatedTrue(): List<Hospital>
    fun findByNameContaining(name: String): List<Hospital>
}
