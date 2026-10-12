package com.recare.auth.sms

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

// 의도적으로 data class를 쓰지 않는다: toString에 자격증명을 포함하지 않는다.
@ConfigurationProperties("recare.sms")
class SmsProperties(
    val enabled: Boolean = false,
    val sens: Sens = Sens()
) {
    class Sens(
        val serviceId: String = "",
        val accessKey: String = "",
        val secretKey: String = "",
        val from: String = "",
        val connectTimeout: Duration = Duration.ofSeconds(3),
        val readTimeout: Duration = Duration.ofSeconds(5)
    ) {
        fun validate() {
            // 값 자체를 예외 메시지에 삽입하지 않는다.
            require(serviceId.matches(Regex("[A-Za-z0-9:_-]+"))) { "SENS service-id 설정이 필요합니다." }
            require(accessKey.isNotBlank() && accessKey.none(Char::isWhitespace)) { "NCP access-key 설정이 필요합니다." }
            require(secretKey.isNotBlank()) { "NCP secret-key 설정이 필요합니다." }
            require(from.matches(Regex("[0-9]{8,11}"))) { "SENS from 설정은 등록된 발신번호(숫자)여야 합니다." }
            require(!connectTimeout.isZero && !connectTimeout.isNegative) { "SENS connect-timeout은 양수여야 합니다." }
            require(!readTimeout.isZero && !readTimeout.isNegative) { "SENS read-timeout은 양수여야 합니다." }
        }
    }
}
