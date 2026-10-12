package com.recare.auth.sms

import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object SensSignature {
    fun create(method: String, path: String, timestamp: String, accessKey: String, secretKey: String): String {
        val message = "$method $path\n$timestamp\n$accessKey"
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secretKey.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return Base64.getEncoder().encodeToString(mac.doFinal(message.toByteArray(Charsets.UTF_8)))
    }
}
