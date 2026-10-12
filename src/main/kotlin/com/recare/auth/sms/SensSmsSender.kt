package com.recare.auth.sms

import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import java.net.URI
import java.time.Clock

class SensSmsSender(
    private val client: RestClient,
    private val properties: SmsProperties.Sens,
    private val clock: Clock
) : SmsSender {
    init { properties.validate() }

    // URI 객체 그대로 전송해서 서명 경로와 실제 요청 경로의 인코딩 차이를 없앤다.
    private val uri = URI.create("https://sens.apigw.ntruss.com/sms/v2/services/${properties.serviceId}/messages")

    override fun send(phone: String, code: String): SmsAcceptance {
        require(phone.matches(Regex("01[0-9][0-9]{7,8}"))) { "휴대폰 번호 형식이 올바르지 않습니다." }
        require(code.matches(Regex("[0-9]{6}"))) { "인증번호 형식이 올바르지 않습니다." }
        val timestamp = clock.millis().toString()
        try {
            val response = client.post().uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .header("x-ncp-apigw-timestamp", timestamp)
                .header("x-ncp-iam-access-key", properties.accessKey)
                .header("x-ncp-apigw-signature-v2", SensSignature.create("POST", uri.rawPath, timestamp, properties.accessKey, properties.secretKey))
                .body(mapOf(
                    "type" to "SMS",
                    "contentType" to "COMM",
                    "countryCode" to "82",
                    "from" to properties.from,
                    "content" to "[Recare] 인증번호 [$code]를 입력해주세요. (5분 이내)",
                    "messages" to listOf(mapOf("to" to phone))
                ))
                .retrieve()
                .onStatus({ it != HttpStatus.ACCEPTED }) { _, response ->
                    val reason = if (response.statusCode.value() in listOf(401, 403)) {
                        SmsFailureReason.AUTHENTICATION
                    } else SmsFailureReason.PROVIDER
                    throw SmsDeliveryException(reason)
                }
                .body(SensResponse::class.java)
            val requestId = response?.requestId
            if (response == null || response.statusCode != "202" || response.statusName != "success" ||
                requestId.isNullOrBlank() || !requestId.matches(Regex("[A-Za-z0-9_-]{1,200}"))) {
                throw SmsDeliveryException(SmsFailureReason.INVALID_RESPONSE)
            }
            return SmsAcceptance(requestId)
        } catch (_: ResourceAccessException) {
            // 타임아웃은 접수 여부 불명. 자동 재시도로 중복 SMS를 만들지 않는다.
            throw SmsDeliveryException(SmsFailureReason.TRANSPORT)
        } catch (_: RestClientException) {
            throw SmsDeliveryException(SmsFailureReason.INVALID_RESPONSE)
        }
    }

    class SensResponse {
        var requestId: String? = null
        var statusCode: String? = null
        var statusName: String? = null
        var requestTime: String? = null
    }
}
