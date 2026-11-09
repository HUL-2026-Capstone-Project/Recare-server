# 알림 설정 API

## `GET /api/v1/users/notification-settings`

Bearer 인증이 필요하다. 저장된 설정 전체를 반환한다. 설정 행이 없는 계정에는 기본값을 적용한다.

## `PATCH /api/v1/users/notification-settings`

Bearer 인증이 필요하다. 전달한 항목만 변경하고 변경 후 전체 설정을 반환한다. 생략하거나 `null`인 항목은 변경하지 않는다.

```json
{
  "pushEnabled": true,
  "case": true,
  "doc": true,
  "pay": true,
  "info": true,
  "marketing": false
}
```

`pushEnabled=false`이면 푸시 발송 정책 판정이 모든 일반 카테고리에 대해 `false`가 된다. `case`, `doc`, `pay`, `info`는 각각 기존 CASE, DOC, PAY, INFO 알림 카테고리에 대응한다. 이 설정은 인앱 알림 저장 여부를 바꾸지 않는다. 계정·보안 알림은 카테고리 설정 대상이 아니다.

응답 예:

```json
{
  "pushEnabled": true,
  "case": true,
  "doc": true,
  "pay": true,
  "info": true,
  "marketing": false
}
```

기본 카테고리 설정과 전체 푸시 설정은 `true`다. `marketing`은 마지막 MARKETING 약관 이력의 동의 상태를 반환하며, 초기 기록이 없으면 `false`다. 마케팅 설정 변경은 설정 변경과 같은 트랜잭션에서 동의/철회 이력을 추가한다. 같은 상태를 다시 보내면 중복 이력을 추가하지 않는다.

마케팅 동의 시 저장하는 약관 버전은 `MARKETING_TERMS_VERSION` 환경변수로 지정한다. 현재 기본값은 `1.0`이다. 배포 전에 실제 사용 약관 버전으로 설정해야 한다.

## 배포 전 DB 작업

운영의 Hibernate 설정은 `validate`이므로 `deploy/sql/2026-11-09-notification-settings.sql`을 먼저 적용한 뒤 애플리케이션을 배포한다. SQL은 기존 약관 이력을 동의 상태로 보존하고, 기존 사용자에 기본 알림 설정 행을 만든다.

## 푸시 발송 연결 상태

현재 코드에는 Firebase 발송기나 Firebase 서비스 계정 설정이 없다. `NotificationSettingsService.shouldSendPush(userId, category)`는 발송기가 연결할 정책 판정 함수다. 발송기 연동 전까지 이 API만으로는 외부 푸시 발송이 발생하지 않는다. 서비스 계정 키는 저장소에 추가하지 말고 배포 비밀값으로 관리한다.
