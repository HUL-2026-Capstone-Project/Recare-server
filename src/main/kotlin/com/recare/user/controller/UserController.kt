package com.recare.user.controller

import com.recare.auth.security.CustomUserDetails
import com.recare.user.dto.FcmTokenRequest
import com.recare.user.dto.TermsAgreementRequest
import com.recare.user.dto.TermsAgreementResponse
import com.recare.user.dto.UserResponse
import com.recare.user.dto.UserUpdateRequest
import com.recare.user.service.UserService
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/users")
class UserController(
    private val userService: UserService
) {

    @GetMapping("/my")
    fun getMyProfile(
        @AuthenticationPrincipal userDetails: CustomUserDetails
    ): UserResponse {
        return userService.getMyProfile(userDetails.user.id)
    }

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

    @PatchMapping("/deleteuser")
    fun deleteUser(
        @AuthenticationPrincipal userDetails: CustomUserDetails
    ) {
        userService.deleteUser(userDetails.user.id)
    }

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

    @GetMapping("/termscheck")
    fun getTermsAgreements(
        @AuthenticationPrincipal userDetails: CustomUserDetails
    ): List<TermsAgreementResponse> {
        return userService.getTermsAgreements(userDetails.user.id)
    }
}