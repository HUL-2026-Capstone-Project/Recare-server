# Recare Server

산재근로자 지원 플랫폼 백엔드 서버

## 기술 스택
- Kotlin 2.1.21 + Spring Boot 4.0.6 / Java 17
- MySQL 8.4 / Spring Security + JWT (jjwt 0.11.5)
- MySQL Connector/J / JPA (Hibernate) / Spring Validation
- springdoc-openapi 3.0.0 (Swagger UI)

## 브랜치 전략 (git flow)
- `main` — 배포용. develop에서만 머지
- `develop` — 통합 브랜치. 기능 브랜치는 여기로 PR
- `feature/*` — 기능 개발

## 패키지 구조
`com.recare.{도메인}.{controller|service|repository|domain|dto}`
- 도메인: `auth`, `user`, `hospital`, `accident`, `diagnosis`, `config`
- 예: `com.recare.hospital.service.HospitalService`

## 로컬 실행
```
docker compose up -d     # MySQL 8.4 (호스트 포트 3307)
./gradlew bootRun        # 기본 프로파일 local
```

## 설정 (프로파일 분리)
| 파일 | 용도 |
|------|------|
| `application.yml` | 공통. 드라이버/JPA/포트 |
| `application-local.yml` | 로컬 Docker MySQL (`127.0.0.1:3307`, recare/recare) |
| `application-dev.yml` | 공용 개발 DB (OCI VM). SSH 터널 경유 `127.0.0.1:3308` |
| `application-prod.yml` | 운영. `DB_URL`/`DB_USERNAME`/`DB_PASSWORD` 환경변수 주입, `ddl-auto: validate` |

- 기본 프로파일은 `local`. 공용 DB는 `SPRING_PROFILES_ACTIVE=dev`, 운영은 `prod`
- **설정 파일에 비밀번호를 커밋하지 않습니다**

## 공용 개발 DB (OCI VM)
Aiven 서비스가 삭제되어(호스트 자체가 DNS에서 사라짐) VM 으로 이전했습니다.

- 호스트: `158.179.163.113` (OCI, ap-chuncheon-1) · 컨테이너 `recare-mysql` · MySQL 8.4
- 경로: `~/recare/` (compose 프로젝트명 **`recare`**) · 접속정보는 VM `~/recare/.env` 에만 있음
- **DB 포트는 외부에 공개하지 않습니다.** `127.0.0.1:3307` 로만 바인딩돼 있고 접속은 SSH 터널로 합니다

```
./scripts/dev.sh          # 터널 연결 + dev 프로파일로 앱 실행 (이거 하나면 됨)
./scripts/dev.sh up       # 터널만 연결
./scripts/dev.sh down     # 터널 끊기
./scripts/dev.sh status   # 상태 확인
./scripts/dev.sh db       # mysql 클라이언트로 바로 접속
```

터널은 한 번 뜨면 계속 유지되고, 이미 떠 있으면 재사용합니다(멱등).
SSH keepalive(30초)가 걸려 있어 유휴 상태로 끊기지 않습니다.
키 경로나 포트가 다르면 `RECARE_SSH_KEY` / `RECARE_VM_HOST` / `RECARE_DB_PORT` 로 덮어쓰세요.

이 VM 에는 다른 팀 서비스(api.hwangs.site)가 함께 떠 있습니다. 반드시 지킬 것:
- `sudo docker compose -p recare ...` — **프로젝트명을 항상 명시**
- **`--remove-orphans` 금지** — 다른 스택의 nginx 가 내려가 api.hwangs.site 가 죽습니다
- 자동 백업이 아직 없습니다

## 인증 설계
- **전화번호 기반** 회원가입 / 로그인 (phone이 unique key)
- JWT Stateless, AccessToken + RefreshToken (`UserSession` 엔티티)
- 공개 엔드포인트: `auth/signup`, `auth/signin`, `auth/token/refresh`, `auth/verify/**`, `GET /api/v1/hospitals/**`, Swagger
- 나머지 전체 인증 필요

## API 규칙
- Base path: `/api/v1/`
- 인증이 필요한 API는 `Authorization: Bearer <token>` 헤더 사용
- `@AuthenticationPrincipal CustomUserDetails`로 현재 유저 접근
- Swagger UI: `http://localhost:8080/swagger-ui.html`

## 구현된 API
| 메서드 | 경로 | 인증 |
|--------|------|------|
| POST | `/api/v1/auth/signup` | 불필요 |
| POST | `/api/v1/auth/signin` | 불필요 |
| POST | `/api/v1/auth/token/refresh` | 불필요 |
| POST | `/api/v1/auth/verify/send` | 불필요 |
| POST | `/api/v1/auth/verify/check` | 불필요 |
| POST | `/api/v1/auth/logout` | 필요 |
| PUT | `/api/v1/auth/password` | 필요 |
| GET | `/api/v1/users/my` | 필요 |
| PATCH | `/api/v1/users/infochange` | 필요 |
| PATCH | `/api/v1/users/deleteuser` | 필요 |
| POST | `/api/v1/users/fcm` | 필요 |
| DELETE | `/api/v1/users/deletefcm` | 필요 |
| POST | `/api/v1/users/terms` | 필요 |
| GET | `/api/v1/users/termscheck` | 필요 |
| POST | `/api/v1/diagnosis/sessions` | 필요 |
| GET | `/api/v1/diagnosis/sessions/{id}` | 필요 |
| GET | `/api/v1/diagnosis/sessions/{id}/answers` | 필요 |
| POST | `/api/v1/diagnosis/sessions/{id}/answers` | 필요 |
| PATCH | `/api/v1/diagnosis/sessions/{id}/complete` | 필요 |
| GET | `/api/v1/diagnosis/sessions/{id}/result` | 필요 |
| GET | `/api/v1/hospitals` | 불필요 |
| GET | `/api/v1/hospitals/{id}` | 불필요 |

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
- **6,342건**, `src/main/resources/data/hospitals.csv` 원본 보관
- 적재는 수동(`LOAD DATA LOCAL INFILE`) — 로더 코드 없음
- `latitude`, `longitude`는 전부 null — 지오코딩 전까지 위치 검색은 항상 0건
- 로컬 Docker DB 와 공용 개발 DB 양쪽에 동일하게 6,342건 적재돼 있음

## 알려진 이슈 (별도 브랜치에서 처리 예정)
- 모든 에러가 403 빈 응답으로 나감 — `/error` permitAll 누락 + 전역 예외 핸들러 부재
- 로그인 실패 메시지가 계정 존재 여부를 노출
- JWT secretKey 인메모리 생성 — 재시작 시 토큰 전부 무효
- `.cors(withDefaults())`만 있고 `CorsConfigurationSource` bean 부재 — CORS 실질 미설정
- 병원 검색 `LIKE` 와일드카드(`%`, `_`) 미이스케이프
- 페이지 `size` 상한 없음
- `updatedAt` 자동 갱신 없음 (`@PreUpdate`/auditing 부재)

## 진행 현황
- [x] 프로젝트 세팅 / JWT 인증 / 회원가입·로그인
- [x] 토큰 재발급 · 본인인증 · 약관 · FCM
- [x] 진단(diagnosis) API
- [x] 병원 데이터 적재 + 검색/상세 API
- [x] Swagger UI
- [x] 설정 프로파일 분리
- [x] 공용 개발 DB 구축 (OCI VM, Aiven 대체)
- [ ] 공용 개발 DB 자동 백업
- [ ] 병원 좌표 지오코딩 (Kakao API)
- [ ] 케이스(사고) 관련 API
- [ ] 위 "알려진 이슈" 정리
