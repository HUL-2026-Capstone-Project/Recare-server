package com.recare.auth.service

import com.recare.auth.domain.UserSession
import com.recare.auth.domain.VerificationCode
import com.recare.auth.domain.VerificationPurpose
import com.recare.auth.domain.VerificationType
import com.recare.auth.dto.*
import com.recare.auth.jwt.JwtTokenProvider
import com.recare.auth.jwt.TokenType
import com.recare.auth.repository.UserSessionRepository
import com.recare.auth.repository.VerificationCodeRepository
import com.recare.common.PhoneNumber
import com.recare.common.exception.UnauthorizedException
import com.recare.user.domain.TermsAgreement
import com.recare.user.domain.TermsType
import com.recare.user.domain.User
import com.recare.user.domain.UserNotificationSettings
import com.recare.user.repository.TermsAgreementRepository
import com.recare.user.repository.UserNotificationSettingsRepository
import com.recare.user.repository.UserRepository
import org.slf4j.LoggerFactory
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val userSessionRepository: UserSessionRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtTokenProvider: JwtTokenProvider,
    private val verificationCodeRepository: VerificationCodeRepository,
    private val smsVerificationService: SmsVerificationService,
    private val termsAgreementRepository: TermsAgreementRepository,
    private val userNotificationSettingsRepository: UserNotificationSettingsRepository
) {

    private val log = LoggerFactory.getLogger(javaClass)

    // ---------- 가입 / 로그인 ----------

    @Transactional(readOnly = true)
    fun checkLoginIdAvailability(loginId: String) = LoginIdAvailabilityResponse(
        loginId = loginId,
        available = !userRepository.existsByLoginId(loginId)
    )

    @Transactional
    fun signUp(request: SignUpRequest): AuthResponse {
        if (userRepository.existsByLoginId(request.loginId)) {
            throw IllegalArgumentException("이미 사용 중인 아이디입니다.")
        }

        val agreements = request.termsAgreements.associateBy { it.termsType }
        val missing = TermsType.REQUIRED.filter { it !in agreements }
        if (missing.isNotEmpty()) {
            throw IllegalArgumentException("필수 약관에 동의해주세요: ${missing.joinToString { it.title }}")
        }

        val phone = PhoneNumber.normalize(request.phone)
        requireVerified(phone, VerificationType.PHONE, VerificationPurpose.SIGNUP)

        val user = User(
            loginId = request.loginId,
            name = request.name,
            birthDate = parseBirthDate(request.residentFront, request.residentGenderDigit),
            gender = parseGender(request.residentGenderDigit),
            phone = phone,
            carrier = request.carrier,
            email = request.email,
            passwordHash = passwordEncoder.encode(request.password)!!,
            address = request.address,
            isVerified = true
        )

        val savedUser = userRepository.save(user)
        userNotificationSettingsRepository.save(UserNotificationSettings(user = savedUser))
        // 가입과 동의 저장을 한 트랜잭션으로 묶어, 동의 기록 없는 계정이 생기지 않게 한다
        termsAgreementRepository.saveAll(agreements.values.map {
            TermsAgreement(user = savedUser, termsType = it.termsType.name, termsVersion = it.termsVersion)
        })
        return issueTokens(savedUser.id)
    }

    @Transactional
    fun signIn(request: LoginRequest): AuthResponse {
        // 아이디 존재 여부가 드러나지 않도록 두 경우 모두 같은 메시지로 응답한다.
        val user = userRepository.findByLoginId(request.loginId)
            ?: throw UnauthorizedException("아이디 또는 비밀번호가 일치하지 않습니다.")

        if (!passwordEncoder.matches(request.password, user.passwordHash)) {
            throw UnauthorizedException("아이디 또는 비밀번호가 일치하지 않습니다.")
        }

        return issueTokens(user.id)
    }

    @Transactional
    fun logout(request: TokenRefreshRequest) {
        userSessionRepository.deleteByRefreshToken(request.refreshToken)
    }

    @Transactional
    fun refreshToken(request: TokenRefreshRequest): TokenRefreshResponse {
        val refreshToken = request.refreshToken

        val userId = jwtTokenProvider.parseUserId(refreshToken, TokenType.REFRESH)
            ?: throw UnauthorizedException("유효하지 않은 리프레시 토큰입니다.")

        val session = userSessionRepository.findByRefreshToken(refreshToken)
            ?: throw UnauthorizedException("저장된 세션이 없습니다.")

        if (session.expiresAt.isBefore(LocalDateTime.now())) {
            userSessionRepository.delete(session)
            throw UnauthorizedException("만료된 리프레시 토큰입니다.")
        }

        return TokenRefreshResponse(accessToken = jwtTokenProvider.createToken(userId))
    }

    @Transactional
    fun changePassword(userId: Long, request: PasswordChangeRequest) {
        val user = userRepository.findById(userId)
            .orElseThrow { NoSuchElementException("사용자를 찾을 수 없습니다.") }

        // 400 으로 응답한다. 401 이면 앱이 토큰 만료로 보고 재발급을 시도한다.
        require(passwordEncoder.matches(request.currentPassword, user.passwordHash)) {
            "현재 비밀번호가 일치하지 않습니다."
        }

        user.passwordHash = passwordEncoder.encode(request.newPassword)!!
        user.updatedAt = LocalDateTime.now()

        // 비밀번호 변경 후 기존 세션 전부 만료
        userSessionRepository.deleteAllByUserId(userId)
    }

    // ---------- 본인인증 ----------

    fun sendVerificationCode(request: VerifySendRequest) =
        smsVerificationService.send(request.phone, request.purpose)

    @Transactional
    fun checkVerificationCode(request: VerifyCheckRequest): VerifyCheckResponse {
        verifyCode(PhoneNumber.normalize(request.phone), VerificationType.PHONE, request.purpose, request.code)
        return VerifyCheckResponse(verified = true)
    }

    @Transactional
    fun sendEmailVerificationCode(request: EmailVerifySendRequest) =
        issueCode(request.email, VerificationType.EMAIL, request.purpose)

    @Transactional
    fun checkEmailVerificationCode(request: EmailVerifyCheckRequest): VerifyCheckResponse {
        verifyCode(request.email, VerificationType.EMAIL, request.purpose, request.code)
        return VerifyCheckResponse(verified = true)
    }

    // ---------- 아이디 찾기 ----------

    @Transactional
    fun findIdByPhone(request: FindIdByPhoneRequest): FindIdResponse {
        val phone = PhoneNumber.normalize(request.phone)
        verifyCode(phone, VerificationType.PHONE, VerificationPurpose.FIND_ID, request.code)
        return toFindIdResponse(
            userRepository.findAllByNameAndPhoneOrderByCreatedAtAsc(request.name, phone)
        )
    }

    @Transactional
    fun findIdByEmail(request: FindIdByEmailRequest): FindIdResponse {
        verifyCode(request.email, VerificationType.EMAIL, VerificationPurpose.FIND_ID, request.code)
        return toFindIdResponse(
            userRepository.findAllByNameAndEmailOrderByCreatedAtAsc(request.name, request.email)
        )
    }

    // ---------- 비밀번호 재설정 ----------

    @Transactional
    fun verifyPasswordResetByPhone(request: PasswordResetVerifyByPhoneRequest): PasswordResetTokenResponse {
        val phone = PhoneNumber.normalize(request.phone)
        verifyCode(phone, VerificationType.PHONE, VerificationPurpose.RESET_PASSWORD, request.code)
        val user = userRepository.findByLoginIdAndPhone(request.loginId, phone)
            ?: throw UnauthorizedException("입력하신 정보와 일치하는 계정이 없습니다.")
        return issueResetToken(user.id)
    }

    @Transactional
    fun verifyPasswordResetByEmail(request: PasswordResetVerifyByEmailRequest): PasswordResetTokenResponse {
        verifyCode(request.email, VerificationType.EMAIL, VerificationPurpose.RESET_PASSWORD, request.code)
        val user = userRepository.findByLoginIdAndEmail(request.loginId, request.email)
            ?: throw UnauthorizedException("입력하신 정보와 일치하는 계정이 없습니다.")
        return issueResetToken(user.id)
    }

    @Transactional
    fun resetPassword(request: PasswordResetRequest) {
        val userId = jwtTokenProvider.parseUserId(request.resetToken, TokenType.PASSWORD_RESET)
            ?: throw UnauthorizedException("재설정 요청이 만료되었습니다. 처음부터 다시 진행해주세요.")

        val user = userRepository.findById(userId)
            .orElseThrow { NoSuchElementException("사용자를 찾을 수 없습니다.") }

        user.passwordHash = passwordEncoder.encode(request.newPassword)!!
        user.updatedAt = LocalDateTime.now()

        // 재설정 후 기존 세션 전부 만료
        userSessionRepository.deleteAllByUserId(userId)
    }

    // ---------- 내부 ----------

    private fun issueTokens(userId: Long): AuthResponse {
        val accessToken = jwtTokenProvider.createToken(userId)
        val refreshToken = jwtTokenProvider.createRefreshToken(userId)
        userSessionRepository.save(
            UserSession(
                userId = userId,
                refreshToken = refreshToken,
                expiresAt = LocalDateTime.now().plusDays(14)
            )
        )
        return AuthResponse(accessToken = accessToken, refreshToken = refreshToken)
    }

    private fun issueResetToken(userId: Long) = PasswordResetTokenResponse(
        resetToken = jwtTokenProvider.createPasswordResetToken(userId),
        expiresInSeconds = jwtTokenProvider.passwordResetTokenValiditySeconds
    )

    private fun issueCode(target: String, type: VerificationType, purpose: VerificationPurpose) {
        val code = Random.nextInt(100000, 1000000).toString()

        verificationCodeRepository.save(
            VerificationCode(
                target = target,
                type = type,
                purpose = purpose,
                code = code,
                expiresAt = LocalDateTime.now().plusMinutes(5)
            )
        )

        // 이메일 MVP mock은 기존 동작 유지. SMS는 SmsVerificationService에서 처리한다.
        log.info("[인증번호] type={} purpose={} target={} code={}", type, purpose, target, code)
    }

    private fun verifyCode(
        target: String,
        type: VerificationType,
        purpose: VerificationPurpose,
        code: String
    ): VerificationCode {
        val found = verificationCodeRepository
            .findTopByTargetAndTypeAndPurposeOrderByCreatedAtDesc(target, type, purpose)
            ?: throw IllegalArgumentException("인증번호를 먼저 발송해주세요.")

        if (found.expiresAt.isBefore(LocalDateTime.now())) {
            throw IllegalArgumentException("인증번호가 만료되었습니다.")
        }
        if (found.code != code) {
            throw IllegalArgumentException("인증번호가 일치하지 않습니다.")
        }

        found.isVerified = true
        return found
    }

    /** 이미 인증을 마친 건이 있는지 확인한다 (가입 직전 검사). */
    private fun requireVerified(target: String, type: VerificationType, purpose: VerificationPurpose) {
        val found = verificationCodeRepository
            .findTopByTargetAndTypeAndPurposeOrderByCreatedAtDesc(target, type, purpose)
            ?: throw IllegalArgumentException("휴대폰 인증이 필요합니다.")

        if (!found.isVerified) {
            throw IllegalArgumentException("휴대폰 인증이 완료되지 않았습니다.")
        }
    }

    private fun toFindIdResponse(users: List<User>) = FindIdResponse(
        accounts = users.map {
            FindIdResponse.Account(
                maskedLoginId = maskLoginId(it.loginId),
                joinedAt = it.createdAt.toLocalDate()
            )
        }
    )

    /**
     * 아이디 일부를 가린다. 앞 4자와 끝 3자만 남기고 가운데를 * 로 바꾼다.
     * 짧은 아이디는 앞 1자만 남긴다.
     */
    private fun maskLoginId(loginId: String): String {
        if (loginId.length <= 4) return loginId.take(1) + "*".repeat(loginId.length - 1)
        val head = loginId.take(4)
        val tail = if (loginId.length >= 9) loginId.takeLast(3) else ""
        return head + "*".repeat(loginId.length - head.length - tail.length) + tail
    }

    /**
     * 주민등록번호 앞 6자리와 뒷자리 첫 자리로 생년월일을 만든다.
     * 뒷자리 첫 자리는 세기 판별에만 쓰고 저장하지 않는다.
     */
    private fun parseBirthDate(front: String, genderDigit: String): LocalDate {
        val century = when (genderDigit) {
            "1", "2", "5", "6" -> 1900
            "3", "4", "7", "8" -> 2000
            "9", "0" -> 1800
            else -> throw IllegalArgumentException("주민등록번호 뒷자리 첫 자리가 올바르지 않습니다.")
        }
        val yy = front.substring(0, 2).toInt()
        return runCatching {
            LocalDate.parse(
                "${century + yy}${front.substring(2)}",
                DateTimeFormatter.ofPattern("yyyyMMdd")
            )
        }.getOrElse { throw IllegalArgumentException("생년월일이 올바르지 않습니다.") }
    }

    /** 뒷자리 첫 자리가 홀수면 남성, 짝수면 여성. */
    private fun parseGender(genderDigit: String): String =
        if (genderDigit.toInt() % 2 == 1) "M" else "F"
}
