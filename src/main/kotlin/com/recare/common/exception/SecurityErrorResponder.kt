package com.recare.common.exception

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.access.AccessDeniedHandler
import org.springframework.stereotype.Component
import java.time.LocalDateTime

/**
 * 시큐리티 필터 단계에서 발생하는 인증/인가 실패는 @RestControllerAdvice 까지 도달하지 않는다.
 * 여기서 직접 JSON 본문을 내려 컨트롤러 예외와 같은 형태를 유지한다.
 */
private fun write(response: HttpServletResponse, request: HttpServletRequest, status: HttpStatus, message: String) {
    response.status = status.value()
    response.contentType = MediaType.APPLICATION_JSON_VALUE
    response.characterEncoding = "UTF-8"
    response.writer.write(
        """{"status":${status.value()},"error":"${status.reasonPhrase}","message":"$message",""" +
            """"path":"${request.requestURI}","fieldErrors":null,"timestamp":"${LocalDateTime.now()}"}"""
    )
}

/** 토큰이 없거나 유효하지 않은 경우 → 401 */
@Component
class JsonAuthenticationEntryPoint : AuthenticationEntryPoint {
    override fun commence(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authException: AuthenticationException
    ) = write(response, request, HttpStatus.UNAUTHORIZED, "인증이 필요합니다.")
}

/** 인증은 됐으나 권한이 없는 경우 → 403 */
@Component
class JsonAccessDeniedHandler : AccessDeniedHandler {
    override fun handle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        accessDeniedException: AccessDeniedException
    ) = write(response, request, HttpStatus.FORBIDDEN, "접근 권한이 없습니다.")
}
