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
- 도메인: `auth`, `user`, `hospital`, `accident`, `diagnosis`, `notification`, `config`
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

## 배포 (CI/CD)

`main` 에 푸시되면 GitHub Actions 가 VM 으로 자동 배포한다. (`.github/workflows/deploy.yml`)

```
main 푸시 → 빌드·테스트 → rsync 로 소스 전송 → docker compose 빌드·기동
         → 헬스체크 → nginx reload → 외부 응답 확인
```

| 파일 | 용도 |
|------|------|
| `deploy/Dockerfile` | 멀티스테이지. 래퍼(`./gradlew`)로 빌드해 로컬·CI 와 버전을 맞춤 |
| `deploy/docker-compose.yml` | compose 프로젝트 **`recare-be`**. 포트 비공개, `web` + `recare_default` 네트워크 |
| `deploy/nginx-recare.conf` | `~/sott/nyyb-server/nginx/conf.d/recare.conf` 로 복사해서 사용 |

- 서비스 주소: **https://recare.hwangs.site**
- DB 는 같은 VM 의 `recare-mysql` 컨테이너에 `recare_default` 네트워크로 접근한다 (터널 불필요)

필요한 GitHub Secrets: `SSH_PRIVATE_KEY`, `SSH_HOST`, `SSH_USER`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET_KEY`

이 VM 에는 다른 팀 서비스(api.hwangs.site)가 함께 떠 있다. 반드시 지킬 것:
- compose 프로젝트명을 항상 명시 (`-p recare` DB / `-p recare-be` 앱)
- **`--remove-orphans` 금지** — 다른 스택의 nginx 가 내려가 api.hwangs.site 가 죽는다

## CORS

`CorsConfig` 가 `CorsConfigurationSource` bean 을 제공한다.
`SecurityConfig` 의 `.cors(withDefaults())` 가 이 bean 을 찾아 쓰며, bean 이 없으면
CORS 가 꺼진 것과 같아 브라우저 요청이 전부 막힌다.

| 프로파일 | 허용 출처 |
|---|---|
| `local` / `dev` | `localhost:3000`, `localhost:5173` (및 127.0.0.1) |
| `prod` | `CORS_ALLOWED_ORIGINS` 환경변수 (쉼표 구분) |

- 와일드카드 `*` 대신 `allowedOriginPatterns` 를 쓴다. `allowCredentials=true` 와 `*` 는 함께 쓸 수 없고,
  Vercel 프리뷰처럼 주소가 바뀌는 환경을 받으려면 패턴이 필요하다
- **허용 출처가 비어 있으면 CORS 매핑을 아예 등록하지 않는다.** 빈 목록을 등록하면 Spring 이
  "아무 출처도 허용 안 함" 으로 해석해 Origin 헤더가 붙은 모든 요청을 403 `Invalid CORS request` 로
  거부한다. 같은 출처의 Swagger UI 까지 막히므로 이 경우에는 검사를 걸지 않는다
- 운영 기본값에 서비스 자신의 출처(`https://recare.hwangs.site`)와 로컬 개발 포트가 들어 있다.
  웹 프론트가 생기면 `CORS_ALLOWED_ORIGINS` 환경변수로 덮어쓴다

## 인증 설계
- **아이디(`loginId`) 기반** 회원가입 / 로그인. `loginId` 가 unique key
- **`phone` 은 unique 가 아니다** — 한 휴대폰으로 여러 계정을 만들 수 있고 아이디 찾기에서 함께 조회된다
- 주민등록번호는 저장하지 않는다. 앞 6자리 + 뒷자리 첫 자리로 `birthDate` 와 `gender` 만 도출한다
- 비밀번호 규칙: 8자 이상, 영문·숫자·특수문자 각 1자 이상 (`PasswordPolicy`)
- 휴대폰 번호는 하이픈 유무 양쪽 다 입력받고, 저장·조회는 숫자만 남긴 형태로 통일한다 (`PhoneNumber`)
- JWT Stateless, AccessToken + RefreshToken (`UserSession` 엔티티)
  - 토큰은 `typ` 클레임으로 용도를 구분한다 (ACCESS / REFRESH / PASSWORD_RESET).
    용도가 다른 토큰으로는 API 를 호출할 수 없다
  - **서명 키는 설정값이다** (`jwt.secret-key`). 코드에서 생성하면 재시작마다 토큰이 전부
    무효가 되고 인스턴스를 여러 개 띄울 수 없다
    - `local`/`dev`: `application.yml` 의 개발 전용 고정 키 (재시작해도 토큰 유지)
    - `prod`: `JWT_SECRET_KEY` 환경변수 **필수**. 없거나 32바이트 미만이면 기동 중단
    - 키 생성: `openssl rand -base64 48` · 키를 바꾸면 전체 재로그인 필요
  - 유효기간도 설정값이다 (`jwt.*-validity-seconds`)
  - 토큰마다 `jti`(UUID)를 넣는다. 없으면 같은 초에 두 번 로그인할 때 refreshToken 이 똑같아져 재발급이 500 으로 깨진다
- 본인인증 코드는 대상(`target`) + 종류(PHONE/EMAIL) + 목적(SIGNUP/FIND_ID/RESET_PASSWORD)으로 구분
  - SMS는 SOLAPI 사용. 기본 비활성(503). 설정·테스트·남은 제약은 `docs/sms-solapi.md` 참조
  - 이메일은 기존 MVP mock 유지. 이메일 인증번호 로그도 이번 SMS 작업 범위 밖이다
- 공개 엔드포인트: `auth/signup`, `auth/signin`, `auth/check-id`, `auth/token/refresh`,
  `auth/verify/**`, `auth/email/verify/**`, `auth/find-id/**`, `auth/password/reset**`,
  `GET /api/v1/hospitals/**`, Swagger
- 나머지 전체 인증 필요
- 간편로그인(Face ID / 지문인식)은 기기에 저장된 refreshToken 을 생체인증으로 잠금해제하는 방식이라
  서버 추가 구현이 없다

## API 규칙
- Base path: `/api/v1/`
- 인증이 필요한 API는 `Authorization: Bearer <token>` 헤더 사용
- `@AuthenticationPrincipal CustomUserDetails`로 현재 유저 접근
- Swagger UI: `http://localhost:8080/swagger-ui.html` (운영: `https://recare.hwangs.site/swagger-ui.html`)
  - 로그인 응답의 `accessToken` 을 **Authorize** 버튼에 넣으면 인증 API 를 바로 호출할 수 있다
    (`Bearer ` 접두사는 붙이지 않는다). 새로고침해도 유지된다
  - 태그: Auth / User / Diagnosis / Case / Case Document / Benefit / Notification / Hospital. 공개 엔드포인트는 자물쇠가 표시되지 않는다
  - `springdoc.paths-to-match: /api/v1/**` 로 내부 경로는 문서에서 제외
  - `KotlinRequiredFieldsCustomizer` 가 Kotlin 널 여부를 스키마 `required` 로 옮긴다. null 불가 + 기본값 없는 필드만 required
- 날짜는 `yyyy-MM-dd`, 시각은 **KST 오프셋 없음** (`LocalDateTime`)

## 구현된 API
| 메서드 | 경로 | 인증 |
|--------|------|------|
| GET | `/api/v1/auth/check-id?loginId=` | 불필요 |
| POST | `/api/v1/auth/signup` | 불필요 |
| POST | `/api/v1/auth/signin` | 불필요 |
| POST | `/api/v1/auth/token/refresh` | 불필요 |
| POST | `/api/v1/auth/verify/send` | 불필요 |
| POST | `/api/v1/auth/verify/check` | 불필요 |
| POST | `/api/v1/auth/email/verify/send` | 불필요 |
| POST | `/api/v1/auth/email/verify/check` | 불필요 |
| POST | `/api/v1/auth/find-id/phone` | 불필요 |
| POST | `/api/v1/auth/find-id/email` | 불필요 |
| POST | `/api/v1/auth/password/reset/verify/phone` | 불필요 |
| POST | `/api/v1/auth/password/reset/verify/email` | 불필요 |
| POST | `/api/v1/auth/password/reset` | 불필요 |
| POST | `/api/v1/auth/logout` | 필요 |
| PUT | `/api/v1/auth/password` | 필요 |
| GET | `/api/v1/users/my` | 필요 |
| GET | `/api/v1/users/my/stats` | 필요 |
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
| POST | `/api/v1/cases` | 필요 |
| GET | `/api/v1/cases` | 필요 |
| GET | `/api/v1/cases/{id}` | 필요 |
| PATCH | `/api/v1/cases/{id}` | 필요 |
| PATCH | `/api/v1/cases/{id}/status` | 필요 |
| GET | `/api/v1/cases/{id}/timeline` | 필요 |
| POST | `/api/v1/cases/{id}/timeline` | 필요 |
| PATCH | `/api/v1/cases/{id}/timeline/{timelineId}` | 필요 |
| GET | `/api/v1/cases/{id}/todos` | 필요 |
| POST | `/api/v1/cases/{id}/todos` | 필요 |
| PATCH | `/api/v1/cases/{id}/todos/{todoId}` | 필요 |
| PATCH | `/api/v1/cases/{id}/todos/{todoId}/status` | 필요 |
| DELETE | `/api/v1/cases/{id}/todos/{todoId}` | 필요 |
| GET | `/api/v1/cases/{id}/benefit` | 필요 |
| POST | `/api/v1/cases/{id}/benefit` | 필요 |
| PATCH | `/api/v1/cases/{id}/benefit` | 필요 |
| POST | `/api/v1/cases/{id}/benefit/calculate` | 필요 |
| GET | `/api/v1/cases/{id}/benefit/histories` | 필요 |
| POST | `/api/v1/benefit/preview` | 필요 |
| GET | `/api/v1/document-types` | 필요 |
| GET | `/api/v1/cases/{caseId}/documents` | 필요 |
| POST | `/api/v1/cases/{caseId}/documents` | 필요 |
| GET | `/api/v1/cases/{caseId}/documents/{documentId}` | 필요 |
| GET | `/api/v1/cases/{caseId}/documents/{documentId}/download` | 필요 |
| GET | `/api/v1/notifications` | 필요 |
| PATCH | `/api/v1/notifications/{notificationId}/read` | 필요 |
| PATCH | `/api/v1/notifications/read-all` | 필요 |
| GET | `/api/v1/hospitals` | 불필요 |
| GET | `/api/v1/hospitals/{id}` | 불필요 |
| GET | `/api/v1/hospitals/filters` | 불필요 |

### 회원가입 흐름
1. `GET /auth/check-id?loginId=` 로 아이디 중복 확인
2. `POST /auth/signup` — 휴대폰 인증 없이 가입한다. 사용자는 `isVerified=false` 로 저장된다
   - 문자 인증을 쓰지 않기로 해서(2026-11-11) 가입 때 인증 기록을 확인하지 않는다. 기존 가입자의 값은 그대로다
   - 아이디 찾기·비밀번호 재설정은 앱에서 진입점을 숨겼다. 서버 엔드포인트는 그대로 둔다
   - 요청 본문: `name, loginId, password, residentFront(6자리), residentGenderDigit(1자리), carrier, phone, address, email?, termsAgreements`
     - `termsAgreements: [{termsType, termsVersion}]` — 필수 약관(`SERVICE`, `PRIVACY`)이 빠지면 400. 가입과 같은 트랜잭션에 저장된다

### 마이페이지 숫자
- `GET /users/my/stats` — `activeCaseCount`(종결 아닌 케이스) · `submittedDocumentCount`(올린 서류 수) · `notificationCount`(**안 읽은** 알림 수). **없으면 0, null 없음**
  - 알림을 만드는 기능이 아직 없어 `notificationCount` 는 당분간 0

### 약관 · 회원 탈퇴
- 약관 종류는 `TermsType` enum: `SERVICE`(필수) · `PRIVACY`(필수) · `SENSITIVE`(민감정보) · `MARKETING`(선택). 앱의 `constants/terms.ts` 와 맞춘다
  - `SENSITIVE` 는 지금 **선택**. 앱이 가입 요청에 보내기 시작하면 `TermsType` 의 required 를 true 로 바꾼다 (순서가 바뀌면 가입이 막힌다)
  - 약관 본문 초안은 `docs/terms/` (앱은 `termsContent.ts` 를 그대로 사용)
  - `POST /users/terms` 는 가입 **이후** 추가 동의(새 버전 재동의, 마케팅 추가 동의)용. 동의 철회는 아직 없다
- `PATCH /users/deleteuser` — 본문 없음. 사용자와 그 데이터(케이스 전체·진단·세션·알림·FCM·약관)를 **전부 삭제**한다 (`UserWithdrawalService`)
  - 올린 서류 파일은 DB 커밋이 끝난 뒤 저장소에서 지운다. 파일 삭제가 실패해도 탈퇴는 성공하고 경고 로그만 남는다
  - users·accident_cases·diagnosis_sessions 를 참조하는 테이블을 새로 만들면 `UserWithdrawalService` 에도 추가할 것. 빠지면 외래키 오류로 탈퇴가 실패한다
  - 탈퇴 즉시 access/refresh 토큰 모두 401. 같은 아이디·휴대폰으로 재가입 가능

### 아이디 찾기 / 비밀번호 재설정
- 아이디 찾기: `verify/send`(purpose=FIND_ID) → `find-id/phone` 또는 `email/verify/send` → `find-id/email`
  - 응답은 **마스킹된 아이디 목록**. 전체 아이디는 내려주지 않는다
- 비밀번호 재설정: `verify/send`(purpose=RESET_PASSWORD) → `password/reset/verify/{phone|email}` 로
  `resetToken`(10분) 발급 → `password/reset` 으로 새 비밀번호 설정
  - 비밀번호 변경·재설정 시 기존 세션을 전부 만료시킨다

### GET /api/v1/hospitals 파라미터
| 파라미터 | 설명 | 기본값 |
|----------|------|--------|
| `keyword` | 병원명/주소 검색 | — |
| `isDesignated` | 산재 지정 여부 | — |
| `specialty` | 진료과목. 여러 개 가능(반복 또는 쉼표), 하나라도 맞으면 포함 | — |
| `hospitalType` | 종별(상급종합·종합병원·병원·의원 …). 여러 개 가능 | — |
| `lat`, `lng` | 현재 위치 (있으면 거리순 정렬) | — |
| `radiusKm` | 검색 반경 (km) | 5.0 |
| `page`, `size` | 페이지네이션 | 0, 20 |

## 케이스 (산재 사건)

케이스 코어 13개 + 휴업급여 5개 + 서류 7개 구현 완료. 지사·병원연결 API는 아직이다.

상태값은 전부 `CaseEnums.kt` 한 파일에 모여 있다. 엔티티에는 `@Enumerated(STRING)` 으로
문자열 저장되므로 컬럼 타입 변경 없이 값을 늘릴 수 있다.

| enum | 값 |
|---|---|
| `AccidentType` | `ACCIDENT`(업무상 사고) · `DISEASE`(업무상 질병) · `COMMUTE`(출퇴근 재해) |
| `CaseStatus` | `DRAFT` → `PREPARING` → `SUBMITTED` → `UNDER_REVIEW` → `APPROVED`/`REJECTED` → `IN_TREATMENT` → `CLOSED` |
| `TimelineStepType` | `DIAGNOSIS` · `DOCUMENT_PREP` · `APPLICATION` · `REVIEW` · `DECISION` · `TREATMENT` · `BENEFIT` · `CLOSED` · `ETC` |
| `TimelineStepStatus` | `PENDING` · `IN_PROGRESS` · `DONE` · `SKIPPED` |
| `TodoPriority` | `HIGH` · `MEDIUM` · `LOW` |
| `TodoStatus` | `TODO` · `IN_PROGRESS` · `DONE` |

- **모든 조회·수정이 본인 케이스로 제한된다.** 남의 케이스 id 를 넣으면 403 이 아니라
  **404 "케이스를 찾을 수 없습니다"** 로 응답해 존재 여부가 드러나지 않는다
- 하위 자원(타임라인·할 일)도 경로의 케이스에 속하는지 함께 확인한다
- 케이스 생성 시 `diagnosisSessionId` 를 주면 자가진단에서 이어 만들 수 있다. 본인 세션만 가능
- 상태 변경은 `PATCH /cases/{id}/status` 로 분리했다. 일반 수정에서는 바뀌지 않는다
- 타임라인 `sortOrder` 를 생략하면 기존 항목 뒤에 붙는다
- 응답의 `progress` 가 앱의 5단계 표시를 담는다. 매핑은 `CaseStatus` enum 한 곳에 있다

| status | statusLabel | stage (발생·접수·심사·승인·종결) | group |
|---|---|---|---|
| `DRAFT` | 작성 중 | 1 | ACTIVE |
| `PREPARING` / `SUBMITTED` | 서류 준비 중 / 접수 완료 | 2 | ACTIVE |
| `UNDER_REVIEW` | 심사 중 | 3 | ACTIVE |
| `APPROVED` / `REJECTED` / `IN_TREATMENT` | 승인 / 불승인 / 요양 중 | 4 | ACTIVE |
| `CLOSED` | 종결 | 5 | CLOSED |

- 목록 `GET /cases` 는 페이지네이션 없이 전부. `status`(여러 번 가능) · `group`(ACTIVE/CLOSED) · `sort`(CREATED_AT 기본 / UPDATED_AT / ACCIDENT_DATE, 전부 최신 먼저)
  - 목록에 요양기간과 `summary`(경위 앞 60자)가 들어 있어 홈 카드에 상세 재호출이 필요 없다
- `caseNumber` 는 공단 접수번호라 **사용자가 PATCH 로 입력**한다. 자동 발급하지 않는다
- 진단 정보(`diagnosisName`, `injuredBodyPart`, `diagnosisDate`, `diagnosisHospitalName`)와 세부 유형(`accidentDetail`)은 자유 입력. 병원 연결 기능이 생기면 병원은 그쪽으로 옮긴다

## 케이스 서류 · 알림

- 서류는 `multipart/form-data` 로 `file` + `documentTypeId`. **PDF · JPEG · PNG, 20MB 이하**
  - 형식은 확장자가 아니라 파일 앞부분(시그니처)으로 판별한다. 확장자와 다르면 400. 20MB 초과는 413
  - 파일은 서버 디스크(`recare.documents.storage-root`, 환경변수 `DOCUMENT_STORAGE_ROOT`)에 둔다.
    운영은 named volume `documents-data` → `/var/lib/recare/documents`. 저장 경로는 응답에 내보내지 않고 다운로드 API 로만 준다
  - 다운로드는 `Content-Disposition: attachment`, `X-Content-Type-Options: nosniff`, `Cache-Control: no-store`
  - `DELETE /cases/{caseId}/documents/{documentId}` — 케이스 소유자가 `UPLOADED` 또는 `REJECTED` 서류 삭제. DB 삭제 커밋 후 파일을 정리한다
  - `PATCH /cases/{caseId}/documents/{documentId}/status` — 케이스 소유자는 `UPLOADED` 또는 `REVIEW_REQUIRED` 서류를 `PROCESSING`(검토 요청)으로 변경 가능. `APPROVED`·`REJECTED` 전환은 내부 검토 흐름 전용
  - `status`(`UPLOADED`·`PROCESSING`·`REVIEW_REQUIRED`·`APPROVED`·`REJECTED`)는 업로드 직후 `UPLOADED`로 시작
- 서류 종류는 DB `document_types` 12종 (`deploy/sql/20261028_seed_document_types.sql`). 앱은 `id` 대신 `code` 로 찾는다
- 알림: 목록(최신순, page/size 1~100, `unreadCount` 포함) · 단건 읽음 · 전체 읽음. 카테고리 `CASE` · `DOC` · `PAY` · `INFO`
  - **알림을 만드는 곳(푸시 발송·자동 알림)과 알림 설정은 아직 없다.** 지금은 목록이 항상 비어 있다
- `TodoResponse.linkedDocumentId` 는 케이스 서류 id 지만 설정하는 입력이 없어 항상 null

### 운영 DB 마이그레이션 (`deploy/sql/`)
운영은 `ddl-auto: validate` 라 테이블·컬럼은 **배포 전에** SQL 로 넣는다. 파일명은 `YYYYMMDD_설명.sql`.
- 넣기 전에 운영 스키마 복사본 + SQL 로 `validate` 기동을 확인한다 (DDL 0건이어야 함)
- **한글 데이터가 든 SQL 은 반드시 `mysql --default-character-set=utf8mb4`** 로 넣거나 파일 맨 위에 `SET NAMES utf8mb4;` 를 둔다.
  운영 컨테이너의 mysql 클라이언트 기본값이 `latin1` 이라 그냥 넣으면 글자가 깨진 채 저장된다
- 적용 기록: `20261027_create_notifications` · `20261028_add_case_document_metadata` · `20261028_seed_document_types` (2026-10-29 적용)

## 휴업급여

**원칙: 항상 법정 최소 예상액으로 고지한다.** 판단이 갈리는 지점은 전부 적게 나오는 쪽을 택했다.
산식은 `accident/benefit/TemporaryDisabilityCalculator.kt` (순수 클래스, 단위 테스트 21개).
근거 조문·고시값 확인 기록은 각 `Rule` enum 의 `basis` 에 있다.

| 규칙 | 근거 | 내용 |
|---|---|---|
| 평균임금 | 법 제5조, 시행령 제23·24조 | 상용: 재해 전 3개월 임금총액 ÷ 그 기간 일수 / 일용: 일당 × 통상근로계수(0.73) |
| 기본 | 법 제52조 | 평균임금 × 70%. **요양 3일 이하면 0원** (4일 이상이면 첫날부터 지급) |
| 상한 | 법 제36조⑦ | 최고보상기준 초과 불가. 최저보상기준은 휴업급여 하한이 **아니다** |
| 저소득 | 법 제54조① | 70% 가 최저보상기준×80% 이하면 평균임금×90%. 그 90% 가 최저보상기준×80% 를 넘으면 최저보상기준×80% (단서) |
| 최저임금 | 법 제54조② | 위 본문 결과가 최저임금×8 미만이면 최저임금×8 (단서 구간에는 적용 안 됨) |
| 부분휴업 | 법 제53조 | (평균임금 − 그날 번 임금) × 80% |
| 고령자 | 법 제55조, 별표 1 | 61세부터 단계 감액. 61세 이후 재해는 요양 시작 2년간 유예 (시행령 제51조) |

- `wageInputType`: `REGULAR`(상용) · `DAILY`(일용) · `MULTIPLE_PART_TIME`(복수사업, 합산 총액 입력)
- **제외일은 법정 공제가 아니라 사용자가 직접 빼는 날**(단기 알바 등). 날짜(`excludedDates`)로 빼거나
  개수(`excludedDayCount`)로 뺄 수 있고, 개수로 빼면 금액이 큰 날부터 빠진다(보수적)
- 연도별 고시값은 DB `benefit_standards` 에 둔다. 앱 기동 시 `BenefitStandardSeeder` 가 **없는 연도만** 넣는다
  - 매년 고시가 나오면 시더에 한 줄 추가 (또는 DB 에 직접 INSERT). 값이 없는 연도는 직전 연도 값으로
    계산하고 응답 `warnings` 에 표시한다
  - 2027년은 최저임금(10,700)만 고시됨. 최고·최저보상기준은 고시 후 추가해야 한다
- 고령자 유예 기산점은 케이스의 `treatmentStartDate`. 없으면 재해일로 본다(보수적)
- `POST /benefit/calculate` 는 본문을 보내면 입력값을 먼저 반영(없으면 생성)한 뒤 계산한다.
  화면의 "예상 수령액 확인" 버튼 하나로 처리하라는 용도. 매 계산이 이력에 남는다
  - 보낸 항목만 저장값을 덮고 나머지는 저장값을 쓴다. 목록 필드(제외일·부분휴업일)는 보내면 통째로 교체
- `POST /benefit/preview` 는 케이스 없이 계산만 한다(홈 계산기). 저장·이력 없음. 재해일을 생략하면 요양 시작일로 본다
- `headlineRule` 은 가장 긴 전일 휴업 구간에서 **금액을 최종 결정한** 산식(마지막 산식)이다. 예: 저소득 90% 후 최저임금 보장이면 "최저임금액 보장"
- 금액(`estimatedAmount`, `dailyAmount`, `subtotal`)은 원 단위 정수. 하루 금액마다 1원 미만 버림
- 범위 밖(반영 안 함): 평균임금 증감(제36조⑥), 재요양(제56조), 노무제공자 특례

## 병원 데이터
- 출처: 근로복지공단 산재보험 지정의료기관 현황 (2024.12.31 기준)
- **6,342건**, `src/main/resources/data/hospitals.csv` 원본 보관
- 적재는 수동(`LOAD DATA LOCAL INFILE`) — 로더 코드 없음
- 로컬 Docker DB 와 공용 개발 DB 양쪽에 동일하게 6,342건 적재돼 있음
- **좌표 지오코딩 완료: 6,337 / 6,342 (99.9%)**. 카카오 로컬 API 사용 (`scripts/geocode_hospitals.py`)
  - 성공 경로: 원본 주소 89.9% / 꼬리(층·호) 제거 7.2% / 앞부분만 2.5% / 병원명 검색 0.4%
  - 괄호 안 법정동은 카카오가 그대로 처리하므로 **제거할 필요가 없다**
  - 실패 5건은 지번 주소이거나 폐업 추정. `latitude IS NULL` 로 조회된다
  - 재실행하면 좌표가 없는 건만 이어서 처리한다. 카카오 REST API 키를 `.kakao-key` 에 둔다(커밋 금지)

### 종별 · 진료과목 (건강보험심사평가원)
- 원본(근로복지공단 목록)에는 진료과목·종별이 없어서 **심평원 병원정보서비스**로 붙였다 (`scripts/import_hira_hospitals.py`)
  - 이름·전화·좌표로 매칭: **5,893 / 6,342 (92.9%)**. 못 찾은 449곳은 폐업·이전 추정이라 종별·진료과목이 비어 있다
  - 한방·치과·요양·정신 여부가 다르면 매칭하지 않는다. 틀리게 붙이느니 비워 둔다
- 진료과목은 `hospital_specialties` 테이블(병원당 여러 개). 산재 관련 17개 과만 넣는다. 목록은 `HospitalFilters`
  - 코드는 심평원 실데이터로 검증 (예: 이름에 '정형외과의원'이 든 2,777곳 중 99.8% 가 코드 05)
- 응답: `hospitalType`, `specialties`(배열), `specialty`(쉼표로 이은 문자열, 예전 호환)
- `GET /hospitals/filters` 가 고를 수 있는 진료과목·종별 목록을 준다
- 다시 적재: 병원 목록 TSV 를 뽑아 스크립트 실행 → `build/hira/hira_import.sql` 적용. 전부 지우고 다시 넣으므로 여러 번 돌려도 된다
  - 인증키는 `.hira-key` (커밋 금지). 공공데이터포털 Encoding/Decoding 키 어느 쪽이든 된다
- DB 의 병원은 전부 산재 지정의료기관이라 `isDesignated` 는 항상 true

## 알려진 이슈 (별도 브랜치에서 처리 예정)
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
- [x] 에러 응답 정상화 (전역 예외 핸들러)
- [x] 아이디 기반 인증 / 아이디 찾기 / 비밀번호 재설정
- [x] 공용 개발 DB 구축 (OCI VM, Aiven 대체)
- [ ] 공용 개발 DB 자동 백업
- [ ] 병원 좌표 지오코딩 (Kakao API)
- [x] CI/CD (main → VM 자동 배포)
- [x] 케이스 코어 API (CRUD · 타임라인 · 할 일)
- [x] 휴업급여 계산 API
- [x] 케이스 서류 API (종류 · 목록 · 상세 · 업로드 · 다운로드 · 삭제 · 상태 변경)
- [x] 알림 조회 API (목록 · 읽음 처리)
- [ ] 알림 생성 · 푸시 발송 · 알림 설정
- [ ] 지사 · 병원연결 API
- [x] JWT 서명 키 설정값 분리
- [ ] 위 "알려진 이슈" 정리
