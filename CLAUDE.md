# Recare Server

산재근로자 지원 플랫폼 백엔드 서버

## 기술 스택
- Kotlin 2.1.21 + Spring Boot 4.0.6 / Java 17
- MySQL (Aiven) / Spring Security + JWT (jjwt 0.11.5)
- MySQL Connector/J / JPA (Hibernate) / Spring Validation

## 패키지 구조
`com.recare.{도메인}.{controller|service|repository|domain|dto}`
- 도메인: `auth`, `user`, `hospital`, `accident`, `diagnosis`, `config`
- 예: `com.recare.hospital.service.HospitalService`

## DB 설정
- **Aiven MySQL 8.4.8** (`recare-recare.h.aivencloud.com:24138`, DB: `defaultdb`)
- SSL 필수 (`sslMode=REQUIRED`)
- `ddl-auto: update`
- `application.yml` 커밋 O / 비밀번호 포함되어 있으니 secret 관리 주의

## 인증 설계
- **전화번호 기반** 회원가입 / 로그인 (phone이 unique key)
- JWT Stateless, AccessToken 유효기간 24시간
- JWT secretKey는 현재 인메모리 생성 (재시작 시 무효화됨 — 추후 설정값으로 분리 필요)
- 공개 엔드포인트: `POST /api/v1/auth/signup`, `POST /api/v1/auth/login`, `GET /api/v1/hospitals/**`
- 나머지 전체 인증 필요

## API 규칙
- Base path: `/api/v1/`
- 인증이 필요한 API는 `Authorization: Bearer <token>` 헤더 사용
- `@AuthenticationPrincipal CustomUserDetails`로 현재 유저 접근

## 구현된 API
| 메서드 | 경로 | 설명 | 인증 |
|--------|------|------|------|
| POST | `/api/v1/auth/signup` | 회원가입 | 불필요 |
| POST | `/api/v1/auth/login` | 로그인 | 불필요 |
| GET | `/api/v1/users/me` | 내 정보 조회 | 필요 |
| GET | `/api/v1/hospitals` | 병원 목록 (검색/필터) | 불필요 |
| GET | `/api/v1/hospitals/{id}` | 병원 상세 | 불필요 |

### GET /api/v1/hospitals 파라미터
| 파라미터 | 설명 | 기본값 |
|----------|------|--------|
| `keyword` | 병원명/주소 검색 | — |
| `isDesignated` | 산재 지정 여부 | — |
| `specialty` | 진료과목 | — |
| `lat`, `lng` | 현재 위치 (있으면 거리순 정렬) | — |
| `radiusKm` | 검색 반경 (km) | 5.0 |
| `page`, `size` | 페이지네이션 | 0, 20 |

## 병원 데이터
- 출처: 근로복지공단 산재보험 지정의료기관 현황 (2024.12.31 기준)
- **6,342건** Aiven DB에 적재 완료
- `src/main/resources/data/hospitals.csv` 원본 보관
- `latitude`, `longitude`는 현재 null — 지오코딩 후 채울 것 (Kakao Local API 예정)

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
- [x] Aiven MySQL 연결 (SSL)
- [x] User 엔티티 / UserRepository
- [x] JWT 인증 필터 (JwtAuthenticationFilter, JwtTokenProvider)
- [x] 회원가입 / 로그인 API
- [x] 내 정보 조회 API
- [x] Hospital / AccidentCase / Diagnosis / Document / Benefit 엔티티 + Repository
- [x] 병원 데이터 적재 (6,342건)
- [x] 병원 검색/상세 API
- [ ] 병원 좌표 지오코딩 (Kakao API)
- [ ] 케이스(사고) 관련 API
- [ ] 나머지 도메인 API
