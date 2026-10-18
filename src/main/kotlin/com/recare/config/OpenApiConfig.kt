package com.recare.config

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Contact
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import io.swagger.v3.oas.models.servers.Server
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {

    @Bean
    fun openAPI(): OpenAPI = OpenAPI()
        .info(
            Info()
                .title("Recare API")
                .description(
                    """
                    산재근로자 지원 플랫폼 백엔드 API.

                    ### 인증
                    로그인(`POST /api/v1/auth/signin`) 응답의 `accessToken` 을
                    우측 상단 **Authorize** 버튼에 붙여넣으면 이후 요청에 자동으로 실립니다.
                    `Bearer ` 접두사는 붙이지 않습니다.

                    ### 회원가입 순서
                    1. `GET /auth/check-id` — 아이디 중복 확인
                    2. `POST /auth/verify/send` (purpose=SIGNUP) → `POST /auth/verify/check`
                    3. `POST /auth/signup`

                    휴대폰 인증번호는 실제 문자로 발송됩니다(서버에 문자 설정이 없으면 503).
                    이메일 인증은 아직 mock 이라 서버 로그에만 출력됩니다.

                    ### 필드 표기
                    - 스키마의 **required(빨간 \*)** = 응답에서는 항상 값이 있음, 요청에서는 반드시 보내야 함.
                      required 가 아닌 응답 필드는 `null` 일 수 있습니다
                    - 날짜 `yyyy-MM-dd`, 시각 `yyyy-MM-ddTHH:mm:ss(.SSSSSS)` — **한국 시간(KST), 오프셋 없음**
                    - 금액은 원 단위입니다. 휴업급여 금액은 하루 단위로 1원 미만을 버린 정수입니다

                    ### 에러 응답
                    모든 에러는 아래 형태로 통일돼 있습니다.
                    ```json
                    {
                      "status": 400, "error": "Bad Request",
                      "message": "입력값이 올바르지 않습니다.",
                      "path": "/api/v1/auth/signup",
                      "fieldErrors": [{"field": "phone", "message": "공백일 수 없습니다"}],
                      "timestamp": "2026-10-08T01:00:00"
                    }
                    ```
                    """.trimIndent()
                )
                .version("v1")
                .contact(Contact().name("HUL 2026 Capstone — Recare"))
        )
        .servers(
            listOf(
                Server().url("https://recare.hwangs.site").description("운영"),
                Server().url("http://localhost:8080").description("로컬")
            )
        )
        .components(
            Components().addSecuritySchemes(
                BEARER,
                SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
                    .description("로그인 응답의 accessToken 을 그대로 입력합니다.")
            )
        )
        // 기본적으로 인증을 요구하고, 공개 엔드포인트는 @SecurityRequirements 로 해제한다
        .addSecurityItem(SecurityRequirement().addList(BEARER))

    companion object {
        const val BEARER = "bearerAuth"
    }
}
