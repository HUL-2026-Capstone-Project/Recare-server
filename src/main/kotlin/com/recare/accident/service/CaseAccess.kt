package com.recare.accident.service

import com.recare.accident.domain.AccidentCase
import com.recare.accident.repository.AccidentCaseRepository
import org.springframework.stereotype.Component

/**
 * 케이스 소유권 확인. 케이스 하위 자원을 다루는 모든 서비스가 이것을 거친다.
 *
 * 남의 케이스 id 를 넣어도 403 이 아니라 404 "찾을 수 없음" 으로 응답한다.
 * 403 이면 "존재하지만 권한 없음" 이 드러나 id 를 훑어 남의 케이스 존재를 알아낼 수 있다.
 */
@Component
class CaseAccess(
    private val caseRepository: AccidentCaseRepository
) {
    fun owned(userId: Long, caseId: Long): AccidentCase {
        val case = caseRepository.findById(caseId).orElse(null)
        if (case == null || case.user.id != userId) {
            throw NoSuchElementException("케이스를 찾을 수 없습니다. id=$caseId")
        }
        return case
    }
}
