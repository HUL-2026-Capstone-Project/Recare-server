package com.recare.user.service

import com.recare.notification.domain.NotificationCategory
import com.recare.user.domain.TermsAgreement
import com.recare.user.domain.TermsType
import com.recare.user.domain.UserNotificationSettings
import com.recare.user.dto.NotificationSettingsRequest
import com.recare.user.dto.NotificationSettingsResponse
import com.recare.user.repository.TermsAgreementRepository
import com.recare.user.repository.UserNotificationSettingsRepository
import com.recare.user.repository.UserRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class NotificationSettingsService(
    private val userRepository: UserRepository,
    private val settingsRepository: UserNotificationSettingsRepository,
    private val termsAgreementRepository: TermsAgreementRepository,
    @Value("\${recare.terms.marketing-version:1.0}")
    private val marketingTermsVersion: String
) {

    @Transactional(readOnly = true)
    fun getSettings(userId: Long): NotificationSettingsResponse {
        requireUser(userId)
        val settings = settingsRepository.findByUserId(userId)
        return response(userId, settings)
    }

    @Transactional
    fun updateSettings(userId: Long, request: NotificationSettingsRequest): NotificationSettingsResponse {
        // 같은 계정의 마케팅 동의 변경을 직렬화해 재시도/동시 요청으로 이력이 중복되지 않게 한다.
        val user = userRepository.findByIdForUpdate(userId)
            ?: throw IllegalArgumentException("사용자를 찾을 수 없습니다.")
        val settings = settingsRepository.findByUserId(userId)
            ?: settingsRepository.save(UserNotificationSettings(user = user))

        request.pushEnabled?.let { settings.pushEnabled = it }
        request.case?.let { settings.caseEnabled = it }
        request.doc?.let { settings.docEnabled = it }
        request.pay?.let { settings.payEnabled = it }
        request.info?.let { settings.infoEnabled = it }

        request.marketing?.let { setMarketingConsent(userId, user, it) }
        settings.updatedAt = LocalDateTime.now()

        return response(userId, settings)
    }

    /** 푸시 발송기가 사용할 정책 판정. 알림함 저장 여부에는 사용하지 않는다. */
    @Transactional(readOnly = true)
    fun shouldSendPush(userId: Long, category: NotificationCategory): Boolean {
        val settings = settingsRepository.findByUserId(userId)
        if (settings?.pushEnabled == false) return false
        return when (category) {
            NotificationCategory.CASE -> settings?.caseEnabled ?: true
            NotificationCategory.DOC -> settings?.docEnabled ?: true
            NotificationCategory.PAY -> settings?.payEnabled ?: true
            NotificationCategory.INFO -> settings?.infoEnabled ?: true
        }
    }

    private fun setMarketingConsent(
        userId: Long,
        user: com.recare.user.domain.User,
        agreed: Boolean
    ) {
        val latest = latestMarketingAgreement(userId)
        val currentlyAgreed = latest?.isAgreed == true
        if (currentlyAgreed == agreed) return

        termsAgreementRepository.save(
            TermsAgreement(
                user = user,
                termsType = TermsType.MARKETING.name,
                termsVersion = marketingTermsVersion,
                isAgreed = agreed
            )
        )
    }

    private fun response(userId: Long, settings: UserNotificationSettings?): NotificationSettingsResponse {
        return NotificationSettingsResponse(
            pushEnabled = settings?.pushEnabled ?: true,
            case = settings?.caseEnabled ?: true,
            doc = settings?.docEnabled ?: true,
            pay = settings?.payEnabled ?: true,
            info = settings?.infoEnabled ?: true,
            marketing = latestMarketingAgreement(userId)?.isAgreed == true
        )
    }

    private fun latestMarketingAgreement(userId: Long): TermsAgreement? =
        termsAgreementRepository.findFirstByUserIdAndTermsTypeOrderByAgreedAtDescIdDesc(
            userId,
            TermsType.MARKETING.name
        )

    private fun requireUser(userId: Long) {
        if (!userRepository.existsById(userId)) {
            throw IllegalArgumentException("사용자를 찾을 수 없습니다.")
        }
    }
}
