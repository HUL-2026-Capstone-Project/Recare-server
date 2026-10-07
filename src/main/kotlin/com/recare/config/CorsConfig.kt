package com.recare.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

/** 허용할 웹 프론트 출처. 프로파일별 cors.allowed-origins 로 관리한다. */
@ConfigurationProperties(prefix = "cors")
data class CorsProperties(
    val allowedOrigins: List<String> = emptyList()
)

/**
 * SecurityConfig 의 .cors(withDefaults()) 는 이 bean 을 찾아 쓴다.
 * bean 이 없으면 사실상 CORS 가 꺼진 것과 같아 브라우저 요청이 전부 막힌다.
 *
 * 네이티브 앱(iOS/Android)은 CORS 대상이 아니므로 웹 프론트만 신경 쓰면 된다.
 */
@Configuration
@EnableConfigurationProperties(CorsProperties::class)
class CorsConfig(
    private val properties: CorsProperties
) {

    @Bean
    fun corsConfigurationSource(): CorsConfigurationSource {
        val source = UrlBasedCorsConfigurationSource()

        // 허용 출처가 비어 있으면 매핑 자체를 등록하지 않는다.
        // 빈 목록을 등록하면 Spring 이 "아무 출처도 허용하지 않음" 으로 해석해
        // Origin 헤더가 붙은 모든 요청을 403 "Invalid CORS request" 로 거부한다.
        // 같은 출처에서 열린 Swagger UI 까지 막히므로, 이 경우에는 CORS 검사를 아예 걸지 않는다.
        if (properties.allowedOrigins.isEmpty()) {
            log.warn("cors.allowed-origins 가 비어 있습니다. CORS 검사를 적용하지 않습니다.")
            return source
        }

        val config = CorsConfiguration().apply {
            // 와일드카드(*) 대신 패턴을 쓴다. allowCredentials 와 * 는 함께 쓸 수 없고,
            // Vercel 프리뷰처럼 주소가 바뀌는 환경을 받으려면 패턴이 필요하다.
            allowedOriginPatterns = properties.allowedOrigins
            allowedMethods = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
            allowedHeaders = listOf("*")
            // 토큰은 Authorization 헤더로 보내므로 쿠키가 필수는 아니지만,
            // 프론트가 withCredentials 를 켜도 동작하도록 허용해 둔다.
            allowCredentials = true
            exposedHeaders = listOf("Authorization")
            maxAge = 3600
        }

        source.registerCorsConfiguration("/api/**", config)
        return source
    }

    private companion object {
        private val log = org.slf4j.LoggerFactory.getLogger(CorsConfig::class.java)
    }
}
