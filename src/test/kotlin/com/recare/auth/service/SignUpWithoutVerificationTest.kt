package com.recare.auth.service

import com.recare.auth.dto.SignUpRequest
import com.recare.auth.jwt.JwtTokenProvider
import com.recare.auth.repository.UserSessionRepository
import com.recare.auth.repository.VerificationCodeRepository
import com.recare.user.domain.TermsType
import com.recare.user.domain.User
import com.recare.user.dto.TermsAgreementRequest
import com.recare.user.repository.TermsAgreementRepository
import com.recare.user.repository.UserNotificationSettingsRepository
import com.recare.user.repository.UserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.springframework.security.crypto.password.PasswordEncoder

class SignUpWithoutVerificationTest {

    @Test
    fun `휴대폰 인증 기록 없이 가입되고 미인증으로 저장된다`() {
        val userRepository = mock(UserRepository::class.java)
        val verificationCodeRepository = mock(VerificationCodeRepository::class.java)
        val encoder = mock(PasswordEncoder::class.java)
        val jwt = mock(JwtTokenProvider::class.java)
        `when`(encoder.encode("Password1!")).thenReturn("hash")
        `when`(userRepository.save(any(User::class.java))).thenAnswer { it.arguments[0] }
        `when`(jwt.createToken(0)).thenReturn("access")
        `when`(jwt.createRefreshToken(0)).thenReturn("refresh")
        val service = AuthService(
            userRepository, mock(UserSessionRepository::class.java), encoder, jwt,
            verificationCodeRepository, mock(SmsVerificationService::class.java),
            mock(TermsAgreementRepository::class.java), mock(UserNotificationSettingsRepository::class.java)
        )

        val response = service.signUp(
            SignUpRequest(
                name = "홍길동", loginId = "tester01", password = "Password1!",
                residentFront = "900101", residentGenderDigit = "1", carrier = "SKT",
                phone = "010-1234-5678", address = "서울",
                termsAgreements = listOf(
                    TermsAgreementRequest(termsType = TermsType.SERVICE, termsVersion = "1.0"),
                    TermsAgreementRequest(termsType = TermsType.PRIVACY, termsVersion = "1.0")
                )
            )
        )

        val saved = ArgumentCaptor.forClass(User::class.java)
        verify(userRepository).save(saved.capture())
        assertFalse(saved.value.isVerified)
        assertEquals("01012345678", saved.value.phone)
        assertEquals("access", response.accessToken)
        verifyNoInteractions(verificationCodeRepository)
    }
}
