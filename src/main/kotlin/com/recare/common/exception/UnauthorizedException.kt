package com.recare.common.exception

/** 인증 실패(로그인 정보 불일치, 토큰 무효 등). HTTP 401 로 매핑된다. */
class UnauthorizedException(message: String) : RuntimeException(message)
