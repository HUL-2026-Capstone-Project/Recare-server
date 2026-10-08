package com.recare.accident.repository

import com.recare.accident.domain.CaseTodo
import com.recare.accident.domain.TodoStatus
import org.springframework.data.jpa.repository.JpaRepository

interface CaseTodoRepository : JpaRepository<CaseTodo, Long> {
    fun findByAccidentCaseId(caseId: Long): List<CaseTodo>
    fun findByAccidentCaseIdAndStatus(caseId: Long, status: TodoStatus): List<CaseTodo>
}
