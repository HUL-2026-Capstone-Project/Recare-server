package com.recare.auth.sms

class SolapiSmsSender(
    private val client: SolapiMessageClient,
    private val senderNumber: String
) : SmsSender {
    override fun send(phone: String, code: String): SmsAcceptance {
        require(phone.matches(Regex("01[0-9][0-9]{7,8}"))) { "휴대폰 번호 형식이 올바르지 않습니다." }
        require(code.matches(Regex("[0-9]{6}"))) { "인증번호 형식이 올바르지 않습니다." }

        val requestId = try {
            client.send(senderNumber, phone, "[Recare] 인증번호 [$code]를 입력해주세요. (5분 이내)")
        } catch (_: Exception) {
            // 공급자 예외에는 자격증명·수신번호·요청 내용이 들어갈 수 있어 전달하지 않는다.
            throw SmsDeliveryException(SmsFailureReason.PROVIDER)
        }

        if (requestId.isNullOrBlank()) {
            throw SmsDeliveryException(SmsFailureReason.INVALID_RESPONSE)
        }
        return SmsAcceptance(requestId)
    }
}
