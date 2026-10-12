package com.recare.auth.sms

class DisabledSmsSender : SmsSender {
    override fun send(phone: String, code: String): SmsAcceptance =
        throw SmsDeliveryException(SmsFailureReason.DISABLED)
}
