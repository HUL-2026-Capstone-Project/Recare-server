package com.recare.user.domain

/**
 * 약관 종류. DB 에는 이름 문자열로 저장된다(`terms_agreements.terms_type`).
 * 값을 추가할 때는 앱의 약관 목록(`src/features/auth/constants/terms.ts`)과 함께 바꾼다.
 */
enum class TermsType(val title: String, val required: Boolean) {
    SERVICE("서비스 이용약관", true),
    PRIVACY("개인정보 수집 및 이용", true),
    /**
     * 민감정보(건강정보) 처리 동의. 개인정보보호법 제23조에 따라 일반 동의와 따로 받는다.
     * 앱이 가입 요청에 보내기 시작한 뒤 필수(true)로 바꾼다 — 먼저 바꾸면 기존 앱 가입이 막힌다.
     */
    SENSITIVE("민감정보(건강정보) 처리", false),
    MARKETING("마케팅 정보 수신", false);

    companion object {
        val REQUIRED = entries.filter { it.required }
    }
}
