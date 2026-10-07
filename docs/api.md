# Recare Server API 명세

| 항목 | 내용 |
| --- | --- |
| **Base URL** | `https://recare.hwangs.site` |
| **로컬** | `http://localhost:8080` |
| **Swagger** | https://recare.hwangs.site/swagger-ui.html |
| **OpenAPI JSON** | https://recare.hwangs.site/v3/api-docs |
| **응답 래핑** | **없음** — 공통 Wrapper 없이 DTO를 그대로 반환한다 |
| **엔드포인트 수** | 30개 (공개 15 / 인증 15) |
| **최초 작성일** | 2026-10-08 |
| **최종 수정일** | 2026-10-08 |

---

## 공통

### 인증

로그인 응답의 `accessToken` 을 헤더에 넣는다.

```
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

| 토큰 | 유효기간 | 용도 |
| --- | --- | --- |
| `accessToken` | 24시간 | API 호출 |
| `refreshToken` | 14일 | 액세스 토큰 재발급 |
| `resetToken` | 10분 | 비밀번호 재설정 전용 |

토큰에는 용도(`typ`) 가 박혀 있어 **서로 통용되지 않는다.** refreshToken 으로 API 를 호출하면 401 이다.

> ⚠️ 현재 JWT 서명 키가 서버 메모리에서 생성된다. **서버를 재배포·재시작하면 발급된 토큰이 전부 무효가 되어 재로그인이 필요하다.** 수정 예정.

### 에러 응답

모든 에러는 동일한 형태다.

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "입력값이 올바르지 않습니다.",
  "path": "/api/v1/auth/signup",
  "fieldErrors": [
    { "field": "phone", "message": "휴대폰 번호 형식이 올바르지 않습니다. 예: 01012345678" }
  ],
  "timestamp": "2026-10-08T01:23:45.678"
}
```

| Key | Type | Description |
| --- | --- | --- |
| `status` | `Int` | HTTP 상태 코드 |
| `error` | `String` | 상태 코드 이름 |
| `message` | `String` | 사용자에게 보여줄 수 있는 메시지 |
| `path` | `String` | 요청 경로 |
| `fieldErrors` | `List<FieldError>?` | 입력값 검증 실패일 때만. 그 외에는 `null` |
| `timestamp` | `String` | 서버 시각 |

### 공통 상태 코드

| Status | 발생 상황 |
| --- | --- |
| `400` | 입력값 검증 실패(`fieldErrors` 포함), 비즈니스 규칙 위반 (중복 아이디, 만료된 인증번호 등) |
| `401` | 토큰 없음·만료·용도 불일치, 로그인 실패, 본인확인 실패 |
| `403` | 인증은 됐으나 권한 없음 |
| `404` | 대상 없음 (없는 병원 id 등) |
| `409` | 상태 충돌 |
| `500` | 서버 오류. 응답에는 내부 정보를 담지 않고 서버 로그에만 남는다 |

### 공통 규칙

| 항목 | 규칙 |
| --- | --- |
| 아이디 | 영문·숫자·밑줄 4~20자 (`^[a-zA-Z0-9_]{4,20}$`) |
| 비밀번호 | 8자 이상 + 영문·숫자·특수문자 각 1자 이상 |
| 휴대폰 번호 | 하이픈 유무 양쪽 허용. **저장·조회는 숫자만 남긴 형태로 통일**된다 |
| 통신사 | `SKT` · `KT` · `LGU` · `MVNO` |
| 날짜 | `yyyy-MM-dd` / 일시 `yyyy-MM-ddTHH:mm:ss.SSS` |

> **SMS·이메일 발송은 아직 mock 이다.** 인증번호는 실제로 발송되지 않고 **서버 로그**에 아래 형태로 출력된다.
> `[인증번호] type=PHONE purpose=SIGNUP target=01012345678 code=123456`

---

## 플로우

### 회원가입 (3단계)

```
1. GET  /api/v1/auth/check-id?loginId=hong123      아이디 중복 확인
2. POST /api/v1/auth/verify/send   {phone, purpose:"SIGNUP"}
   POST /api/v1/auth/verify/check  {phone, code, purpose:"SIGNUP"}
3. POST /api/v1/auth/signup        {name, loginId, password, residentFront,
                                    residentGenderDigit, carrier, phone, address, email?}
```

2단계를 건너뛰고 가입하면 `400 휴대폰 인증이 필요합니다.`

### 아이디 찾기

```
휴대폰:  POST /auth/verify/send        {phone, purpose:"FIND_ID"}
        POST /auth/verify/check       {phone, code, purpose:"FIND_ID"}
        POST /auth/find-id/phone      {name, carrier, phone, code}

이메일:  POST /auth/email/verify/send  {email, purpose:"FIND_ID"}
        POST /auth/email/verify/check {email, code, purpose:"FIND_ID"}
        POST /auth/find-id/email      {name, email, code}
```

**한 번호·이메일에 여러 계정이 있을 수 있어 목록으로 반환된다.** 전체 아이디는 내려주지 않고 일부를 가린다.

### 비밀번호 재설정 (2단계)

```
1. POST /auth/verify/send                  {phone, purpose:"RESET_PASSWORD"}
   POST /auth/password/reset/verify/phone  {loginId, carrier, phone, code}  → resetToken
2. POST /auth/password/reset               {resetToken, newPassword}
```

`resetToken` 은 **10분** 유효하다. 재설정이 끝나면 해당 계정의 **기존 세션이 전부 만료**된다.

> 목적(`purpose`)이 다른 인증번호는 서로 통용되지 않는다. 가입용으로 받은 코드로 비밀번호를 재설정할 수 없다.

---

## Auth — 15개

### `GET /api/v1/auth/check-id`

아이디 중복 확인. **인증 불필요**

| Query | Type | Required | Example |
| --- | --- | --- | --- |
| `loginId` | `String` | O | `hong123` |

```json
{ "loginId": "hong123", "available": true }
```

| Key | Type | Description |
| --- | --- | --- |
| `loginId` | `String` | 확인한 아이디 |
| `available` | `Boolean` | `true` 면 사용 가능 |

---

### `POST /api/v1/auth/signup`

회원가입. 휴대폰 인증 선행 필수. **인증 불필요**

| Key | Type | Required | Description | Example |
| --- | --- | --- | --- | --- |
| `name` | `String` | O | 이름 | 홍길동 |
| `loginId` | `String` | O | 영문·숫자·밑줄 4~20자 | hong123 |
| `password` | `String` | O | 8자 이상 + 영문·숫자·특수문자 | Test1234! |
| `residentFront` | `String` | O | 주민등록번호 앞 6자리 | 900115 |
| `residentGenderDigit` | `String` | O | 뒷자리 첫 1자리 | 1 |
| `carrier` | `String` | O | `SKT`·`KT`·`LGU`·`MVNO` | SKT |
| `phone` | `String` | O | 하이픈 무관 | 010-1234-5678 |
| `address` | `String` | O | 거주지 주소 | 서울특별시 강남구 테헤란로 123 |
| `email` | `String` | X | 아이디·비밀번호 찾기에 쓰임 | hong@recare.kr |

> **주민등록번호는 저장하지 않는다.** 앞 6자리와 뒷자리 첫 자리로 `birthDate` 와 `gender` 만 도출하고 원본은 버린다.
> 뒷자리 첫 자리 → `1·2·5·6` = 1900년대, `3·4·7·8` = 2000년대 / 홀수 = 남성, 짝수 = 여성

```json
{ "accessToken": "eyJ...", "refreshToken": "eyJ...", "tokenType": "Bearer" }
```

| Status | 상황 |
| --- | --- |
| `400` | 이미 사용 중인 아이디입니다. / 휴대폰 인증이 필요합니다. / 휴대폰 인증이 완료되지 않았습니다. |

---

### `POST /api/v1/auth/signin`

로그인. **인증 불필요**

| Key | Type | Required | Example |
| --- | --- | --- | --- |
| `loginId` | `String` | O | hong123 |
| `password` | `String` | O | Test1234! |

```json
{ "accessToken": "eyJ...", "refreshToken": "eyJ...", "tokenType": "Bearer" }
```

| Status | 상황 |
| --- | --- |
| `401` | 아이디 또는 비밀번호가 일치하지 않습니다. |

> 아이디가 없는 경우와 비밀번호가 틀린 경우의 **응답이 동일하다.** 계정 존재 여부를 외부에서 알 수 없게 하기 위함이다.

---

### `POST /api/v1/auth/token/refresh`

액세스 토큰 재발급. **인증 불필요**

| Key | Type | Required |
| --- | --- | --- |
| `refreshToken` | `String` | O |

```json
{ "accessToken": "eyJ...", "tokenType": "Bearer" }
```

| Status | 상황 |
| --- | --- |
| `401` | 유효하지 않은 리프레시 토큰입니다. / 저장된 세션이 없습니다. / 만료된 리프레시 토큰입니다. |

---

### `POST /api/v1/auth/verify/send`

휴대폰 인증번호 발송. **인증 불필요**

| Key | Type | Required | Description | Example |
| --- | --- | --- | --- | --- |
| `phone` | `String` | O | 하이픈 무관 | 01012345678 |
| `purpose` | `String` | X | `SIGNUP`(기본)·`FIND_ID`·`RESET_PASSWORD` | SIGNUP |

응답 본문 없음 (`200`). 코드 유효기간 **5분**.

---

### `POST /api/v1/auth/verify/check`

휴대폰 인증번호 확인. **인증 불필요**

| Key | Type | Required |
| --- | --- | --- |
| `phone` | `String` | O |
| `code` | `String` | O |
| `purpose` | `String` | X |

```json
{ "verified": true }
```

| Status | 상황 |
| --- | --- |
| `400` | 인증번호를 먼저 발송해주세요. / 인증번호가 만료되었습니다. / 인증번호가 일치하지 않습니다. |

---

### `POST /api/v1/auth/email/verify/send`

이메일 인증번호 발송. **인증 불필요**

| Key | Type | Required | Description |
| --- | --- | --- | --- |
| `email` | `String` | O | 이메일 형식 |
| `purpose` | `String` | X | 기본 `FIND_ID` |

응답 본문 없음 (`200`).

---

### `POST /api/v1/auth/email/verify/check`

이메일 인증번호 확인. **인증 불필요**

| Key | Type | Required |
| --- | --- | --- |
| `email` | `String` | O |
| `code` | `String` | O |
| `purpose` | `String` | X |

```json
{ "verified": true }
```

---

### `POST /api/v1/auth/find-id/phone`

아이디 찾기 (휴대폰 인증). **인증 불필요**

| Key | Type | Required | Example |
| --- | --- | --- | --- |
| `name` | `String` | O | 홍길동 |
| `carrier` | `String` | O | SKT |
| `phone` | `String` | O | 01012345678 |
| `code` | `String` | O | 123456 |

```json
{
  "accounts": [
    { "maskedLoginId": "hyun*****ong", "joinedAt": "2026-08-14" },
    { "maskedLoginId": "reca***024",   "joinedAt": "2027-01-02" }
  ]
}
```

| Key | Type | Description |
| --- | --- | --- |
| `accounts` | `List<Account>` | 조건에 맞는 계정 목록. 없으면 빈 배열 |
| `accounts[].maskedLoginId` | `String` | 앞 4자와 끝 3자만 남기고 가린 아이디 |
| `accounts[].joinedAt` | `String` | 가입일 `yyyy-MM-dd` |

---

### `POST /api/v1/auth/find-id/email`

아이디 찾기 (이메일 인증). **인증 불필요**

| Key | Type | Required |
| --- | --- | --- |
| `name` | `String` | O |
| `email` | `String` | O |
| `code` | `String` | O |

응답은 `find-id/phone` 과 동일.

---

### `POST /api/v1/auth/password/reset/verify/phone`

비밀번호 재설정 1단계 — 휴대폰 본인확인. **인증 불필요**

| Key | Type | Required |
| --- | --- | --- |
| `loginId` | `String` | O |
| `carrier` | `String` | O |
| `phone` | `String` | O |
| `code` | `String` | O |

```json
{ "resetToken": "eyJ...", "expiresInSeconds": 600 }
```

| Status | 상황 |
| --- | --- |
| `401` | 입력하신 정보와 일치하는 계정이 없습니다. |

---

### `POST /api/v1/auth/password/reset/verify/email`

비밀번호 재설정 1단계 — 이메일 본인확인. **인증 불필요**

| Key | Type | Required |
| --- | --- | --- |
| `loginId` | `String` | O |
| `email` | `String` | O |
| `code` | `String` | O |

응답은 위와 동일.

---

### `POST /api/v1/auth/password/reset`

비밀번호 재설정 2단계. **인증 불필요** (resetToken 으로 본인 확인)

| Key | Type | Required | Description |
| --- | --- | --- | --- |
| `resetToken` | `String` | O | 1단계 응답값 |
| `newPassword` | `String` | O | 8자 이상 + 영문·숫자·특수문자 |

응답 본문 없음 (`200`). 기존 세션이 전부 만료된다.

| Status | 상황 |
| --- | --- |
| `401` | 재설정 요청이 만료되었습니다. 처음부터 다시 진행해주세요. |

---

### `POST /api/v1/auth/logout` 🔒

로그아웃. 전달한 refreshToken 세션을 폐기한다.

| Key | Type | Required |
| --- | --- | --- |
| `refreshToken` | `String` | O |

응답 본문 없음 (`200`).

---

### `PUT /api/v1/auth/password` 🔒

비밀번호 변경 (로그인 상태).

| Key | Type | Required | Description |
| --- | --- | --- | --- |
| `currentPassword` | `String` | O | 현재 비밀번호 |
| `newPassword` | `String` | O | 8자 이상 + 영문·숫자·특수문자 |

응답 본문 없음 (`200`). 변경 후 **기존 세션이 전부 만료**되므로 재로그인이 필요하다.

| Status | 상황 |
| --- | --- |
| `401` | 현재 비밀번호가 일치하지 않습니다. |

---

## User — 7개 (전부 인증 필요 🔒)

### `GET /api/v1/users/my`

내 정보 조회.

```json
{
  "id": 1,
  "loginId": "hong123",
  "name": "홍길동",
  "birthDate": "1990-01-15",
  "gender": "M",
  "phone": "01012345678",
  "carrier": "SKT",
  "email": "hong@recare.kr",
  "address": "서울특별시 강남구 테헤란로 123",
  "language": "KO",
  "isVerified": true
}
```

| Key | Type | Description |
| --- | --- | --- |
| `id` | `Long` | 내부 식별자 |
| `loginId` | `String` | 로그인 아이디 |
| `name` | `String` | 이름 |
| `birthDate` | `String?` | 생년월일 `yyyy-MM-dd` |
| `gender` | `String?` | `M` / `F` |
| `phone` | `String` | 숫자만 |
| `carrier` | `String?` | 통신사 |
| `email` | `String?` | 이메일 |
| `address` | `String?` | 주소 |
| `language` | `String` | 기본 `KO` |
| `isVerified` | `Boolean` | 본인인증 완료 여부 |

---

### `PATCH /api/v1/users/infochange`

내 정보 수정. **전부 선택값** — 보낸 항목만 바뀐다. 아이디·생년월일은 변경 대상이 아니다.

| Key | Type | Required |
| --- | --- | --- |
| `name` | `String` | X |
| `gender` | `String` | X |
| `language` | `String` | X |
| `address` | `String` | X |
| `carrier` | `String` | X |
| `email` | `String` | X |

응답은 `UserResponse` (위와 동일).

---

### `PATCH /api/v1/users/deleteuser`

회원 탈퇴. 요청 본문 없음, 응답 본문 없음 (`200`).

---

### `POST /api/v1/users/fcm`

FCM 토큰 등록.

| Key | Type | Required | Description |
| --- | --- | --- | --- |
| `token` | `String` | O | FCM 등록 토큰 |
| `deviceType` | `String` | X | `IOS` / `ANDROID` 등 |

응답 본문 없음 (`200`).

---

### `DELETE /api/v1/users/deletefcm`

FCM 토큰 삭제. 요청 본문은 `POST /users/fcm` 과 동일.

> ⚠️ `DELETE` 메서드에 **요청 본문이 필요하다.** 일부 HTTP 클라이언트는 DELETE 바디를 기본으로 보내지 않으니 확인이 필요하다.

| Status | 상황 |
| --- | --- |
| `400` | 등록된 FCM 토큰을 찾을 수 없습니다. |

---

### `POST /api/v1/users/terms`

약관 동의 저장.

| Key | Type | Required | Example |
| --- | --- | --- | --- |
| `termsType` | `String` | O | SERVICE |
| `termsVersion` | `String` | O | 1.0 |

응답 본문 없음 (`200`).

---

### `GET /api/v1/users/termscheck`

약관 동의 내역 조회.

```json
[
  { "id": 1, "termsType": "SERVICE", "termsVersion": "1.0", "agreedAt": "2026-10-08T01:23:45.678" }
]
```

---

## Diagnosis — 6개 (전부 인증 필요 🔒)

### `POST /api/v1/diagnosis/sessions`

진단 세션 생성.

| Key | Type | Required | Default |
| --- | --- | --- | --- |
| `entryPoint` | `String` | X | `CHATBOT` |
| `purposeType` | `String` | X | `CHECK_ELIGIBILITY` |

```json
{
  "id": 1,
  "status": "IN_PROGRESS",
  "entryPoint": "CHATBOT",
  "purposeType": "CHECK_ELIGIBILITY",
  "resultSummary": null,
  "recommendedAction": null,
  "createdAt": "2026-10-08T01:23:45.678",
  "updatedAt": "2026-10-08T01:23:45.678"
}
```

---

### `GET /api/v1/diagnosis/sessions/{id}`

진단 세션 조회. 응답은 위와 동일.

| Status | 상황 |
| --- | --- |
| `400` | 진단 세션을 찾을 수 없습니다. |

---

### `POST /api/v1/diagnosis/sessions/{id}/answers`

답변 저장.

| Key | Type | Required | Example |
| --- | --- | --- | --- |
| `questionKey` | `String` | O | ACCIDENT_TYPE |
| `answerType` | `String` | O | SINGLE_CHOICE |
| `answerValue` | `String?` | X | 업무 중 사고 |

```json
{
  "id": 1,
  "questionKey": "ACCIDENT_TYPE",
  "answerType": "SINGLE_CHOICE",
  "answerValue": "업무 중 사고",
  "createdAt": "2026-10-08T01:23:45.678"
}
```

| Status | 상황 |
| --- | --- |
| `400` | 진행 중인 진단 세션이 아닙니다. |

---

### `GET /api/v1/diagnosis/sessions/{id}/answers`

답변 목록 조회. 위 객체의 배열을 반환한다.

---

### `PATCH /api/v1/diagnosis/sessions/{id}/complete`

세션 완료 처리. 요청 본문 없음. 응답은 `DiagnosisSessionResponse`.

| Status | 상황 |
| --- | --- |
| `400` | 이미 완료된 진단 세션입니다. |

---

### `GET /api/v1/diagnosis/sessions/{id}/result`

진단 결과 조회.

```json
{
  "sessionId": 2,
  "resultSummary": "입력된 정보만으로는 추가 확인이 필요합니다.",
  "recommendedAction": "기본 정보 추가 입력",
  "requiredDocuments": ["진단서", "사고 또는 질병 관련 자료"],
  "nextActions": ["추가 질문 진행하기", "챗봇으로 질문하기"]
}
```

| Status | 상황 |
| --- | --- |
| `400` | 아직 완료되지 않은 진단 세션입니다. |

`recommendedAction` 과 `resultSummary` 는 저장된 답변에 따라 서버가 생성한다. 위는 답변 1건만 넣었을 때의 실제 응답이다.

---

## Hospital — 2개 (인증 불필요)

### `GET /api/v1/hospitals`

병원 검색. 근로복지공단 산재보험 지정의료기관 **6,342건** (2024.12.31 기준).

| Query | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `keyword` | `String` | X | — | 병원명 또는 주소 부분 일치 |
| `isDesignated` | `Boolean` | X | — | 산재 지정 여부 |
| `specialty` | `String` | X | — | 진료과목 |
| `lat` | `Double` | X | — | 현재 위도 |
| `lng` | `Double` | X | — | 현재 경도 |
| `radiusKm` | `Double` | X | `5.0` | 검색 반경 (km) |
| `page` | `Int` | X | `0` | 페이지 번호 |
| `size` | `Int` | X | `20` | 페이지 크기 |

`lat` 과 `lng` 를 함께 보내면 반경 내 결과를 거리순으로 정렬하고 `distance` 를 채운다.

> ⚠️ **현재 모든 병원의 좌표가 비어 있어 `lat`/`lng` 를 보내면 항상 0건이 반환된다.** 지오코딩 전까지는 `keyword` 검색만 사용할 것. 에러가 아니라 빈 목록(`200`)이 오므로 주의.

> ⚠️ `size` 에 상한이 없다. 큰 값을 보내면 그만큼 전부 반환된다.

```json
{
  "content": [
    {
      "id": 1,
      "institutionCode": "1000001",
      "name": "연세대학교의과대학강남세브란스병원",
      "postalCode": "06273",
      "address": "서울 강남구 언주로 211 (도곡동)",
      "phone": "02-2019-2163",
      "isDesignated": true,
      "specialty": null,
      "supportsCompensation": true,
      "latitude": null,
      "longitude": null,
      "distance": null
    }
  ],
  "totalElements": 6342,
  "totalPages": 6342,
  "size": 1,
  "number": 0,
  "first": true,
  "last": false,
  "numberOfElements": 1,
  "empty": false
}
```

| Key | Type | Description |
| --- | --- | --- |
| `content` | `List<Hospital>` | 결과 목록 |
| `totalElements` | `Long` | 전체 건수 |
| `totalPages` | `Int` | 전체 페이지 수 |
| `size` | `Int` | 페이지 크기 |
| `number` | `Int` | 현재 페이지 (0부터) |
| `first` / `last` | `Boolean` | 첫/마지막 페이지 여부 |
| `numberOfElements` | `Int` | 이번 페이지 건수 |
| `empty` | `Boolean` | 결과 없음 여부 |

**Hospital**

| Key | Type | Description |
| --- | --- | --- |
| `id` | `Long` | 식별자 |
| `institutionCode` | `String` | 의료기관기호 |
| `name` | `String` | 병원명 |
| `postalCode` | `String?` | 우편번호 5자리 |
| `address` | `String` | 주소 |
| `phone` | `String?` | 전화번호 (6,239건 보유, 나머지는 `null`) |
| `isDesignated` | `Boolean` | 산재 지정 여부 |
| `specialty` | `String?` | 진료과목 — **현재 전부 `null`** |
| `supportsCompensation` | `Boolean` | 산재 급여 지원 여부 |
| `latitude` / `longitude` | `Double?` | 좌표 — **현재 전부 `null`** |
| `distance` | `Double?` | `lat`/`lng` 를 준 경우의 거리(km) |

---

### `GET /api/v1/hospitals/{id}`

병원 상세 조회. 응답은 위 `Hospital` 객체 하나.

| Status | 상황 |
| --- | --- |
| `404` | 병원을 찾을 수 없습니다. id={id} |

---

## 알려진 제약

연동 전에 알아둘 것들이다.

| 항목 | 내용 |
| --- | --- |
| **SMS·이메일 미연동** | 인증번호가 발송되지 않고 서버 로그에만 출력된다 |
| **JWT 키 휘발** | 서버 재시작 시 모든 토큰 무효. 재배포 후 재로그인 필요 |
| **병원 좌표 없음** | 위치 기반 검색이 항상 0건 |
| **진료과목 없음** | `specialty` 가 전부 `null` 이라 해당 필터가 동작하지 않는다 |
| **페이지 크기 무제한** | `size` 상한이 없다 |
| **CORS** | 네이티브 앱 전용이라 웹 출처가 등록돼 있지 않다. 웹에서 호출하려면 서버에 출처 추가 필요 |
| **Swagger 공개** | 운영 환경에서도 누구나 열람 가능하다 |

## 테스트 계정

```
아이디    recaretest
비밀번호  Test1234!
```
