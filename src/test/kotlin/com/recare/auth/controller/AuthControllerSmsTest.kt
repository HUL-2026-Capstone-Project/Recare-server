package com.recare.auth.controller

import com.recare.auth.dto.VerifySendRequest
import com.recare.auth.service.AuthService
import com.recare.auth.sms.*
import com.recare.common.exception.GlobalExceptionHandler
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import org.springframework.test.web.servlet.setup.MockMvcBuilders

class AuthControllerSmsTest {
    private lateinit var service: AuthService
    private lateinit var mvc: MockMvc
    private val request = VerifySendRequest("01012345678")
    private val endpoint = "/api/v1/auth/verify/send"
    private val json = """{"phone":"01012345678"}"""

    @BeforeEach
    fun setup() {
        service = mock(AuthService::class.java)
        mvc = MockMvcBuilders.standaloneSetup(AuthController(service)).setControllerAdvice(GlobalExceptionHandler()).build()
    }

    @Test
    fun `accepted request preserves existing HTTP 200 contract without code`() {
        mvc.perform(post(endpoint).contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isOk).andExpect(content().string(""))
        verify(service).sendVerificationCode(request)
    }

    @Test
    fun `invalid phone returns 400 before service call`() {
        mvc.perform(post(endpoint).contentType(MediaType.APPLICATION_JSON).content("""{"phone":"123"}"""))
            .andExpect(status().isBadRequest)
        verifyNoInteractions(service)
    }

    @Test
    fun `cooldown returns 429 with Retry-After`() {
        doThrow(SmsRateLimitException(37)).`when`(service).sendVerificationCode(request)
        mvc.perform(post(endpoint).contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isTooManyRequests).andExpect(header().string("Retry-After", "37"))
            .andExpect(jsonPath("$.status").value(429))
    }

    @Test
    fun `disabled and failed SMS return consistent safe 503`() {
        for (reason in SmsFailureReason.entries) {
            doThrow(SmsDeliveryException(reason)).`when`(service).sendVerificationCode(request)
            mvc.perform(post(endpoint).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isServiceUnavailable)
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value("SMS 발송 요청을 처리할 수 없습니다. 잠시 후 다시 시도해주세요."))
        }
    }
}
