package com.recare.user.service

import com.recare.accident.repository.AccidentCaseRepository
import com.recare.accident.repository.CaseDocumentRepository
import com.recare.notification.repository.NotificationRepository
import com.recare.user.domain.PushToken
import com.recare.user.domain.User
import com.recare.user.dto.FcmTokenRequest
import com.recare.user.repository.PushTokenRepository
import com.recare.user.repository.TermsAgreementRepository
import com.recare.user.repository.UserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.util.Optional

class FcmTokenOwnershipTest {

    private val userRepository = mock(UserRepository::class.java)
    private val pushTokenRepository = mock(PushTokenRepository::class.java)
    private val service = UserService(
        userRepository, pushTokenRepository, mock(TermsAgreementRepository::class.java),
        mock(UserWithdrawalService::class.java), mock(AccidentCaseRepository::class.java),
        mock(CaseDocumentRepository::class.java), mock(NotificationRepository::class.java)
    )

    @Test
    fun `같은 기기 토큰을 다른 계정이 등록하면 주인이 그 계정으로 바뀐다`() {
        val previous = User(id = 1, loginId = "before")
        val current = User(id = 2, loginId = "after")
        val token = PushToken(id = 10, user = previous, token = "device-token", isActive = false)
        `when`(userRepository.findById(2)).thenReturn(Optional.of(current))
        `when`(pushTokenRepository.findByToken("device-token")).thenReturn(token)

        service.registerFcmToken(2, FcmTokenRequest(token = "device-token", deviceType = "IOS"))

        assertEquals(2, token.user.id)
        assertTrue(token.isActive)
        assertEquals("IOS", token.deviceType)
    }
}
