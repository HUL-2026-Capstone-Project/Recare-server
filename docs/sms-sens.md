# SENS SMS 인증번호 발송

> 2026-10-18: SOLAPI 공급자가 추가되어 기본 공급자는 `SOLAPI` 다. SENS 를 쓰려면 `SMS_PROVIDER=SENS`.
> 발송 제한·트랜잭션·로그 비노출 원칙은 두 공급자가 같다 (`SolapiSmsSender`).

## 구현 범위

- Kotlin 2.1.21 / Spring Boot 4.0.6 / Java 17에 맞춘 `RestClient`와 JDK HTTP client.
- `SmsSender` → `SensSmsSender` / `DisabledSmsSender`; HMAC-SHA256 + Base64 서명.
- `AuthService.sendVerificationCode`가 `SmsVerificationService`로 위임한다. SMS는 `SecureRandom` 6자리, 유효기간 5분, 정규화한 번호 + 목적마다 60초 간격이다.
- 기존 `VerificationCode` 엔티티와 `VerificationCodeRepository` 최신 조회를 그대로 사용한다. 스키마 변경은 없다.
- 이메일 발급/검증/로그는 기존 동작을 유지했다. 인증 코드 재사용·회원가입 시 만료 검증 등 기존 검증 로직은 수정하지 않았다.

## 설정

기본값은 **비활성**이다. 자격증명이 없어도 서버는 기동하고, SMS 요청은 503으로 끝나며 저장한 인증 코드는 롤백된다. 인증번호 로그나 가짜 성공으로 대체하지 않는다.

| 환경변수 | 기본값 | 활성화할 때 필요한 값 |
|---|---|---|
| `SENS_SMS_ENABLED` | `false` | `true` |
| `SENS_SERVICE_ID` | 빈 값 | SENS SMS 서비스 ID |
| `NCP_ACCESS_KEY` | 빈 값 | 발급받은 Access Key |
| `NCP_SECRET_KEY` | 빈 값 | 발급받은 Secret Key |
| `SENS_SENDER_NUMBER` | 빈 값 | SENS에 등록한 발신번호, 숫자만 |

타임아웃은 `recare.sms.sens.connect-timeout=3s`, `read-timeout=5s`이다. 양수만 허용한다. 활성 상태에서 설정이 비어 있거나 발신번호/서비스 ID 형식이 잘못되면 기동에 실패한다. 오류에 설정값은 넣지 않는다.

요청 대상은 `https://sens.apigw.ntruss.com`으로 고정하며 HTTP 리다이렉트를 따르지 않는다. 애플리케이션 차원의 자동 재시도는 없다. 시간 동기화가 되어 있어야 SENS timestamp 인증이 정상 작동한다.

`deploy/docker-compose.yml`과 배포 workflow에도 다섯 환경변수 전달을 추가했다. GitHub Actions에서 사용할 때는 위 이름과 동일한 Repository Secrets를 설정한다. 미설정 상태는 비활성이다. 값은 셸 소스에 직접 치환하지 않고, `scripts/write-deploy-env.py`가 0600 환경파일을 만들어 SSH로 전달한다. `.env` 파일은 Git에서 제외한다. 이번에는 실제 자격증명 저장·CI Secret 설정·발신번호 등록·배포·실제 발송을 수행하지 않았다. 로컬에서는 환경변수만 주입하면 된다.

## HTTP 계약과 접수 추적

기존 `POST /api/v1/auth/verify/send` 요청/성공 응답 계약(200, 빈 본문)은 유지한다.

| 상황 | 응답 |
|---|---|
| 잘못된 전화번호 | 400 |
| SENS HTTP 202 + 본문 `statusCode=202`, `statusName=success`, 유효한 `requestId` | 200 |
| 동일 번호·목적의 60초 이내 재요청 | 429 + `Retry-After`(남은 초, 올림) |
| 비활성, 공급자 오류, 타임아웃, 잘못된 응답, DB 저장/커밋 오류 | 503 |

**SENS의 202는 요청 접수이며 수신 완료가 아니다.** 접수 시 `SENS request accepted: requestId=...`만 기록한다. 이 로그는 DB 커밋 성공도 뜻하지 않는다. 휴대폰 번호, 인증번호, Access/Secret Key, 공급자 오류 본문·원인 예외는 SMS 애플리케이션 로그나 클라이언트 응답에 넣지 않는다. 요청/SQL 바인딩/HTTP wire 상세 로깅을 별도로 활성화하면 이 보장은 적용되지 않는다.

`requestId`는 로그에서 접수 추적에 사용할 수 있지만 DB에 영구 저장하지 않는다. 수신 결과 조회와 상태 동기화는 후속 작업이다.

## 트랜잭션과 동시성의 한계

1. 단일 프로세스에서 동일 번호·목적을 잠근 뒤 독립 트랜잭션을 시작한다. 제한 검사 → 생성 → `saveAndFlush` → SMS 접수 요청 → DB 커밋 순이다. 잠금은 커밋/롤백 뒤 해제되므로 첫 요청 두 개도 동시에 통과하지 않는다. 고정 크기 잠금 배열의 해시 충돌은 관련 없는 번호를 잠시 직렬화할 수 있다.
2. 확정적인 외부 발송 실패·비활성 오류는 DB 저장을 롤백하고 이전 인증 코드를 보존한다. 저장 실패를 가능한 한 발송 전에 확인하려고 먼저 flush한다.
3. **DB와 SENS는 원자적이지 않다.** SENS가 접수한 뒤 DB 커밋이 실패하면 사용자가 DB에 없는 코드를 받을 수 있다. 응답 타임아웃도 접수 여부를 알 수 없다. 외부 발송은 DB 롤백으로 취소할 수 없다. 실패 후 사용자 재요청은 중복 발송을 만들 수 있다.
4. 잠금은 해당 JVM에서만 유효하다. 여러 서버는 같은 제한 검사를 동시에 통과할 수 있다. 단순 최신 레코드 잠금으로 최초 요청 경쟁까지 해결했다고 간주하지 않는다. 다중 서버에서는 고유 키를 가진 발송 제한 테이블이나 Redis 등 공유 제한 저장소가 필요하다.
5. DB 재시도와 발송을 안전하게 조정하려면 outbox/접수 상태·불명 상태 관리/조정 작업 설계를 별도로 진행해야 한다. SENS의 멱등성 보장이 확인되지 않은 상태에서 자동 재발송을 추가하지 않는다.

## 별도 인증 보안 작업

- 기존 평문 인증번호 저장의 해시화, 검증 시도 횟수 제한.
- 인증 완료 결과의 일회성 사용, 회원가입 시 만료 재검사, 재설정 토큰 일회성 처리.
- 다중 서버 제한, 일/시간별 발송 횟수 및 IP별 남용 방지.
- 이메일 mock 발송과 인증번호 로그 제거.

## 자동 테스트

```sh
./gradlew test --no-daemon
./gradlew build --no-daemon
```

- 고정된 외부 계산 HMAC 벡터, SENS 경로/헤더/서명/JSON/90바이트 제한.
- HTTP 오류, 접수 본문 오류, 네트워크 타임아웃 및 자동 재시도 없음.
- 비활성 기동, 활성 설정 바인딩과 필수값 검증.
- 실제 JPA/H2 트랜잭션으로 저장/롤백/기존 코드 보존/60초 경계/동시 최초 요청.
- API 400/429/503 및 기존 200 계약, 민감값 로그 비노출, 이메일 기존 동작.

테스트 프로파일은 메모리 H2를 사용하고 SENS는 Mock으로 대체한다. MySQL 고유의 격리·잠금 동작이나 실제 SMS 수신을 검증한 결과가 아니다. 기존 전체 컨텍스트 테스트도 test 프로파일로 분리해 로컬/공용 DB에 의존하지 않는다.

## 참조한 공식 문서

- [SENS 메시지 발송](https://api.ncloud-docs.com/docs/sens-sms-send)
- [Ncloud API 서명 규격](https://api.ncloud-docs.com/docs/common-ncpapi)
- [Spring Boot 4 REST client](https://docs.spring.io/spring-boot/4.0/reference/io/rest-client.html)
- [Spring JDK HTTP request factory](https://docs.spring.io/spring-framework/docs/7.0.x/javadoc-api/org/springframework/http/client/JdkClientHttpRequestFactory.html)

## 이번 작업 검증 결과 (2026-10-12)

- `./gradlew test --no-daemon`: 성공. 최초 58개 통과.
- DB 저장/커밋 실패 테스트 2개 추가 후 `./gradlew build --no-daemon`: 성공.
- 최종 합계 **60개 통과, 실패 0, 오류 0, 건너뜀 0**. SMS 관련 신규 테스트는 38개다.
- 실행용 JAR 생성: `build/libs/recare-0.0.1-SNAPSHOT.jar`.
- 배포 YAML 구문, Compose 환경변수 8개 전달, `$`·따옴표·역슬래시 보존, 파일 권한 0600, SMS 비활성 기본값, 줄바꿈 거부를 더미 값으로 검증했다. 컨테이너 시작·원격 배포는 하지 않았다.
- `git diff --check`: 통과.
- 실제 SENS 호출, 자격증명 설정, 발신번호 등록, 단말 수신 테스트는 미실행이다.

## 변경 파일 전체 목록

- `.github/workflows/deploy.yml`
- `.gitignore`
- `CLAUDE.md`
- `build.gradle.kts`
- `deploy/docker-compose.yml`
- `docs/sms-sens.md`
- `scripts/write-deploy-env.py`
- `src/main/kotlin/com/recare/auth/controller/AuthController.kt`
- `src/main/kotlin/com/recare/auth/service/AuthService.kt`
- `src/main/kotlin/com/recare/auth/service/SmsVerificationService.kt`
- `src/main/kotlin/com/recare/auth/sms/DisabledSmsSender.kt`
- `src/main/kotlin/com/recare/auth/sms/SensHttpConfig.kt`
- `src/main/kotlin/com/recare/auth/sms/SensSignature.kt`
- `src/main/kotlin/com/recare/auth/sms/SensSmsSender.kt`
- `src/main/kotlin/com/recare/auth/sms/SmsProperties.kt`
- `src/main/kotlin/com/recare/auth/sms/SmsSender.kt`
- `src/main/kotlin/com/recare/common/exception/GlobalExceptionHandler.kt`
- `src/main/resources/application.yml`
- `src/test/kotlin/com/recare/RecareApplicationTests.kt`
- `src/test/kotlin/com/recare/auth/controller/AuthControllerSmsTest.kt`
- `src/test/kotlin/com/recare/auth/service/AuthServiceSmsTest.kt`
- `src/test/kotlin/com/recare/auth/service/SmsTransactionFailureTest.kt`
- `src/test/kotlin/com/recare/auth/sms/SensHttpConfigTest.kt`
- `src/test/kotlin/com/recare/auth/sms/SensSignatureTest.kt`
- `src/test/kotlin/com/recare/auth/sms/SensSmsSenderTest.kt`
- `src/test/resources/application-test.yml`
