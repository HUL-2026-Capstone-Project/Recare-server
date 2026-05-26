package com.recare.user.controller

import com.recare.auth.security.CustomUserDetails
import com.recare.user.dto.UserResponse
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/users")
class UserController {

    @GetMapping("/my")
    fun getMe(
        @AuthenticationPrincipal userDetails: CustomUserDetails
    ): UserResponse {
        return UserResponse.from(userDetails.user)
    }
}