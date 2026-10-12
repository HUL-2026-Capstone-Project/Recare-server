package com.recare.auth.jwt

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.io.Decoders
import io.jsonwebtoken.security.Keys
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.stereotype.Component
import java.util.Date
import java.util.UUID
import javax.crypto.SecretKey

/** 토큰 용도. 용도가 다른 토큰이 서로 통용되지 않도록 typ 클레임으로 구분한다. */
enum class TokenType { ACCESS, REFRESH, PASSWORD_RESET }

@Component
@EnableConfigurationProperties(JwtProperties::class)
class JwtTokenProvider(
    private val properties: JwtProperties
) {

    /**
     * 설정된 키로 서명한다. 값이 없거나 너무 짧으면 기동 단계에서 중단한다.
     * 예전에는 Keys.secretKeyFor 로 매번 새 키를 만들어, 재배포할 때마다 모든 토큰이 무효가 됐다.
     */
    private val secretKey: SecretKey = run {
        val raw = properties.secretKey
        require(raw.isNotBlank()) {
            "jwt.secret-key 가 설정되지 않았습니다. 운영에서는 JWT_SECRET_KEY 환경변수로 주입하세요. " +
                "키 생성: openssl rand -base64 48"
        }
        // Base64 로 먼저 읽고, 실패하면 평문 바이트로 쓴다
        val bytes = runCatching { Decoders.BASE64.decode(raw) }.getOrElse { raw.toByteArray(Charsets.UTF_8) }
        require(bytes.size >= 32) {
            "jwt.secret-key 가 너무 짧습니다(${bytes.size}바이트). HS256 은 32바이트 이상이 필요합니다. " +
                "키 생성: openssl rand -base64 48"
        }
        Keys.hmacShaKeyFor(bytes)
    }

    private val accessTokenValidity = properties.accessTokenValiditySeconds * 1000
    private val refreshTokenValidity = properties.refreshTokenValiditySeconds * 1000
    private val passwordResetTokenValidity = properties.passwordResetTokenValiditySeconds * 1000

    val passwordResetTokenValiditySeconds: Long get() = properties.passwordResetTokenValiditySeconds

    private fun create(userId: Long, type: TokenType, validity: Long): String {
        val now = Date()
        return Jwts.builder()
            // jti 가 없으면 같은 사용자·같은 초에 발급한 토큰이 글자 하나 다르지 않게 똑같아져
            // user_sessions 에 같은 refreshToken 이 두 줄 생기고 재발급이 실패한다
            .setId(UUID.randomUUID().toString())
            .setSubject(userId.toString())
            .claim(TYPE_CLAIM, type.name)
            .setIssuedAt(now)
            .setExpiration(Date(now.time + validity))
            .signWith(secretKey)
            .compact()
    }

    fun createToken(userId: Long): String = create(userId, TokenType.ACCESS, accessTokenValidity)

    fun createRefreshToken(userId: Long): String = create(userId, TokenType.REFRESH, refreshTokenValidity)

    fun createPasswordResetToken(userId: Long): String =
        create(userId, TokenType.PASSWORD_RESET, passwordResetTokenValidity)

    /** 서명·만료와 함께 용도까지 확인한다. 통과하면 userId 를 돌려준다. */
    fun parseUserId(token: String, expected: TokenType): Long? = runCatching {
        val claims = Jwts.parserBuilder().setSigningKey(secretKey).build()
            .parseClaimsJws(token).body
        if (claims[TYPE_CLAIM] != expected.name) return null
        claims.subject.toLong()
    }.getOrNull()

    fun getUserId(token: String): Long =
        Jwts.parserBuilder().setSigningKey(secretKey).build()
            .parseClaimsJws(token).body.subject.toLong()

    fun validateToken(token: String): Boolean = parseUserId(token, TokenType.ACCESS) != null

    fun validateRefreshToken(token: String): Boolean = parseUserId(token, TokenType.REFRESH) != null

    private companion object {
        const val TYPE_CLAIM = "typ"
    }
}
