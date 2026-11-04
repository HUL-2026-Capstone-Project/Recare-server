package com.recare.hospital.service

import com.recare.accident.service.CaseAccess
import com.recare.hospital.domain.CaseHospital
import com.recare.hospital.dto.CaseHospitalResponse
import com.recare.hospital.repository.CaseHospitalRepository
import com.recare.hospital.repository.HospitalRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class CaseHospitalService(
    private val caseAccess: CaseAccess,
    private val caseHospitalRepository: CaseHospitalRepository,
    private val hospitalRepository: HospitalRepository
) {

    fun list(userId: Long, caseId: Long): List<CaseHospitalResponse> {
        caseAccess.owned(userId, caseId)
        return caseHospitalRepository.findAllByAccidentCaseIdOrderByRegisteredAtAscIdAsc(caseId)
            .map(CaseHospitalResponse::from)
    }

    @Transactional
    fun connect(userId: Long, caseId: Long, hospitalId: Long): CaseHospitalResponse {
        val accidentCase = caseAccess.owned(userId, caseId)
        if (caseHospitalRepository.existsByAccidentCaseIdAndHospitalId(caseId, hospitalId)) {
            throw IllegalStateException("이미 케이스에 연결된 병원입니다.")
        }
        val hospital = hospitalRepository.findById(hospitalId)
            .orElseThrow { NoSuchElementException("병원을 찾을 수 없습니다. id=$hospitalId") }
        val isFirstCurrentHospital = caseHospitalRepository.findByAccidentCaseIdAndIsCurrentTrue(caseId) == null
        val saved = caseHospitalRepository.save(
            CaseHospital(
                accidentCase = accidentCase,
                hospital = hospital,
                isCurrent = isFirstCurrentHospital
            )
        )
        return CaseHospitalResponse.from(saved)
    }

    @Transactional
    fun changeCurrent(userId: Long, caseId: Long, hospitalId: Long): CaseHospitalResponse {
        caseAccess.owned(userId, caseId)
        val target = caseHospitalRepository.findByAccidentCaseIdAndHospitalId(caseId, hospitalId)
            ?: throw NoSuchElementException("케이스에 연결된 병원을 찾을 수 없습니다.")
        caseHospitalRepository.findByAccidentCaseId(caseId).forEach { it.isCurrent = it.id == target.id }
        return CaseHospitalResponse.from(target)
    }

    @Transactional
    fun disconnect(userId: Long, caseId: Long, hospitalId: Long) {
        caseAccess.owned(userId, caseId)
        val connection = caseHospitalRepository.findByAccidentCaseIdAndHospitalId(caseId, hospitalId)
            ?: throw NoSuchElementException("케이스에 연결된 병원을 찾을 수 없습니다.")
        caseHospitalRepository.delete(connection)
    }
}
