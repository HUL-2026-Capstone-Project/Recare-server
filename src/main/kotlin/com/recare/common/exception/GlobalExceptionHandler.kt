package com.recare.common.exception

import jakarta.servlet.http.HttpServletRequest
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.validation.FieldError
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.servlet.resource.NoResourceFoundException

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(javaClass)

    private fun build(
        status: HttpStatus,
        message: String,
        request: HttpServletRequest,
        fieldErrors: List<ErrorResponse.FieldError>? = null
    ) = ResponseEntity.status(status).body(
        ErrorResponse(
            status = status.value(),
            error = status.reasonPhrase,
            message = message,
            path = request.requestURI,
            fieldErrors = fieldErrors
        )
    )

    /** @Valid 검증 실패 */
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(e: MethodArgumentNotValidException, request: HttpServletRequest) =
        build(
            HttpStatus.BAD_REQUEST,
            "입력값이 올바르지 않습니다.",
            request,
            e.bindingResult.allErrors.map {
                ErrorResponse.FieldError(
                    field = (it as? FieldError)?.field ?: it.objectName,
                    message = it.defaultMessage ?: "올바르지 않은 값입니다."
                )
            }
        )

    /** 인증 실패 */
    @ExceptionHandler(UnauthorizedException::class)
    fun handleUnauthorized(e: UnauthorizedException, request: HttpServletRequest) =
        build(HttpStatus.UNAUTHORIZED, e.message ?: "인증에 실패했습니다.", request)

    /** 리소스 없음 */
    @ExceptionHandler(NoSuchElementException::class)
    fun handleNotFound(e: NoSuchElementException, request: HttpServletRequest) =
        build(HttpStatus.NOT_FOUND, e.message ?: "대상을 찾을 수 없습니다.", request)

    /** 비즈니스 규칙 위반 */
    @ExceptionHandler(IllegalArgumentException::class)
    fun handleBadRequest(e: IllegalArgumentException, request: HttpServletRequest) =
        build(HttpStatus.BAD_REQUEST, e.message ?: "잘못된 요청입니다.", request)

    /** 상태 충돌 */
    @ExceptionHandler(IllegalStateException::class)
    fun handleConflict(e: IllegalStateException, request: HttpServletRequest) =
        build(HttpStatus.CONFLICT, e.message ?: "처리할 수 없는 상태입니다.", request)

    @ExceptionHandler(AuthenticationException::class)
    fun handleAuthentication(e: AuthenticationException, request: HttpServletRequest) =
        build(HttpStatus.UNAUTHORIZED, "인증이 필요합니다.", request)

    @ExceptionHandler(AccessDeniedException::class)
    fun handleAccessDenied(e: AccessDeniedException, request: HttpServletRequest) =
        build(HttpStatus.FORBIDDEN, "접근 권한이 없습니다.", request)

    /** 존재하지 않는 경로 */
    @ExceptionHandler(NoResourceFoundException::class)
    fun handleNoResource(e: NoResourceFoundException, request: HttpServletRequest) =
        build(HttpStatus.NOT_FOUND, "존재하지 않는 경로입니다.", request)

    /** 그 외 전부. 원인은 로그로 남기고 응답에는 내부 정보를 담지 않는다. */
    @ExceptionHandler(Exception::class)
    fun handleUnexpected(e: Exception, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        log.error("처리되지 않은 예외: {} {}", request.method, request.requestURI, e)
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다.", request)
    }
}
