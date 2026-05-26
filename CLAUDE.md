# Recare Server

산재근로자 지원 플랫폼 백엔드 서버

## 기술 스택
- Kotlin + Spring Boot 4.0.6 / Java 17
- MariaDB / Spring Security + JWT (jjwt 0.11.5)
- JPA (Hibernate) / Spring Validation

## 패키지 구조
`com.recare.{도메인}.{controller|service|repository|domain|dto}`
- 도메인: `auth`, `user`, `config`
- 예: `com.recare.auth.service.AuthService`

## DB 설정
- MariaDB `recare` 데이터베이스 (localhost:3306)
- `ddl-auto: update` (로컬 개발)
- `application.yml` 커밋 O / secret 정보 주의

## 인증 설계
- **전화번호 기반** 회원가입 / 로그인 (phone이 unique key)
- JWT Stateless, AccessToken 유효기간 24시간
- JWT secretKey는 현재 인메모리 생성 (재시작 시 무효화됨 — 추후 설정값으로 분리 필요)
- 공개 엔드포인트: `POST /api/v1/auth/signup`, `POST /api/v1/auth/login`
- 나머지 전체 인증 필요

## API 규칙
- Base path: `/api/v1/`
- 인증이 필요한 API는 `Authorization: Bearer <token>` 헤더 사용
- `@AuthenticationPrincipal CustomUserDetails`로 현재 유저 접근

## User 엔티티 주요 필드
| 필드 | 설명 |
|------|------|
| `phone` | unique, 로그인 식별자 |
| `passwordHash` | BCrypt 암호화 |
| `jobType` | 직종 |
| `workerType` | 근로자 유형 |
| `isVerified` | 본인인증 여부 |
| `language` | 기본값 `KO` |

## 진행 현황
- [x] 프로젝트 세팅 (build.gradle.kts, application.yml)
- [x] User 엔티티 / UserRepository
- [x] JWT 인증 필터 (JwtAuthenticationFilter, JwtTokenProvider)
- [x] 회원가입 / 로그인 API (AuthController, AuthService)
- [x] 내 정보 조회 API (`GET /api/v1/users/me`)
- [ ] 이후 도메인 API 작성 예정
