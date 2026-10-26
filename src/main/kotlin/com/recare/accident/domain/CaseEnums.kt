package com.recare.accident.domain

/**
 * 케이스 관련 상태값. 엔티티에는 문자열로 저장된다(@Enumerated(STRING)).
 *
 * 값을 바꾸면 이미 저장된 데이터와 어긋나므로, 운영 데이터가 쌓인 뒤에는
 * 이름 변경 대신 새 값 추가로 간다.
 */

/** 재해 유형. 산재보험법상 구분을 따른다. */
enum class AccidentType(val label: String) {
    ACCIDENT("업무상 사고"),
    DISEASE("업무상 질병"),
    COMMUTE("출퇴근 재해")
}

/** 케이스 진행 상태. 산재 신청 절차 순서대로. */
enum class CaseStatus(
    /** 상태 칩에 쓰는 한글 라벨 */
    val label: String,
    /** 앱의 5단계 진행 표시(발생 → 접수 → 심사 → 승인 → 종결) 중 몇 번째인지 */
    val stage: Int
) {
    /** 작성 중 — 아직 신청 전 */
    DRAFT("작성 중", 1),
    /** 서류 준비 중 */
    PREPARING("서류 준비 중", 2),
    /** 근로복지공단에 접수됨 */
    SUBMITTED("접수 완료", 2),
    /** 심사 중 */
    UNDER_REVIEW("심사 중", 3),
    /** 승인 */
    APPROVED("승인", 4),
    /** 불승인 — 결정 단계에서 끝난 것이므로 4단계 자리에 표시한다 */
    REJECTED("불승인", 4),
    /** 승인 후 요양 중 */
    IN_TREATMENT("요양 중", 4),
    /** 종결 */
    CLOSED("종결", 5);

    val stageLabel: String get() = STAGE_LABELS[stage - 1]
    val group: CaseGroup get() = if (this == CLOSED) CaseGroup.CLOSED else CaseGroup.ACTIVE

    companion object {
        const val TOTAL_STAGES = 5
        val STAGE_LABELS = listOf("발생", "접수", "심사", "승인", "종결")
    }
}

/** 목록 필터용 묶음. 진행 중 = 종결이 아닌 전부 */
enum class CaseGroup { ACTIVE, CLOSED }

/** 목록 정렬 기준. 전부 최신(큰 값) 먼저 */
enum class CaseSort { CREATED_AT, UPDATED_AT, ACCIDENT_DATE }

/** 타임라인 단계 종류. */
enum class TimelineStepType {
    /** 자가진단 */
    DIAGNOSIS,
    /** 서류 준비 */
    DOCUMENT_PREP,
    /** 요양급여 신청 */
    APPLICATION,
    /** 공단 심사 */
    REVIEW,
    /** 승인·불승인 결정 */
    DECISION,
    /** 요양 */
    TREATMENT,
    /** 급여 청구 */
    BENEFIT,
    /** 종결 */
    CLOSED,
    /** 그 외 사용자가 직접 추가한 단계 */
    ETC
}

/** 타임라인 단계 진행 상태. */
enum class TimelineStepStatus {
    PENDING,
    IN_PROGRESS,
    DONE,
    SKIPPED
}

/** 할 일 우선순위. */
enum class TodoPriority {
    HIGH,
    MEDIUM,
    LOW
}

/** 할 일 상태. */
enum class TodoStatus {
    TODO,
    IN_PROGRESS,
    DONE
}
