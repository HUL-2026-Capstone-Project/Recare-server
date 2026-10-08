package com.recare.accident.domain

/**
 * 케이스 관련 상태값. 엔티티에는 문자열로 저장된다(@Enumerated(STRING)).
 *
 * 값을 바꾸면 이미 저장된 데이터와 어긋나므로, 운영 데이터가 쌓인 뒤에는
 * 이름 변경 대신 새 값 추가로 간다.
 */

/** 재해 유형. 산재보험법상 구분을 따른다. */
enum class AccidentType {
    /** 업무상 사고 */
    ACCIDENT,
    /** 업무상 질병 */
    DISEASE,
    /** 출퇴근 재해 */
    COMMUTE
}

/** 케이스 진행 상태. 산재 신청 절차 순서대로. */
enum class CaseStatus {
    /** 작성 중 — 아직 신청 전 */
    DRAFT,
    /** 서류 준비 중 */
    PREPARING,
    /** 근로복지공단에 접수됨 */
    SUBMITTED,
    /** 심사 중 */
    UNDER_REVIEW,
    /** 승인 */
    APPROVED,
    /** 불승인 */
    REJECTED,
    /** 요양 중 */
    IN_TREATMENT,
    /** 종결 */
    CLOSED
}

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
