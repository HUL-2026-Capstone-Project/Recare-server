package com.recare.hospital.repository

import com.recare.hospital.domain.Hospital
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface HospitalRepository : JpaRepository<Hospital, Long> {

    fun existsByInstitutionCode(institutionCode: String): Boolean

    @Query("""
        SELECT h FROM Hospital h
        WHERE (:keyword IS NULL OR h.name LIKE %:keyword% OR h.address LIKE %:keyword%)
        AND (:isDesignated IS NULL OR h.isDesignated = :isDesignated)
        AND (:specialty IS NULL OR h.specialty LIKE %:specialty%)
    """)
    fun search(
        @Param("keyword") keyword: String?,
        @Param("isDesignated") isDesignated: Boolean?,
        @Param("specialty") specialty: String?,
        pageable: Pageable
    ): Page<Hospital>

    @Query("""
        SELECT h FROM Hospital h
        WHERE h.latitude IS NOT NULL AND h.longitude IS NOT NULL
        AND (:keyword IS NULL OR h.name LIKE %:keyword% OR h.address LIKE %:keyword%)
        AND (:isDesignated IS NULL OR h.isDesignated = :isDesignated)
        AND (:specialty IS NULL OR h.specialty LIKE %:specialty%)
        AND (6371 * acos(cos(radians(:lat)) * cos(radians(h.latitude)) *
            cos(radians(h.longitude) - radians(:lng)) +
            sin(radians(:lat)) * sin(radians(h.latitude)))) <= :radiusKm
        ORDER BY (6371 * acos(cos(radians(:lat)) * cos(radians(h.latitude)) *
            cos(radians(h.longitude) - radians(:lng)) +
            sin(radians(:lat)) * sin(radians(h.latitude)))) ASC
    """)
    fun searchNearby(
        @Param("lat") lat: Double,
        @Param("lng") lng: Double,
        @Param("radiusKm") radiusKm: Double,
        @Param("keyword") keyword: String?,
        @Param("isDesignated") isDesignated: Boolean?,
        @Param("specialty") specialty: String?,
        pageable: Pageable
    ): Page<Hospital>
}
