package com.recare.auth.sms

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * SOLAPI HMAC-SHA256 인증 헤더.
 * 서명 = hex(HMAC-SHA256(secret, date + salt)). 공식 SDK(solapi-kotlin Authenticator)와 같은 규격.
 */
object SolapiSignature {
    fun header(apiKey: String, apiSecret: String, date: String, salt: String): String =
        "HMAC-SHA256 Apikey=$apiKey, Date=$date, salt=$salt, signature=${sign(apiSecret, date, salt)}"

    fun sign(apiSecret: String, date: String, salt: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(apiSecret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal((date + salt).toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}
