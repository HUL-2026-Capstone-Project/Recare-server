package com.recare.accident.controller

import com.recare.accident.domain.CaseGroup
import com.recare.accident.domain.CaseSort
import com.recare.accident.domain.CaseStatus
import com.recare.accident.domain.TodoStatus
import com.recare.accident.dto.*
import com.recare.accident.service.CaseService
import com.recare.auth.security.CustomUserDetails
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@Tag(name = "Case", description = "산재 케이스 · 타임라인 · 할 일")
@RestController
@RequestMapping("/api/v1/cases")
class CaseController(
    private val caseService: CaseService
) {

    // ---------- 케이스 ----------

    @Operation(summary = "케이스 생성 — 진단 세션에서 이어 만들 수 있음")
    @PostMapping
    fun create(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @Valid @RequestBody request: CreateCaseRequest
    ): CaseResponse = caseService.create(userDetails.user.id, request)

    @Operation(
        summary = "내 케이스 목록 — 페이지네이션 없이 전부",
        description = "status 는 여러 번 줄 수 있다(?status=APPROVED&status=IN_TREATMENT). " +
            "group=ACTIVE 는 종결 외 전부, CLOSED 는 종결. sort 기본은 CREATED_AT, 전부 최신 먼저"
    )
    @GetMapping
    fun findAll(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @RequestParam(required = false) status: List<CaseStatus>?,
        @RequestParam(required = false) group: CaseGroup?,
        @RequestParam(required = false, defaultValue = "CREATED_AT") sort: CaseSort
    ): List<CaseSummaryResponse> = caseService.findAll(userDetails.user.id, status, group, sort)

    @Operation(summary = "케이스 상세")
    @GetMapping("/{id}")
    fun findOne(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long
    ): CaseResponse = caseService.findOne(userDetails.user.id, id)

    @Operation(summary = "케이스 수정 — 보낸 항목만 변경. 상태는 별도 API")
    @PatchMapping("/{id}")
    fun update(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateCaseRequest
    ): CaseResponse = caseService.update(userDetails.user.id, id, request)

    @Operation(summary = "케이스 상태 변경")
    @PatchMapping("/{id}/status")
    fun changeStatus(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @Valid @RequestBody request: ChangeCaseStatusRequest
    ): CaseResponse = caseService.changeStatus(userDetails.user.id, id, request.status)

    // ---------- 타임라인 ----------

    @Operation(summary = "타임라인 조회 — sortOrder 순")
    @GetMapping("/{id}/timeline")
    fun findTimelines(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long
    ): List<TimelineResponse> = caseService.findTimelines(userDetails.user.id, id)

    @Operation(summary = "타임라인 항목 추가 — sortOrder 생략 시 맨 뒤")
    @PostMapping("/{id}/timeline")
    fun addTimeline(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @Valid @RequestBody request: CreateTimelineRequest
    ): TimelineResponse = caseService.addTimeline(userDetails.user.id, id, request)

    @Operation(summary = "타임라인 항목 수정")
    @PatchMapping("/{id}/timeline/{timelineId}")
    fun updateTimeline(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @PathVariable timelineId: Long,
        @Valid @RequestBody request: UpdateTimelineRequest
    ): TimelineResponse = caseService.updateTimeline(userDetails.user.id, id, timelineId, request)

    // ---------- 할 일 ----------

    @Operation(summary = "할 일 목록 — status 로 필터, 상태·우선순위·마감일 순")
    @GetMapping("/{id}/todos")
    fun findTodos(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @RequestParam(required = false) status: TodoStatus?
    ): List<TodoResponse> = caseService.findTodos(userDetails.user.id, id, status)

    @Operation(summary = "할 일 생성")
    @PostMapping("/{id}/todos")
    fun addTodo(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @Valid @RequestBody request: CreateTodoRequest
    ): TodoResponse = caseService.addTodo(userDetails.user.id, id, request)

    @Operation(summary = "할 일 수정")
    @PatchMapping("/{id}/todos/{todoId}")
    fun updateTodo(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @PathVariable todoId: Long,
        @Valid @RequestBody request: UpdateTodoRequest
    ): TodoResponse = caseService.updateTodo(userDetails.user.id, id, todoId, request)

    @Operation(summary = "할 일 상태 변경")
    @PatchMapping("/{id}/todos/{todoId}/status")
    fun changeTodoStatus(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @PathVariable todoId: Long,
        @Valid @RequestBody request: ChangeTodoStatusRequest
    ): TodoResponse = caseService.changeTodoStatus(userDetails.user.id, id, todoId, request.status)

    @Operation(summary = "할 일 삭제")
    @DeleteMapping("/{id}/todos/{todoId}")
    fun deleteTodo(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @PathVariable id: Long,
        @PathVariable todoId: Long
    ) = caseService.deleteTodo(userDetails.user.id, id, todoId)
}
