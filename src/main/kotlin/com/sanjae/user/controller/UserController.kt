package com.sanjae.user.controller

import com.sanjae.auth.security.CustomUserDetails
import com.sanjae.user.dto.UserResponse
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/users")
class UserController {

    @GetMapping("/me")
    fun getMe(
        @AuthenticationPrincipal userDetails: CustomUserDetails
    ): UserResponse {
        return UserResponse.from(userDetails.user)
    }
}