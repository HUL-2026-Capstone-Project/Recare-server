package com.recare.hospital.dto

/** 병원 검색 필터 칩에 쓸 값 */
data class HospitalFiltersResponse(
    /** 진료과목 이름. specialty 파라미터에 그대로 넣는다 */
    val specialties: List<String>,
    /** 종별 이름. hospitalType 파라미터에 그대로 넣는다 */
    val hospitalTypes: List<String>
)
