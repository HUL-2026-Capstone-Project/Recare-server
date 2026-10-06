package com.recare.accident.repository

import com.recare.accident.domain.CaseTimeline
import org.springframework.data.jpa.repository.JpaRepository

interface CaseTimelineRepository : JpaRepository<CaseTimeline, Long> {
    fun findByAccidentCaseIdOrderBySortOrder(caseId: Long): List<CaseTimeline>
}
