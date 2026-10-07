package com.recare.auth.jwt

import com.recare.auth.security.CustomUserDetailsService
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class JwtAuthenticationFilter(
    private val jwtTokenProvider: JwtTokenProvider,
    private val customUserDetailsService: CustomUserDetailsService
) : OncePerRequestFilter() {

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        val path = request.servletPath

        return path.startsWith("/api/v1/auth/verify/") ||
                path.startsWith("/api/v1/auth/email/verify/") ||
                path.startsWith("/api/v1/auth/find-id/") ||
                path.startsWith("/api/v1/auth/password/reset") ||
                path == "/api/v1/auth/signup" ||
                path == "/api/v1/auth/signin" ||
                path == "/api/v1/auth/check-id" ||
                path == "/api/v1/auth/token/refresh"
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val token = resolveToken(request)

        if (token != null && jwtTokenProvider.validateToken(token)) {
            // 토큰은 유효하지만 사용자가 삭제된 경우가 있다.
            // 여기서 예외가 새어나가면 500 이 되므로, 인증하지 않고 넘겨 401 로 처리되게 한다.
            runCatching { customUserDetailsService.loadUserByUsername(jwtTokenProvider.getUserId(token).toString()) }
                .onSuccess { userDetails ->
                    SecurityContextHolder.getContext().authentication =
                        UsernamePasswordAuthenticationToken(userDetails, null, userDetails.authorities)
                }
                .onFailure { logger.debug("토큰의 사용자를 찾을 수 없어 인증을 건너뜁니다.") }
        }

        filterChain.doFilter(request, response)
    }

    private fun resolveToken(request: HttpServletRequest): String? {
        val bearerToken = request.getHeader("Authorization")

        return if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            bearerToken.substring(7)
        } else {
            null
        }
    }
}