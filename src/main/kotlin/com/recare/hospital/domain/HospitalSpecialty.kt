package com.recare.hospital.domain

import jakarta.persistence.*

/**
 * 병원의 진료과목. 건강보험심사평가원 병원정보서비스의 진료과목 코드(dgsbjtCd) 기준이며
 * 한 병원에 여러 개가 붙는다. 적재는 `scripts/import_hira_hospitals.py` 로 한다.
 */
@Entity
@Table(
    name = "hospital_specialties",
    uniqueConstraints = [UniqueConstraint(name = "uk_hospital_specialty", columnNames = ["hospital_id", "code"])],
    indexes = [Index(name = "idx_hospital_specialty_name", columnList = "name")]
)
class HospitalSpecialty(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hospital_id", nullable = false)
    val hospital: Hospital,

    /** 심평원 진료과목 코드 (예: 05) */
    @Column(nullable = false, length = 4)
    val code: String,

    /** 진료과목 이름 (예: 정형외과) */
    @Column(nullable = false, length = 30)
    val name: String
)
