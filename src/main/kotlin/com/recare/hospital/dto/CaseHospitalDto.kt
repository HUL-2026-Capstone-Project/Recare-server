package com.recare.hospital.dto

import com.recare.hospital.domain.CaseHospital
import jakarta.validation.constraints.Positive
import java.time.LocalDateTime

data class ConnectCaseHospitalRequest(
    @field:Positive(message = "hospitalId는 0보다 커야 합니다.")
    val hospitalId: Long
)

data class CaseHospitalResponse(
    val hospital: HospitalResponse,
    val isCurrent: Boolean,
    val registeredAt: LocalDateTime
) {
    companion object {
        fun from(caseHospital: CaseHospital) = CaseHospitalResponse(
            hospital = HospitalResponse.from(caseHospital.hospital),
            isCurrent = caseHospital.isCurrent,
            registeredAt = caseHospital.registeredAt
        )
    }
}
