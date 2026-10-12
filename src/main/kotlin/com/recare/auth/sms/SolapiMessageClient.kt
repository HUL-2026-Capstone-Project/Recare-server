package com.recare.auth.sms

/** SDK와 인증 흐름 사이의 경계. 테스트는 실제 SOLAPI 호출 없이 이 인터페이스를 대체한다. */
fun interface SolapiMessageClient {
    fun send(from: String, to: String, text: String): String?
}
