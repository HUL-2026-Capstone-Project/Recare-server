package com.recare.accident.dto

import com.recare.accident.domain.CaseTimeline
import com.recare.accident.domain.TimelineStepStatus
import com.recare.accident.domain.TimelineStepType
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.LocalDate
import java.time.LocalDateTime

data class CreateTimelineRequest(
    @field:NotNull
    val stepType: TimelineStepType,

    @field:NotBlank
    @field:Size(max = 100)
    val title: String,

    val stepStatus: TimelineStepStatus = TimelineStepStatus.PENDING,

    @field:Size(max = 255)
    val description: String? = null,

    val eventDate: LocalDate? = null,

    /** 생략하면 기존 항목 뒤에 붙는다. */
    val sortOrder: Int? = null
)

/** 전부 선택값. 보낸 항목만 바뀐다. */
data class UpdateTimelineRequest(
    val stepType: TimelineStepType? = null,
    val stepStatus: TimelineStepStatus? = null,
    @field:Size(max = 100)
    val title: String? = null,
    @field:Size(max = 255)
    val description: String? = null,
    val eventDate: LocalDate? = null,
    val sortOrder: Int? = null
)

data class TimelineResponse(
    val id: Long,
    val stepType: TimelineStepType,
    val stepStatus: TimelineStepStatus,
    val title: String,
    val description: String?,
    val eventDate: LocalDate?,
    val sortOrder: Int,
    val createdAt: LocalDateTime
) {
    companion object {
        fun from(t: CaseTimeline) = TimelineResponse(
            id = t.id,
            stepType = t.stepType,
            stepStatus = t.stepStatus,
            title = t.title,
            description = t.description,
            eventDate = t.eventDate,
            sortOrder = t.sortOrder,
            createdAt = t.createdAt
        )
    }
}
