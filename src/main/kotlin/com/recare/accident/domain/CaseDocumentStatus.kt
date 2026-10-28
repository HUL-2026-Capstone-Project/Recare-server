package com.recare.accident.domain

/** 상태 변경은 업로드 처리와 내부 검토 흐름이 담당한다. */
enum class CaseDocumentStatus {
    UPLOADED,
    PROCESSING,
    REVIEW_REQUIRED,
    APPROVED,
    REJECTED
}
