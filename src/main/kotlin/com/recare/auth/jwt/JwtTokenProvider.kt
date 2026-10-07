package com.recare.auth.jwt

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.SignatureAlgorithm
import io.jsonwebtoken.security.Keys
import org.springframework.stereotype.Component
import java.util.Date
import javax.crypto.SecretKey

/** 토큰 용도. 용도가 다른 토큰이 서로 통용되지 않도록 typ 클레임으로 구분한다. */
enum class TokenType { ACCESS, REFRESH, PASSWORD_RESET }

@Component
class JwtTokenProvider {

    private val secretKey: SecretKey = Keys.secretKeyFor(SignatureAlgorithm.HS256)

    private val accessTokenValidity: Long = 1000L * 60 * 60 * 24
    private val refreshTokenValidity: Long = 1000L * 60 * 60 * 24 * 14
    private val passwordResetTokenValidity: Long = 1000L * 60 * 10

    val passwordResetTokenValiditySeconds: Long get() = passwordResetTokenValidity / 1000

    private fun create(userId: Long, type: TokenType, validity: Long): String {
        val now = Date()
        return Jwts.builder()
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
