package com.recare.auth.sms

fun interface SmsSender {
    /** 접수 결과일 뿐, 단말의 실제 수신을 보장하지 않는다. */
    fun send(phone: String, code: String): SmsAcceptance
}

/** 공급자 접수 ID이며, 단말의 실제 수신을 의미하지 않는다. */
data class SmsAcceptance(val requestId: String)

enum class SmsFailureReason { DISABLED, AUTHENTICATION, PROVIDER, TRANSPORT, INVALID_RESPONSE, PERSISTENCE }

/** 공급자 응답/원인 예외에는 개인정보와 자격증명이 포함될 수 있으므로 전파하지 않는다. */
class SmsDeliveryException(val reason: SmsFailureReason) : RuntimeException("SMS 발송 요청에 실패했습니다.")

class SmsRateLimitException(val retryAfterSeconds: Long) : RuntimeException("SMS 재발송은 60초 후 가능합니다.")
