package com.recare.auth.sms

import org.springframework.boot.context.properties.ConfigurationProperties

// 의도적으로 data class를 쓰지 않는다: 자격증명이 toString에 포함되지 않게 한다.
@ConfigurationProperties("recare.sms")
class SmsProperties(
    val enabled: Boolean = false,
    val apiKey: String = "",
    val apiSecret: String = "",
    val senderNumber: String = ""
) {
    fun validate() {
        require(apiKey.isNotBlank() && apiKey.none(Char::isWhitespace)) { "SOLAPI API key 설정이 필요합니다." }
        require(apiSecret.isNotBlank() && apiSecret.none(Char::isWhitespace)) { "SOLAPI API secret 설정이 필요합니다." }
        require(senderNumber.matches(Regex("[0-9]{8,11}"))) { "SOLAPI sender number는 등록된 발신번호(숫자)여야 합니다." }
    }
}
