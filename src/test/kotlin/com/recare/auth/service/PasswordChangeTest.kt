package com.recare.auth.service

import com.recare.auth.dto.PasswordChangeRequest
import com.recare.auth.jwt.JwtTokenProvider
import com.recare.auth.repository.UserSessionRepository
import com.recare.auth.repository.VerificationCodeRepository
import com.recare.user.domain.User
import com.recare.user.repository.TermsAgreementRepository
import com.recare.user.repository.UserNotificationSettingsRepository
import com.recare.user.repository.UserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.Optional

class PasswordChangeTest {

    @Test
    fun `현재 비밀번호가 틀리면 401 이 아니라 400 으로 응답한다`() {
        val userRepository = mock(UserRepository::class.java)
        val encoder = mock(PasswordEncoder::class.java)
        `when`(userRepository.findById(1)).thenReturn(Optional.of(User(id = 1, passwordHash = "hash")))
        `when`(encoder.matches("wrong", "hash")).thenReturn(false)
        val service = AuthService(
            userRepository, mock(UserSessionRepository::class.java), encoder,
            mock(JwtTokenProvider::class.java), mock(VerificationCodeRepository::class.java),
            mock(SmsVerificationService::class.java), mock(TermsAgreementRepository::class.java),
            mock(UserNotificationSettingsRepository::class.java)
        )

        // GlobalExceptionHandler 가 IllegalArgumentException 을 400 으로 바꾼다
        val e = assertThrows<IllegalArgumentException> {
            service.changePassword(1, PasswordChangeRequest(currentPassword = "wrong", newPassword = "Newpass1!"))
        }
        assertEquals("현재 비밀번호가 일치하지 않습니다.", e.message)
    }
}
