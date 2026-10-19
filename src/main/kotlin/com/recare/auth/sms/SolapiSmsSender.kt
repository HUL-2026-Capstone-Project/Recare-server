package com.recare.auth.sms

import org.slf4j.LoggerFactory
import org.springframework.http.MediaType
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import java.net.URI
import java.time.Clock
import java.util.UUID

/**
 * SOLAPI 문자 발송. 요청·응답 형식은 공식 SDK(solapi-kotlin)의 send-many/fast 와 같다.
 * SENS 와 같은 원칙: 접수 성공만 확인하고, 실패 원인·번호·인증번호는 로그나 예외에 싣지 않는다.
 */
class SolapiSmsSender(
    private val client: RestClient,
    private val properties: SmsProperties.Solapi,
    private val clock: Clock,
    private val salt: () -> String = { UUID.randomUUID().toString().replace("-", "") }
) : SmsSender {
    init { properties.validate() }

    private val uri = URI.create("https://api.solapi.com/messages/v4/send-many/fast")
    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(phone: String, code: String): SmsAcceptance {
        require(phone.matches(Regex("01[0-9][0-9]{7,8}"))) { "휴대폰 번호 형식이 올바르지 않습니다." }
        require(code.matches(Regex("[0-9]{6}"))) { "인증번호 형식이 올바르지 않습니다." }
        val date = clock.instant().toString()
        try {
            val response = client.post().uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", SolapiSignature.header(properties.apiKey, properties.apiSecret, date, salt()))
                .body(mapOf("messages" to listOf(mapOf(
                    "to" to phone,
                    "from" to properties.from,
                    "text" to "[Recare] 인증번호 [$code]를 입력해주세요. (5분 이내)",
                    "type" to "SMS"
                ))))
                .retrieve()
                .onStatus({ !it.is2xxSuccessful }) { _, response ->
                    // 상태 코드만 남긴다. 응답 본문에는 번호가 들어 있을 수 있어 기록하지 않는다
                    log.warn("SOLAPI 발송 거절: HTTP {}", response.statusCode.value())
                    val reason = if (response.statusCode.value() in listOf(401, 403)) {
                        SmsFailureReason.AUTHENTICATION
                    } else SmsFailureReason.PROVIDER
                    throw SmsDeliveryException(reason)
                }
                .body(SolapiResponse::class.java)
            // 한 건만 보내므로 실패 목록에 하나라도 있으면 접수 실패다 (발신번호 미등록 등)
            if (response == null || !response.failedMessageList.isNullOrEmpty()) {
                // SOLAPI 상태 코드와 사유만 남긴다 (예: 1062 발신번호 미등록). 수신번호는 남기지 않는다
                val failed = response?.failedMessageList?.firstOrNull()
                log.warn("SOLAPI 발송 실패: statusCode={}, statusMessage={}", failed?.get("statusCode"), failed?.get("statusMessage"))
                throw SmsDeliveryException(SmsFailureReason.PROVIDER)
            }
            val groupId = response.groupInfo?.groupId
            if (groupId.isNullOrBlank() || !groupId.matches(Regex("[A-Za-z0-9_-]{1,200}"))) {
                throw SmsDeliveryException(SmsFailureReason.INVALID_RESPONSE)
            }
            return SmsAcceptance(groupId)
        } catch (e: SmsDeliveryException) {
            throw e
        } catch (_: ResourceAccessException) {
            // 타임아웃은 접수 여부 불명. 자동 재시도로 중복 문자를 만들지 않는다.
            throw SmsDeliveryException(SmsFailureReason.TRANSPORT)
        } catch (_: RestClientException) {
            throw SmsDeliveryException(SmsFailureReason.INVALID_RESPONSE)
        }
    }

    class SolapiResponse {
        var groupInfo: GroupInfo? = null
        var failedMessageList: List<Map<String, Any?>>? = null
    }

    class GroupInfo {
        var groupId: String? = null
    }
}
