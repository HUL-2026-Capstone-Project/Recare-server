package com.recare.user.controller

import com.recare.auth.security.CustomUserDetails
import com.recare.user.dto.FcmTokenRequest
import com.recare.user.dto.NotificationSettingsRequest
import com.recare.user.dto.NotificationSettingsResponse
import com.recare.user.dto.TermsAgreementRequest
import com.recare.user.dto.TermsAgreementResponse
import com.recare.user.dto.MyStatsResponse
import com.recare.user.dto.UserResponse
import com.recare.user.dto.UserUpdateRequest
import com.recare.user.service.UserService
import com.recare.user.service.NotificationSettingsService
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.*

@Tag(name = "User", description = "내 정보 · 약관 동의 · FCM 토큰")
@RestController
@RequestMapping("/api/v1/users")
class UserController(
    private val userService: UserService,
    private val notificationSettingsService: NotificationSettingsService
) {

    @Operation(summary = "알림 설정 조회")
    @GetMapping("/notification-settings")
    fun getNotificationSettings(
        @AuthenticationPrincipal userDetails: CustomUserDetails
    ): NotificationSettingsResponse = notificationSettingsService.getSettings(userDetails.user.id)

    @Operation(summary = "알림 설정 변경", description = "요청에 포함한 항목만 변경합니다. 마케팅은 약관 동의 이력과 함께 처리합니다.")
    @PatchMapping("/notification-settings")
    fun updateNotificationSettings(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @RequestBody request: NotificationSettingsRequest
    ): NotificationSettingsResponse = notificationSettingsService.updateSettings(userDetails.user.id, request)

    @Operation(summary = "내 정보 조회")
    @GetMapping("/my")
    fun getMyProfile(
        @AuthenticationPrincipal userDetails: CustomUserDetails
    ): UserResponse {
        return userService.getMyProfile(userDetails.user.id)
    }

    @Operation(
        summary = "마이페이지 숫자 — 진행 케이스·제출 서류·읽지 않은 알림",
        description = "숫자는 없으면 null 이 아니라 0"
    )
    @GetMapping("/my/stats")
    fun getMyStats(
        @AuthenticationPrincipal userDetails: CustomUserDetails
    ): MyStatsResponse = userService.getMyStats(userDetails.user.id)

    @Operation(summary = "내 정보 수정")
    @PatchMapping("/infochange")
    fun updateProfile(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @Valid @RequestBody request: UserUpdateRequest
    ): UserResponse {
        return userService.updateProfile(
            userDetails.user.id,
            request
        )
    }

    @Operation(summary = "회원 탈퇴")
    @PatchMapping("/deleteuser")
    fun deleteUser(
        @AuthenticationPrincipal userDetails: CustomUserDetails
    ) {
        userService.deleteUser(userDetails.user.id)
    }

    @Operation(summary = "FCM 토큰 등록")
    @PostMapping("/fcm")
    fun registerFcmToken(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @Valid @RequestBody request: FcmTokenRequest
    ) {
        userService.registerFcmToken(
            userDetails.user.id,
            request
        )
    }

    @Operation(summary = "FCM 토큰 삭제")
    @DeleteMapping("/deletefcm")
    fun deleteFcmToken(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @Valid @RequestBody request: FcmTokenRequest
    ) {
        userService.deleteFcmToken(
            userDetails.user.id,
            request
        )
    }

    @Operation(summary = "약관 동의 저장")
    @PostMapping("/terms")
    fun saveTermsAgreement(
        @AuthenticationPrincipal userDetails: CustomUserDetails,
        @Valid @RequestBody request: TermsAgreementRequest
    ) {
        userService.saveTermsAgreement(
            userDetails.user.id,
            request
        )
    }

    @Operation(summary = "약관 동의 내역 조회")
    @GetMapping("/termscheck")
    fun getTermsAgreements(
        @AuthenticationPrincipal userDetails: CustomUserDetails
    ): List<TermsAgreementResponse> {
        return userService.getTermsAgreements(userDetails.user.id)
    }
}
