package com.recare.auth.jwt

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * JWT 서명 키와 토큰 유효기간.
 *
 * 키를 코드에서 생성하면 프로세스마다 달라져 재시작할 때마다 발급된 토큰이 전부 무효가 된다.
 * 인스턴스를 여러 개 띄우면 서로 발급한 토큰을 인정하지 못한다. 그래서 설정값으로 둔다.
 */
@ConfigurationProperties(prefix = "jwt")
data class JwtProperties(
    /** HS256 서명 키. Base64 또는 평문. 디코딩 결과가 32바이트 이상이어야 한다. */
    val secretKey: String = "",

    val accessTokenValiditySeconds: Long = 60L * 60 * 24,
    val refreshTokenValiditySeconds: Long = 60L * 60 * 24 * 14,
    val passwordResetTokenValiditySeconds: Long = 60L * 10
)
