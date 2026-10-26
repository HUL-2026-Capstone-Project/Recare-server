# SOLAPI 휴대폰 인증 문자

휴대폰 인증 문자는 공식 SOLAPI Kotlin/Java SDK(`com.solapi:sdk:1.2.0`)를 통해 발송합니다. 발송 경계는 `SmsSender`이고, SOLAPI SDK 어댑터는 별도 Java 클래스로 감싸므로 인증번호 생성·저장·검증 흐름과 인증 API는 그대로 유지됩니다.

## SOLAPI 계정 준비

1. SOLAPI 계정에서 API Key와 API Secret을 발급합니다.
2. 문자 발신번호를 등록하고 승인 상태인지 확인합니다. `SOLAPI_SENDER_NUMBER`에는 하이픈 없이 숫자만 설정합니다.
3. 발신 잔액 및 문자 발송 정책을 확인합니다.

계정, API 키, 발신번호 관리: [SOLAPI 콘솔](https://console.solapi.com/). SDK 사용법은 [공식 SDK 문서](https://github.com/solapi/solapi-kotlin)를 참고합니다.

## 환경변수

| 변수 | 설명 |
| --- | --- |
| `SOLAPI_SMS_ENABLED` | 발송 활성화 여부. 기본값은 `false`; 발송하려면 `true` |
| `SOLAPI_API_KEY` | SOLAPI API Key |
| `SOLAPI_API_SECRET` | SOLAPI API Secret |
| `SOLAPI_SENDER_NUMBER` | SOLAPI에 등록·승인된 발신번호(숫자만) |

운영 배포에서는 네 변수를 GitHub Actions Repository Secrets에 등록합니다. API 키와 시크릿은 코드, 로그, 저장소 파일에 넣지 않습니다. SMS 기능은 기본 비활성화이므로 API 자격증명을 설정한 뒤 `SOLAPI_SMS_ENABLED=true`로 켜야 합니다. 비활성 상태의 인증번호 발송 요청은 기존 동작대로 503을 반환합니다.

Docker Compose로 직접 실행할 때는 배포 환경의 보호된 `.env` 파일에 동일한 변수를 설정합니다. 기존 DB/JWT 변수를 유지해야 하며, `.env` 파일 권한은 사용자만 읽고 쓸 수 있도록 제한합니다.

## 기존 인증 흐름과 동작

- 발송 API, 요청/응답 스키마, 회원가입·아이디 찾기·비밀번호 재설정의 인증 목적은 유지합니다.
- 서버는 기존과 같이 6자리 코드를 생성해 5분간 저장하고, 같은 휴대폰 번호와 목적에 대해 60초 발송 제한을 적용합니다.
- SOLAPI 접수 ID를 내부 요청 ID로 기록합니다. 접수 성공은 통신사/단말 수신 성공을 보장하지 않습니다.
- 발송 오류나 잘못된 응답은 자격증명과 공급자 응답을 외부에 노출하지 않고 503으로 처리합니다. 재발송 제한은 429와 `Retry-After`를 유지합니다.
- DB 저장과 외부 문자 발송은 하나의 원자적 작업이 아닙니다. DB 저장 후 공급자 요청이 실패하면 트랜잭션은 롤백되지만, 외부 시스템의 처리 여부까지 되돌릴 수는 없습니다.

## 검증

테스트는 `SolapiMessageClient` 대역(mock/fake)을 사용하므로 실제 문자 발송이나 유료 API 호출을 하지 않습니다. 운영 발송을 확인해야 할 때는 설정과 발신번호를 검토한 뒤, 사용자가 별도로 승인한 수동 절차로 소액 테스트를 진행합니다.
