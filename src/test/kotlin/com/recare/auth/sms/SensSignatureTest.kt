package com.recare.auth.sms

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class SensSignatureTest {
    @Test
    fun `matches independent Python HMAC SHA256 vector`() {
        assertEquals(SensSmsSenderTest.SIGNATURE, SensSignature.create("POST",
            "/sms/v2/services/ncp:sms:kr:123:test/messages", "1700000000000", "test-access", "test-secret"))
        assertEquals("RL7GCUeuT+Ah91xhWfdZMx3o8SMAi/D+rWHOvW42a8s=", SensSignature.create("GET",
            "/photos/puppy.jpg?query1=&query2", "1700000000000", "test-access", "test-secret"))
    }
}
