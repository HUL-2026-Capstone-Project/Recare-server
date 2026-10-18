package com.recare.accident.service

import com.recare.accident.domain.AccidentCase
import com.recare.accident.domain.CaseGroup
import com.recare.accident.domain.CaseSort
import com.recare.accident.domain.CaseStatus
import com.recare.accident.domain.CaseTimeline
import com.recare.accident.domain.CaseTodo
import com.recare.accident.dto.*
import com.recare.accident.repository.AccidentCaseRepository
import com.recare.accident.repository.CaseTimelineRepository
import com.recare.accident.repository.CaseTodoRepository
import com.recare.diagnosis.repository.DiagnosisSessionRepository
import com.recare.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
@Transactional(readOnly = true)
class CaseService(
    private val caseRepository: AccidentCaseRepository,
    private val timelineRepository: CaseTimelineRepository,
    private val todoRepository: CaseTodoRepository,
    private val userRepository: UserRepository,
    private val diagnosisSessionRepository: DiagnosisSessionRepository,
    private val caseAccess: CaseAccess
) {

    // ---------- 케이스 ----------

    @Transactional
    fun create(userId: Long, request: CreateCaseRequest): CaseResponse {
        val user = userRepository.findById(userId)
            .orElseThrow { NoSuchElementException("사용자를 찾을 수 없습니다.") }

        // 진단 세션에서 이어 만드는 경우, 본인 세션인지 확인한다
        val session = request.diagnosisSessionId?.let { sid ->
            diagnosisSessionRepository.findByIdAndUserId(sid, userId)
                ?: throw NoSuchElementException("진단 세션을 찾을 수 없습니다.")
        }

        val saved = caseRepository.save(
            AccidentCase(
                user = user,
                diagnosisSession = session,
                title = request.title,
                accidentType = request.accidentType,
                accidentDate = request.accidentDate,
                incidentPlace = request.incidentPlace,
                jobType = request.jobType,
                accidentDetail = request.accidentDetail,
                diagnosisName = request.diagnosisName,
                injuredBodyPart = request.injuredBodyPart,
                diagnosisDate = request.diagnosisDate,
                diagnosisHospitalName = request.diagnosisHospitalName,
                status = CaseStatus.DRAFT,
                treatmentStartDate = request.treatmentStartDate,
                treatmentEndDate = request.treatmentEndDate,
                hasWorkStop = request.hasWorkStop,
                description = request.description
            )
        )
        return CaseResponse.from(saved)
    }

    /**
     * 내 케이스 목록. 한 사람의 케이스는 많아야 몇 건이라 페이지네이션 없이 전부 준다.
     * status(여러 개 가능)와 group 을 함께 주면 둘 다 만족하는 것만 남는다.
     */
    fun findAll(userId: Long, statuses: List<CaseStatus>?, group: CaseGroup?, sort: CaseSort): List<CaseSummaryResponse> {
        val cases = caseRepository.findByUserId(userId)
            .filter { statuses.isNullOrEmpty() || it.status in statuses }
            .filter { group == null || it.status.group == group }
        val sorted = when (sort) {
            CaseSort.CREATED_AT -> cases.sortedByDescending { it.createdAt }
            CaseSort.UPDATED_AT -> cases.sortedByDescending { it.updatedAt }
            CaseSort.ACCIDENT_DATE -> cases.sortedWith(compareByDescending<AccidentCase> { it.accidentDate }.thenByDescending { it.createdAt })
        }
        return sorted.map(CaseSummaryResponse::from)
    }

    fun findOne(userId: Long, caseId: Long): CaseResponse =
        CaseResponse.from(ownedCase(userId, caseId))

    @Transactional
    fun update(userId: Long, caseId: Long, request: UpdateCaseRequest): CaseResponse {
        val case = ownedCase(userId, caseId)
        request.title?.let { case.title = it }
        request.accidentType?.let { case.accidentType = it }
        request.accidentDate?.let { case.accidentDate = it }
        request.incidentPlace?.let { case.incidentPlace = it }
        request.jobType?.let { case.jobType = it }
        request.accidentDetail?.let { case.accidentDetail = it }
        request.diagnosisName?.let { case.diagnosisName = it }
        request.injuredBodyPart?.let { case.injuredBodyPart = it }
        request.diagnosisDate?.let { case.diagnosisDate = it }
        request.diagnosisHospitalName?.let { case.diagnosisHospitalName = it }
        request.caseNumber?.let { case.caseNumber = it }
        request.treatmentStartDate?.let { case.treatmentStartDate = it }
        request.treatmentEndDate?.let { case.treatmentEndDate = it }
        request.hasWorkStop?.let { case.hasWorkStop = it }
        request.description?.let { case.description = it }
        case.updatedAt = LocalDateTime.now()
        return CaseResponse.from(case)
    }

    @Transactional
    fun changeStatus(userId: Long, caseId: Long, status: CaseStatus): CaseResponse {
        val case = ownedCase(userId, caseId)
        case.status = status
        case.updatedAt = LocalDateTime.now()
        return CaseResponse.from(case)
    }

    // ---------- 타임라인 ----------

    fun findTimelines(userId: Long, caseId: Long): List<TimelineResponse> {
        ownedCase(userId, caseId)
        return timelineRepository.findByAccidentCaseIdOrderBySortOrder(caseId).map(TimelineResponse::from)
    }

    @Transactional
    fun addTimeline(userId: Long, caseId: Long, request: CreateTimelineRequest): TimelineResponse {
        val case = ownedCase(userId, caseId)
        // sortOrder 를 생략하면 기존 항목 뒤에 붙인다
        val order = request.sortOrder
            ?: ((timelineRepository.findByAccidentCaseIdOrderBySortOrder(caseId).maxOfOrNull { it.sortOrder } ?: -1) + 1)

        val saved = timelineRepository.save(
            CaseTimeline(
                accidentCase = case,
                stepType = request.stepType,
                stepStatus = request.stepStatus,
                title = request.title,
                description = request.description,
                eventDate = request.eventDate,
                sortOrder = order
            )
        )
        return TimelineResponse.from(saved)
    }

    @Transactional
    fun updateTimeline(
        userId: Long,
        caseId: Long,
        timelineId: Long,
        request: UpdateTimelineRequest
    ): TimelineResponse {
        ownedCase(userId, caseId)
        val timeline = timelineRepository.findById(timelineId)
            .orElseThrow { NoSuchElementException("타임라인 항목을 찾을 수 없습니다.") }
        // 다른 케이스의 항목을 수정하지 못하게 한다
        require(timeline.accidentCase.id == caseId) { "이 케이스의 타임라인 항목이 아닙니다." }

        request.stepType?.let { timeline.stepType = it }
        request.stepStatus?.let { timeline.stepStatus = it }
        request.title?.let { timeline.title = it }
        request.description?.let { timeline.description = it }
        request.eventDate?.let { timeline.eventDate = it }
        request.sortOrder?.let { timeline.sortOrder = it }
        return TimelineResponse.from(timeline)
    }

    // ---------- 할 일 ----------

    fun findTodos(userId: Long, caseId: Long, status: com.recare.accident.domain.TodoStatus?): List<TodoResponse> {
        ownedCase(userId, caseId)
        val todos = if (status == null) {
            todoRepository.findByAccidentCaseId(caseId)
        } else {
            todoRepository.findByAccidentCaseIdAndStatus(caseId, status)
        }
        return todos.sortedWith(compareBy({ it.status }, { it.priority }, { it.dueDate })).map(TodoResponse::from)
    }

    @Transactional
    fun addTodo(userId: Long, caseId: Long, request: CreateTodoRequest): TodoResponse {
        val case = ownedCase(userId, caseId)
        val saved = todoRepository.save(
            CaseTodo(
                accidentCase = case,
                title = request.title,
                description = request.description,
                priority = request.priority,
                dueDate = request.dueDate
            )
        )
        return TodoResponse.from(saved)
    }

    @Transactional
    fun updateTodo(userId: Long, caseId: Long, todoId: Long, request: UpdateTodoRequest): TodoResponse {
        val todo = ownedTodo(userId, caseId, todoId)
        request.title?.let { todo.title = it }
        request.description?.let { todo.description = it }
        request.priority?.let { todo.priority = it }
        request.dueDate?.let { todo.dueDate = it }
        request.status?.let { todo.status = it }
        todo.updatedAt = LocalDateTime.now()
        return TodoResponse.from(todo)
    }

    @Transactional
    fun changeTodoStatus(
        userId: Long,
        caseId: Long,
        todoId: Long,
        status: com.recare.accident.domain.TodoStatus
    ): TodoResponse {
        val todo = ownedTodo(userId, caseId, todoId)
        todo.status = status
        todo.updatedAt = LocalDateTime.now()
        return TodoResponse.from(todo)
    }

    @Transactional
    fun deleteTodo(userId: Long, caseId: Long, todoId: Long) {
        todoRepository.delete(ownedTodo(userId, caseId, todoId))
    }

    // ---------- 내부 ----------

    private fun ownedCase(userId: Long, caseId: Long): AccidentCase = caseAccess.owned(userId, caseId)

    private fun ownedTodo(userId: Long, caseId: Long, todoId: Long): CaseTodo {
        ownedCase(userId, caseId)
        val todo = todoRepository.findById(todoId)
            .orElseThrow { NoSuchElementException("할 일을 찾을 수 없습니다.") }
        require(todo.accidentCase.id == caseId) { "이 케이스의 할 일이 아닙니다." }
        return todo
    }
}
