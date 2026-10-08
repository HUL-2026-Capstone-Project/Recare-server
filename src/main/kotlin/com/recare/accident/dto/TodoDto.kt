package com.recare.accident.dto

import com.recare.accident.domain.CaseTodo
import com.recare.accident.domain.TodoPriority
import com.recare.accident.domain.TodoStatus
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.LocalDate
import java.time.LocalDateTime

data class CreateTodoRequest(
    @field:NotBlank
    @field:Size(max = 150)
    val title: String,

    @field:Size(max = 255)
    val description: String? = null,

    val priority: TodoPriority = TodoPriority.MEDIUM,
    val dueDate: LocalDate? = null
)

/** 전부 선택값. 보낸 항목만 바뀐다. 상태는 별도 API 로도 바꿀 수 있다. */
data class UpdateTodoRequest(
    @field:Size(max = 150)
    val title: String? = null,
    @field:Size(max = 255)
    val description: String? = null,
    val priority: TodoPriority? = null,
    val dueDate: LocalDate? = null,
    val status: TodoStatus? = null
)

data class ChangeTodoStatusRequest(
    @field:NotNull
    val status: TodoStatus
)

data class TodoResponse(
    val id: Long,
    val title: String,
    val description: String?,
    val priority: TodoPriority,
    val dueDate: LocalDate?,
    val status: TodoStatus,
    val linkedDocumentId: Long?,
    val linkedTimelineId: Long?,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
) {
    companion object {
        fun from(t: CaseTodo) = TodoResponse(
            id = t.id,
            title = t.title,
            description = t.description,
            priority = t.priority,
            dueDate = t.dueDate,
            status = t.status,
            linkedDocumentId = t.linkedDocument?.id,
            linkedTimelineId = t.linkedTimeline?.id,
            createdAt = t.createdAt,
            updatedAt = t.updatedAt
        )
    }
}
