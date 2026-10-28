package com.recare.common.exception

import com.recare.auth.sms.SmsDeliveryException
import com.recare.auth.sms.SmsRateLimitException
import jakarta.servlet.http.HttpServletRequest
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.validation.FieldError
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.multipart.MaxUploadSizeExceededException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.resource.NoResourceFoundException
import tools.jackson.databind.DatabindException

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(SmsDeliveryException::class)
    fun handleSmsDelivery(e: SmsDeliveryException, request: HttpServletRequest) =
        build(HttpStatus.SERVICE_UNAVAILABLE, "SMS 발송 요청을 처리할 수 없습니다. 잠시 후 다시 시도해주세요.", request)

    @ExceptionHandler(SmsRateLimitException::class)
    fun handleSmsRateLimit(e: SmsRateLimitException, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        val response = build(HttpStatus.TOO_MANY_REQUESTS, "SMS 재발송은 60초 후 가능합니다.", request)
        return ResponseEntity.status(response.statusCode)
            .header("Retry-After", e.retryAfterSeconds.toString())
            .body(response.body)
    }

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

    /**
     * 본문을 객체로 못 바꾼 경우 — JSON 문법 오류, 필수값 누락, enum·날짜 형식 오류.
     * 처리하지 않으면 500 으로 떨어지므로 400 으로 돌리고, 알 수 있으면 필드명을 알려준다.
     */
    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleNotReadable(e: HttpMessageNotReadableException, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        val field = (e.cause as? DatabindException)?.path
            ?.mapNotNull { it.propertyName ?: it.index.takeIf { i -> i >= 0 }?.let { i -> "[$i]" } }
            ?.joinToString(".")
            ?.replace(".[", "[")
            ?.takeIf { it.isNotBlank() }
        return if (field == null) {
            build(HttpStatus.BAD_REQUEST, "요청 본문을 읽을 수 없습니다. JSON 형식을 확인해주세요.", request)
        } else {
            build(
                HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다.", request,
                listOf(ErrorResponse.FieldError(field, "값이 없거나 형식이 올바르지 않습니다."))
            )
        }
    }

    /** 경로·쿼리 파라미터 타입 불일치 (예: /cases/abc, ?status=NOPE) */
    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleTypeMismatch(e: MethodArgumentTypeMismatchException, request: HttpServletRequest) =
        build(
            HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다.", request,
            listOf(ErrorResponse.FieldError(e.name, "형식이 올바르지 않습니다."))
        )

    /** 필수 쿼리 파라미터 누락 */
    @ExceptionHandler(MissingServletRequestParameterException::class)
    fun handleMissingParam(e: MissingServletRequestParameterException, request: HttpServletRequest) =
        build(
            HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다.", request,
            listOf(ErrorResponse.FieldError(e.parameterName, "필수 값입니다."))
        )

    /** multipart 전체 요청 크기 제한 초과 */
    @ExceptionHandler(MaxUploadSizeExceededException::class)
    fun handleMaxUploadSize(e: MaxUploadSizeExceededException, request: HttpServletRequest) =
        build(HttpStatus.PAYLOAD_TOO_LARGE, "파일은 최대 20MB까지 첨부할 수 있습니다.", request)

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
