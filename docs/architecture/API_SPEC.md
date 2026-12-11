# API 명세서 (API_SPEC)

| 항목 | 내용 |
|---|---|
| 문서 상태 | **승인** — DEC-036(Q12 잔여 (A) 단건·AQ 결정)·DEC-037(Q34 (B), CR-001)·DEC-039(설계 게이트, DECISION_LOG (*24) 승인 범위 포함) |
| 작성 | AA, 2026-12-10 |
| 기준 | 요구사항 기준선 **v1.1** (DEC-039), ARCHITECTURE.md·DB_DESIGN.md(승인) |
| 저장 방식 | **단건 저장 확정**(Q12 (A), DEC-036 AQ-02) — 등록·수정·삭제는 1건 단위. 일괄 처리는 복원(5.3·5.4)만 |
| 범위 | 관리 화면용 API만(DEC-011). 타 시스템 조회 API(REQ-010) 제외. **REQ-014(복구 기동 옵션)는 API 없음**(ARCHITECTURE.md 5.7) |

- 이 문서가 프론트·백엔드 간 **계약 기준**이다. 변경은 AA를 거친다(CLAUDE.md 7절). 프론트는 이 문서 기준으로 MSW mock을 작성한다.

---

## 1. 공통 규칙

### 1.1 기본
| 항목 | 규칙 |
|---|---|
| 기본 경로 | `/api` |
| 형식 | `Content-Type: application/json; charset=UTF-8` |
| 인증 | 세션 쿠키. `POST /api/auth/login`, `POST /api/auth/logout` 외 모든 API는 로그인 필요(DEC-020). 비밀번호 변경 필요 상태에서는 `/api/auth/me`, `/api/auth/password`, `/api/auth/logout`만 허용(DEC-028, DEC-037) — ARCHITECTURE 5.1 |
| CSRF | 1.5절 |
| 시각 | ISO-8601 오프셋 포함 문자열, 서버 기준 시간대 Asia/Seoul (`2026-12-10T14:03:00+09:00`) |
| Y/N 값 | `"Y"` / `"N"` 문자열 |
| 코드값 | 서버가 앞뒤 공백 제거 후 대문자로 변환하여 처리(DEC-003). 경로 변수·검색 조건의 코드값도 대문자로 변환 후 비교 |
| 아이디 | 서버가 앞뒤 공백 제거 후 **소문자로 변환**하여 처리(AQ-10 (A)). 경로 변수 `{loginId}` 포함 |
| 문자열 입력 | 코드명·설명·비고는 앞뒤 공백 제거. 설명·비고가 빈 문자열이면 `null`로 저장·응답 |
| 경로의 식별자 | 그룹: `{groupCode}`, 상세: `{groupCode}/{detailCode}`, 계정: `{loginId}` |
| 용어 "사용 중" | 이 문서에서 코드의 "사용 중"은 **삭제되지 않은 상태**(`del_yn='N'`, ARCHITECTURE 6.2)를 뜻하며 사용여부(`useYn`)와 무관하다. 사용여부 Y는 "사용", N은 "미사용"으로 표기한다 |
| 시스템 처리 값 | 감사 필드(`createdBy`, `updatedBy`, `deletedBy`)에 예약값 `"#SYSTEM"`이 올 수 있다(초기 admin 생성, 복구 기동 옵션). 화면은 "시스템"으로 표시(SCREEN_DESIGN 9절) |

### 1.2 성공 응답
```json
{ "data": { ... }, "message": "선택. 화면에 그대로 표시할 안내 문구" }
```
- 본문이 없는 성공은 `204 No Content`(API-16 로그아웃, API-22 계정 삭제). 이 경우 화면 문구는 SCREEN_DESIGN에 정의된 고정 문구를 쓴다.

### 1.3 페이징
요청 쿼리: `page`(1부터, 기본 1), `size`(기본 20, 허용 **10·20·50** — DEC-035 SC-4)
```json
{ "data": { "items": [ ... ], "page": 1, "size": 20, "totalElements": 135, "totalPages": 7 } }
```
- `page < 1` 또는 허용값 외 `size` → 400 `VALIDATION_FAILED`(`fieldErrors`에 해당 필드). 숫자가 아닌 값(`page=abc`)도 허용값 외로 보아 같다(사유 "허용되지 않은 값입니다."). 2절 `BAD_REQUEST`의 "타입 불일치"보다 이 절이 우선한다.
- 마지막 페이지를 넘는 `page` → 200, `items: []`(오류 아님). `totalElements = 0`이면 `totalPages = 0`.

### 1.4 오류 응답
```json
{
  "error": {
    "code": "GROUP_CODE_DUPLICATE",
    "message": "이미 등록된 그룹코드입니다.",
    "fieldErrors": [ { "field": "groupCode", "reason": "영문 대문자, 숫자, 밑줄(_)만 20자 이내로 입력할 수 있습니다." } ],
    "details": null,
    "traceId": null
  }
}
```
- `fieldErrors`: `VALIDATION_FAILED`일 때만 배열, 그 외 `null`.
- `details`: 일괄 복원 실패 대상 목록(5.3·5.4). 그 외 `null`.
- `traceId`: 500일 때만 값, 그 외 `null`.

### 1.5 세션·CSRF 토큰 흐름 (프론트·백엔드 경계)
1. 앱 시작(또는 새로고침) 시 프론트는 `GET /api/auth/me`를 호출한다. 서버는 응답 상태(200/401)와 **무관하게** 쿠키 `XSRF-TOKEN`이 없으면 발급한다(`HttpOnly` 아님 — 스크립트가 읽어야 함).
2. 모든 `POST`/`PUT`/`DELETE`(**로그인·로그아웃 포함**)는 쿠키 `XSRF-TOKEN` 값을 헤더 `X-XSRF-TOKEN`에 넣어 보낸다. 누락·불일치 → 403 `AUTH_CSRF_INVALID`.
3. 로그인 성공·로그아웃 시 서버가 세션 ID와 CSRF 토큰을 재발급할 수 있다. 프론트는 토큰을 저장해 두지 말고 **요청할 때마다 쿠키에서 읽는다**.
4. 세션 쿠키는 `HttpOnly`, `SameSite=Lax`, 운영 `Secure`. 무활동 30분 만료(TS-9).

### 1.6 프론트 공통 오류 처리 (ARCHITECTURE 7절)
| 응답 | 프론트 처리 |
|---|---|
| 401 `AUTH_UNAUTHENTICATED` | 앱 시작 시 `GET /api/auth/me`의 401은 안내 없이 SCR-001. 그 외 401은 "세션이 만료되었습니다. 다시 로그인하세요." 안내 후 SCR-001 |
| 401 `AUTH_LOGIN_FAILED` | SCR-001 오류 문구(공통 처리 대상 아님) |
| 403 `AUTH_PASSWORD_CHANGE_REQUIRED` | SCR-002로 이동 |
| 403 `AUTH_CSRF_INVALID` | 오류 `message` 대화상자 |
| 400 `VALIDATION_FAILED` | `fieldErrors`를 해당 입력란 아래 표시 |
| 400 그 외, 404(업무 `*_NOT_FOUND` 및 `API_NOT_FOUND`), 409 | 오류 `message` 대화상자(해당 화면에 별도 처리 정의 시 그에 따름). `API_NOT_FOUND`는 화면별 별도 처리 없이 이 행을 따른다(DEC-044) |
| 405 `METHOD_NOT_ALLOWED`, 406 `NOT_ACCEPTABLE`, 415 `UNSUPPORTED_MEDIA_TYPE` | 오류 `message` 대화상자(DEC-044) |
| 500 | "처리 중 오류가 발생했습니다. (추적번호: {traceId})" |
| 추적번호가 없는 오류 — 네트워크 오류(응답 없음), `error` 본문이 아닌 응답(리버스 프록시 502·503·504 등), 성공 응답 본문 해석 실패 | "처리 중 오류가 발생했습니다." (추적번호 괄호 부분 생략. 문구는 2절 `INTERNAL_ERROR` 메시지와 같음) |

---

## 2. 오류 코드 체계

명명: `{영역}_{내용}`. 영역 — 공통(접두어 없음), `AUTH`, `GROUP`, `DETAIL`, `RESTORE`, `ACCOUNT`. `API_NOT_FOUND`는 **공통 코드**다(`API`는 영역 접두어가 아니라 내용의 일부 — DEC-044).

| 코드 | HTTP | 메시지(화면 표시) | 발생 조건 | 관련 ID |
|---|---|---|---|---|
| VALIDATION_FAILED | 400 | 입력값을 확인하세요. | 형식·필수·길이·허용값 위반 | DEC-003, 004, 022, 043 |
| BAD_REQUEST | 400 | 잘못된 요청입니다. | 해석 불가 본문(JSON 오류, 타입 불일치) | - |
| API_NOT_FOUND | 404 | 요청한 기능을 찾을 수 없습니다. | `/api/**` 하위에 일치하는 API(경로)가 없음. `/api/**`는 SPA `index.html` 포워드 대상이 아니다(ARCHITECTURE 1절) | DEC-044, REVIEW A-2 |
| METHOD_NOT_ALLOWED | 405 | 지원하지 않는 요청 방식입니다. | 경로는 있으나 해당 HTTP 메서드를 지원하지 않음 | DEC-044, REVIEW A-2 |
| NOT_ACCEPTABLE | 406 | 지원하지 않는 응답 형식입니다. | 요청 `Accept` 헤더가 JSON 응답을 허용하지 않음. 이 경우에도 오류 본문은 1.4절 JSON 형식으로 응답한다 | DEC-044, REVIEW A-2 |
| UNSUPPORTED_MEDIA_TYPE | 415 | 지원하지 않는 요청 형식입니다. | 요청 본문을 받는 API에 `Content-Type`이 `application/json`이 아니거나 없음 | DEC-044, REVIEW A-2 |
| INTERNAL_ERROR | 500 | 처리 중 오류가 발생했습니다. | 예기치 못한 오류 | - |
| AUTH_UNAUTHENTICATED | 401 | 로그인이 필요합니다. | 비로그인, 세션 만료, 세션 무효(계정 삭제·다른 관리자의 비밀번호 변경·복구 재지정) | DEC-020, AQ-12 |
| AUTH_LOGIN_FAILED | 401 | 아이디 또는 비밀번호가 올바르지 않습니다. | 로그인 실패(아이디·비밀번호 구분 안 함) | REQ-012 |
| AUTH_PASSWORD_CHANGE_REQUIRED | 403 | 비밀번호를 변경한 후 이용할 수 있습니다. | 변경 필요 상태에서 허용 외 API 호출 | DEC-028, DEC-037 |
| AUTH_CSRF_INVALID | 403 | 요청이 만료되었습니다. 화면을 새로고침하세요. | CSRF 토큰 오류 | - |
| AUTH_CURRENT_PASSWORD_MISMATCH | 400 | 현재 비밀번호가 올바르지 않습니다. | 현재 비밀번호 확인 실패(API-18, API-21 본인) | DEC-028, AQ-08 |
| AUTH_PASSWORD_SAME_AS_CURRENT | 400 | 현재 비밀번호와 다른 비밀번호를 입력하세요. | 새 비밀번호 = 현재(API-18, API-21) | AQ-09 |
| GROUP_NOT_FOUND | 404 | 그룹코드를 찾을 수 없습니다. | 없음 또는 삭제 상태(관리 기능 대상 아님) | DEC-015 |
| GROUP_CODE_DUPLICATE | 409 | 이미 등록된 그룹코드입니다. | 사용 중인 같은 코드값 존재 | DEC-003 |
| DETAIL_NOT_FOUND | 404 | 상세코드를 찾을 수 없습니다. | 없음 또는 삭제 상태 | DEC-015 |
| DETAIL_CODE_DUPLICATE | 409 | 이 그룹에 이미 등록된 상세코드입니다. | 그룹 내 사용 중인 같은 코드값 | DEC-003 |
| DETAIL_GROUP_DELETED | 409 | 그룹코드가 삭제된 상태입니다. 그룹코드를 먼저 복원하세요. | 삭제된 그룹의 상세 복원(API-14) | DEC-025 |
| RESTORE_TARGET_INVALID | 409 | 복원할 수 없는 항목이 있어 복원하지 않았습니다. | 일괄 복원 대상 중 삭제 상태가 아니거나 없는 항목 — `details`에 대상 목록 | DEC-015, AQ-06 |
| ACCOUNT_NOT_FOUND | 404 | 계정을 찾을 수 없습니다. | 대상 계정 없음 | REQ-011 |
| ACCOUNT_ID_DUPLICATE | 409 | 이미 사용 중인 아이디입니다. | 같은 아이디(소문자 변환 후) 존재 | DEC-022 |
| ACCOUNT_DELETE_SELF | 409 | 로그인한 본인 계정은 삭제할 수 없습니다. | | DEC-023 |
| ACCOUNT_DELETE_LAST | 409 | 마지막 계정은 삭제할 수 없습니다. | | DEC-023 |

`VALIDATION_FAILED`와 `BAD_REQUEST` 적용 기준(위 표의 발생 조건 구체화)
| 경우 | 코드 |
|---|---|
| 본문이 JSON이 아니거나 문법 오류, 본문 없음, 본문 필드의 JSON 타입 불일치(예: `sortOrder: "abc"`) | `BAD_REQUEST` |
| 쿼리·경로 변수의 타입 변환 실패, 필수 요청 파라미터·헤더 누락(현재 계약에 필수 쿼리 파라미터는 없음) | `BAD_REQUEST` |
| 페이징 `page`·`size` 위반(숫자 아님 포함) | `VALIDATION_FAILED` — 1.3절 |
| 본문 필드 필수 누락·형식·길이·허용값 위반(`useYn`·`Y/N` 값 포함 — 사유 "Y 또는 N을 입력하세요.") 및 검색 조건 `useYn` 허용값 위반 | `VALIDATION_FAILED` |
- 허용값이 정해진 필드(`useYn` 등)는 허용값 위반이 `BAD_REQUEST`가 되지 않도록 문자열로 받아 검증한다(`fieldErrors`로 입력란 표시가 가능해야 함 — 1.6절).

프레임워크 오류(`API_NOT_FOUND`·`METHOD_NOT_ALLOWED`·`NOT_ACCEPTABLE`·`UNSUPPORTED_MEDIA_TYPE`) 공통 (DEC-044)
- `/api/**` 요청에만 적용하며, Spring 기본 오류 형식(`application/problem+json` 등)이 아닌 1.4절 `error` 형식으로 응답한다. `fieldErrors`·`details`·`traceId`는 `null`.
- 인증·CSRF·비밀번호 변경 필요 검사(1.1·1.5절, ARCHITECTURE 5.1)는 기존 필터 순서대로 먼저 적용된다. 예: 비로그인 상태의 없는 경로 요청은 401 `AUTH_UNAUTHENTICATED`.

검증 사유(`fieldErrors.reason`) 표준 문구
| 대상 | 문구 |
|---|---|
| 코드값 형식 | 영문 대문자, 숫자, 밑줄(_)만 20자 이내로 입력할 수 있습니다. |
| 필수 | 필수 입력 항목입니다. |
| 길이 | {n}자 이내로 입력하세요. |
| 정렬순서 | 0~9999 사이의 숫자를 입력하세요. |
| 사용여부 | Y 또는 N을 입력하세요. |
| 아이디 | 영문과 숫자 4~20자로 입력하세요. |
| 비밀번호 | 영문과 숫자를 포함하여 8~64자로 입력하세요. (영문·숫자·특수문자만 사용할 수 있습니다) |
| 페이지 | 허용되지 않은 값입니다. |
| 일괄 복원 건수 | 1~100건을 선택하세요. |

- 비밀번호 사유는 규칙(ARCHITECTURE 5.6 — 8~64자, 영문·숫자 각 1자 이상, 허용 문자 ASCII 0x21~0x7E·공백 불허, DEC-022·DEC-036·DEC-043) 중 **어느 것을 위반해도 같은 문구 1개**다. 빈 값은 "필수" 문구. 대상: API-18 `newPassword`, API-20 `password`, API-21 `newPassword`. 로그인(API-15)에는 적용하지 않는다. 비밀번호는 앞뒤 공백을 제거하지 않으므로(1.1절 정규화 대상 아님) 공백이 포함되면 규칙 위반이다.

---

## 3. 그룹코드 API (REQ-001-1, REQ-002-1, REQ-003-1, REQ-004-1, REQ-006, REQ-007, REQ-008)

### 공통 객체 `CodeGroup`
| 필드 | 타입 | 설명 |
|---|---|---|
| groupCode | string | 그룹코드 |
| groupName | string | 그룹코드명 |
| description | string \| null | 설명 |
| useYn | "Y" \| "N" | 사용여부 |
| sortOrder | number | 정렬순서 |
| remark | string \| null | 비고 |
| detailCount | number | **삭제되지 않은**(`del_yn='N'`) 상세코드 수. **사용여부(`useYn`) Y·N 모두 포함** — 목록 표시·삭제 확인 문구용. 그룹 삭제 시 함께 삭제되는 건수(3.5절 `cascadedDetailCount`)와 같은 기준 |
| createdBy, createdAt, updatedBy, updatedAt | string | 감사정보(REQ-008) |

### 3.1 그룹코드 목록 조회 — `GET /api/groups` (API-01)
REQ-002-1, REQ-007, DEC-009, DEC-016, DEC-027, AQ-13, AQ-14
| 쿼리 | 타입 | 필수 | 설명 |
|---|---|---|---|
| groupCode | string | N | 그룹코드 **부분 일치**(대문자 변환 후) |
| groupName | string | N | 그룹코드명 부분 일치 |
| detailName | string | N | 상세코드명 부분 일치. **삭제되지 않은**(`del_yn='N'`, 사용여부 Y·N 모두) 상세코드 중 일치하는 것이 있는 그룹만 반환(DEC-027, DEC-015). `useYn` 조건은 그룹에만 적용되며 상세의 사용여부로 거르지 않는다(AQ-14) |
| useYn | "Y" \| "N" | N | 그룹 사용여부. **생략 시 전체**. 상세 목록에는 적용하지 않음 |
| page, size | number | N | 1.3절 |
- 빈 문자열 조건은 조건 없음으로 처리. 조건은 AND 결합. 부분 일치 비교: 코드값은 대문자 변환 후 비교, 코드명(그룹코드명·상세코드명)은 영문 대소문자를 구분하지 않고 비교(PostgreSQL `ILIKE`). 모든 텍스트 조건에서 `%`·`_`는 와일드카드가 아니라 문자 그대로 검색되도록 이스케이프한다(코드값의 밑줄 검색 포함). API-11·12의 텍스트 조건도 같다.
- 삭제된 그룹은 반환하지 않는다(DEC-015).
- 정렬: `sortOrder` 오름차순 → `groupCode` 오름차순(DEC-009).
- 응답 200: `data` = 페이지 객체, `items`는 `CodeGroup[]`.

### 3.2 그룹코드 단건 조회 — `GET /api/groups/{groupCode}` (API-02)
- 응답 200: `CodeGroup`. 없거나 삭제 상태 → 404 `GROUP_NOT_FOUND`.

### 3.3 그룹코드 등록 — `POST /api/groups` (API-03)
REQ-001-1, DEC-003, DEC-004, DEC-013, DEC-024, DEC-025
요청
| 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| groupCode | string | Y | `^[A-Z0-9_]{1,20}$`(대문자 변환 후) |
| groupName | string | Y | 1~100자, 공백만 불가 |
| description | string \| null | N | 500자 이내 |
| useYn | "Y" \| "N" | Y | |
| sortOrder | number \| null | N | 0~9999 정수, 생략·null이면 0 (AQ-15) |
| remark | string \| null | N | 500자 이내 |

응답
| 경우 | HTTP | data | message |
|---|---|---|---|
| 신규 등록 | 201 | `{ "group": CodeGroup, "restored": false, "restoredDetailCount": 0 }` | "등록되었습니다." |
| 삭제된 같은 코드값 존재 → 복원(입력값 덮어쓰기) | 200 | `{ "group": CodeGroup, "restored": true, "restoredDetailCount": n }` | "삭제되었던 그룹코드 {코드}를 입력한 내용으로 복원했습니다. 함께 삭제되었던 상세코드 {n}건도 복원했습니다."(n=0이면 뒷문장 생략) |
| 사용 중인 같은 코드값 존재 | 409 | `GROUP_CODE_DUPLICATE` | |
- 복원 시 등록자·등록일시 유지, 수정자·수정일시 갱신(DEC-024). 함께 삭제된(`G`) 하위만 복원(DEC-025).

### 3.4 그룹코드 수정 — `PUT /api/groups/{groupCode}` (API-04)
REQ-003-1, DEC-006, DEC-008
- 요청: `groupName`, `description`, `useYn`, `sortOrder`, `remark`(3.3절 규칙). **`groupCode` 필드 없음**(수정 불가 — 본문에 있으면 무시). 전체 덮어쓰기(마지막 저장 우선).
- 응답 200: `CodeGroup`, message "수정되었습니다.". 없거나 삭제 상태 → 404 `GROUP_NOT_FOUND`.

### 3.5 그룹코드 삭제 — `DELETE /api/groups/{groupCode}` (API-05)
REQ-004-1, DEC-005, DEC-014, AQ-17
- 논리 삭제 + 사용 중 하위 상세코드 연동 삭제(1 트랜잭션). 삭제자·삭제일시 기록.
- 응답 200: `{ "groupCode": "…", "cascadedDetailCount": n }`, message "삭제되었습니다. (상세코드 {n}건 함께 삭제)"(n=0이면 "삭제되었습니다."). 없거나 이미 삭제 → 404 `GROUP_NOT_FOUND`.

---

## 4. 상세코드 API (REQ-001-2, REQ-002-2, REQ-003-2, REQ-004-2, REQ-006, REQ-008)

### 공통 객체 `CodeDetail`
| 필드 | 타입 | 설명 |
|---|---|---|
| groupCode | string | 소속 그룹코드 |
| detailCode | string | 상세코드 |
| detailName | string | 상세코드명 |
| description, useYn, sortOrder, remark | | 그룹과 동일 |
| createdBy, createdAt, updatedBy, updatedAt | string | 감사정보 |

### 4.1 상세코드 목록 조회 — `GET /api/groups/{groupCode}/details` (API-06)
REQ-002-2, DEC-009, AQ-14, AQ-21
- 그룹 단위 **전체 조회(페이징 없음)**. 삭제된 상세 제외. **사용·미사용 모두 반환**(AQ-14). 쿼리 파라미터 없음.
- 정렬: `sortOrder` → `detailCode`.
- 상세코드명 검색어 일치 행 강조(AQ-21)는 **프론트가** 그룹 목록 검색 조건 `detailName`으로 판정한다(서버 필드 없음, 부분 일치·대소문자 구분 없음).
- 응답 200: `{ "data": { "items": CodeDetail[] } }`. 그룹이 없거나 삭제 → 404 `GROUP_NOT_FOUND`.

### 4.2 상세코드 단건 조회 — `GET /api/groups/{groupCode}/details/{detailCode}` (API-07)
- 응답 200: `CodeDetail`. 404 `GROUP_NOT_FOUND` / `DETAIL_NOT_FOUND`.

### 4.3 상세코드 등록 — `POST /api/groups/{groupCode}/details` (API-08)
REQ-001-2, DEC-013, DEC-024, DEC-025
- 요청: `detailCode`(필수, 형식 규칙), `detailName`(필수, 1~100자), `description`, `useYn`(필수), `sortOrder`, `remark` — 규칙은 3.3절과 동일.
- 응답:
  - 201 신규 `{ "detail": CodeDetail, "restored": false }`, "등록되었습니다."
  - 200 복원 `{ "detail": CodeDetail, "restored": true }`, "삭제되었던 상세코드 {코드}를 입력한 내용으로 복원했습니다."
  - 409 `DETAIL_CODE_DUPLICATE`
  - 404 `GROUP_NOT_FOUND`(그룹 없음 또는 삭제 상태 — 삭제된 그룹의 상세 재등록 복원 불가, DEC-025)

### 4.4 상세코드 수정 — `PUT /api/groups/{groupCode}/details/{detailCode}` (API-09)
REQ-003-2 — 요청 필드는 `detailCode` 제외(3.4절과 같은 규칙). 응답 200 `CodeDetail`, "수정되었습니다.". 404 `GROUP_NOT_FOUND` / `DETAIL_NOT_FOUND`.

### 4.5 상세코드 삭제 — `DELETE /api/groups/{groupCode}/details/{detailCode}` (API-10)
REQ-004-2 — 개별 논리 삭제(`del_type=S`), 삭제자·삭제일시 기록. 응답 200 `{ "groupCode", "detailCode" }`, "삭제되었습니다.". 404.

---

## 5. 삭제 코드 조회·복원 API (REQ-013, DEC-015, DEC-025, DEC-035 SC-2, AQ-06, AQ-17)

### 공통 객체 `DeletedGroup`
| 필드 | 타입 | 설명 |
|---|---|---|
| groupCode, groupName | string | |
| useYn | "Y" \| "N" | |
| deletedAt, deletedBy | string | 삭제일시·삭제자 |
| cascadedDetailCount | number | 복원 시 함께 복원될 상세코드 수(`del_type=G`) |

### 공통 객체 `DeletedDetail`
| 필드 | 타입 | 설명 |
|---|---|---|
| groupCode, groupName | string | 소속 그룹 |
| groupDeleted | boolean | 소속 그룹 삭제 여부(true면 단독 복원 불가 — 화면에서 선택 비활성) |
| detailCode, detailName | string | |
| useYn | "Y" \| "N" | |
| deleteType | "S" \| "G" | S: 개별 삭제, G: 그룹 삭제 시 함께 삭제 |
| deletedAt, deletedBy | string | |

### 5.1 삭제된 그룹코드 목록 — `GET /api/deleted-codes/groups` (API-11)
- 쿼리: `groupCode`(부분 일치), `groupName`(부분 일치), `page`, `size`(1.3절, 화면은 20 사용).
- 정렬: `deletedAt` 내림차순 → `groupCode`.
- 응답 200: 페이지 객체(`items`: `DeletedGroup[]`).

### 5.2 삭제된 상세코드 목록 — `GET /api/deleted-codes/details` (API-12)
- 쿼리: `groupCode`, `detailCode`, `detailName`(각 부분 일치), `page`, `size`.
- 소속 그룹이 삭제된 상세(그룹 연동 삭제 포함)도 반환하되 `groupDeleted: true`로 표시.
- 정렬: `deletedAt` 내림차순 → `groupCode` → `detailCode`.

### 5.3 그룹코드 복원(일괄) — `POST /api/deleted-codes/groups/restore` (API-13)
- 요청: `{ "groupCodes": ["A_GROUP", "B_GROUP"] }` (1~100건, 중복은 1건으로 처리. 범위 밖이면 400 `VALIDATION_FAILED`)
- 처리: 1 트랜잭션. 각 그룹 복원 + 함께 삭제된(`G`) 하위만 복원(DEC-025). 수정자·수정일시 갱신, 삭제 정보 초기화(AQ-20).
- 응답 200: `{ "restoredGroupCount": 2, "restoredDetailCount": 7 }`, message "그룹코드 {n}건을 복원했습니다. (상세코드 {m}건 함께 복원)"(m=0이면 괄호 생략)
- 실패(**AQ-06 (A) 전체 성공 또는 전체 취소**): 대상 중 하나라도 삭제 상태가 아니거나 없으면 전체 미복원, 409 `RESTORE_TARGET_INVALID`, `details: [{ "groupCode": "…", "reason": "이미 복원되었거나 존재하지 않습니다." }]`.

### 5.4 상세코드 복원(일괄) — `POST /api/deleted-codes/details/restore` (API-14)
- 요청: `{ "items": [ { "groupCode": "A_GROUP", "detailCode": "D01" } ] }` (1~100건, 중복은 1건으로 처리)
- 처리: 1 트랜잭션, 전체 성공 또는 전체 취소(AQ-06 (A)).
  - 소속 그룹이 삭제 상태인 항목이 하나라도 있으면 409 `DETAIL_GROUP_DELETED`, `details: [{ "groupCode", "detailCode", "reason": "그룹코드가 삭제된 상태입니다." }]`.
  - 그 외 무효 대상(삭제 상태 아님·없음)이 있으면 409 `RESTORE_TARGET_INVALID`, `details: [{ "groupCode", "detailCode", "reason": "이미 복원되었거나 존재하지 않습니다." }]`.
  - 두 경우가 섞이면 `DETAIL_GROUP_DELETED`를 우선 반환하고 `details`에는 두 종류 모두 포함한다.
- 응답 200: `{ "restoredDetailCount": n }`, "상세코드 {n}건을 복원했습니다."
- 단건 복원은 1건 목록으로 호출한다.

---

## 6. 인증 API (REQ-012, DEC-020, DEC-028, DEC-037)

### 6.1 로그인 — `POST /api/auth/login` (API-15)
- 요청: `{ "loginId": "…", "password": "…" }`. 형식 규칙(아이디 형식, 비밀번호 규칙) 검증은 하지 않는다.
- **빈 값 처리(DEC-045)**: 아이디·비밀번호 **중 하나라도 빈 값이면** 400 `VALIDATION_FAILED`. `fieldErrors`에는 **빈 필드만** 넣고 사유는 "필수 입력 항목입니다."(2절 "필수" 표준 문구)다. 둘 다 비면 2건.
  | 필드 | 빈 값으로 보는 경우 | 빈 값이 아닌 경우의 처리 |
  |---|---|---|
  | `loginId` | 필드 누락·`null`, 또는 **정규화(앞뒤 공백 제거·소문자 변환, 1.1절) 후** 빈 문자열(공백뿐인 값 포함) | 계정 조회·비교 |
  | `password` | 필드 누락·`null`, 또는 `""`만. **정규화하지 않는다** | 공백뿐인 값(`" "` 등)은 빈 값이 아니다 → 해시 비교 → 불일치 시 401 `AUTH_LOGIN_FAILED` |
  - 빈 값 판정은 계정 조회 전에 요청 값만으로 하므로 400 여부·내용은 계정 존재 여부와 무관하다(계정 존재 여부를 드러내지 않음). 빈 값이 아닌 모든 실패는 아이디·비밀번호 구분 없이 401 `AUTH_LOGIN_FAILED`.
  - 필드의 JSON 타입 불일치(예: `"loginId": 123`)·본문 해석 불가는 2절 기준대로 400 `BAD_REQUEST`.
  - 화면(SCR-001)은 빈 입력을 먼저 막으므로 화면 동작 변화는 없다(SCREEN_DESIGN 5절).
- 아이디는 소문자로 변환하여 비교(AQ-10 (A)).
- 응답 200: `{ "loginId": "admin", "passwordChangeRequired": true }` — 세션 쿠키 발급(세션 ID 재발급), CSRF 토큰 재발급 가능(1.5절).
- 401 `AUTH_LOGIN_FAILED`.
- 이미 로그인 상태에서 호출하면 기존 세션을 버리고 새로 로그인한다.

### 6.2 로그아웃 — `POST /api/auth/logout` (API-16)
- 세션 무효화. 응답 204(비로그인 상태에서도 204). 화면 문구 없음(SCR-001 이동).

### 6.3 로그인 사용자 조회 — `GET /api/auth/me` (API-17)
- 응답 200: `{ "loginId": "…", "passwordChangeRequired": false }`. 비로그인 401 `AUTH_UNAUTHENTICATED`.
- 화면 새로고침 시 로그인 상태 복원 및 CSRF 토큰 쿠키 발급 계기(1.5절).

### 6.4 본인 비밀번호 변경(강제 변경 화면) — `PUT /api/auth/password` (API-18)
DEC-028 ②③, DEC-037, AQ-09
- 요청: `{ "currentPassword": "…", "newPassword": "…" }` (새 비밀번호 확인 입력은 화면에서만 비교)
- 처리: 현재 비밀번호 확인 → 규칙 검증 → 현재와 동일 불허 → 저장. `passwordChangeRequired = false`(본인 변경), 본인 세션 유지·다른 세션 무효(ARCHITECTURE 5.5).
- 응답 200: `{ "loginId", "passwordChangeRequired": false }`, message "비밀번호가 변경되었습니다."
- 400 `AUTH_CURRENT_PASSWORD_MISMATCH`, `VALIDATION_FAILED`(DEC-022·DEC-043 규칙 — 2절 비밀번호 사유), `AUTH_PASSWORD_SAME_AS_CURRENT`.
- 변경 필요 상태가 아니어도 호출 가능(본인 변경).

---

## 7. 계정 관리 API (REQ-011, DEC-012, DEC-021~023, DEC-029, DEC-030, DEC-036, DEC-037)

### 공통 객체 `Account`
| 필드 | 타입 | 설명 |
|---|---|---|
| loginId | string | 아이디(소문자) |
| self | boolean | 로그인한 본인 계정 여부(화면에서 삭제 버튼 비활성화용) |
| passwordChangeRequired | boolean | 비밀번호 변경 필요 상태(화면 표시 항목 아님) |
| createdBy, createdAt, updatedBy, updatedAt | string | `#SYSTEM` 가능(1.1절) |
- 비밀번호·해시는 어떤 응답에도 포함하지 않는다.

### 7.1 계정 목록 — `GET /api/accounts` (API-19)
- 쿼리 없음, 페이징 없음(AS-07 규모). 정렬: `loginId` 오름차순.
- 응답 200: `data` = `{ "items": Account[] }` — 전체 본문은 `{ "data": { "items": [ ... ] } }`(1.2절 공통 형식, 4.1절 API-06과 같은 형태)

### 7.2 계정 등록 — `POST /api/accounts` (API-20)
DEC-012, DEC-021, DEC-022, **DEC-037**
- 요청: `{ "loginId": "…", "password": "…" }` (아이디·비밀번호만, DEC-012. 비밀번호 확인 입력은 화면에서만 비교)
- 응답 201: `Account`, message "계정이 등록되었습니다." / 409 `ACCOUNT_ID_DUPLICATE` / 400 `VALIDATION_FAILED`
- 등록 계정은 **`passwordChangeRequired = true`** — 다음(첫) 로그인 시 변경 강제(Q34 (B), DEC-037). 등록자·수정자 = 로그인 관리자.

### 7.3 계정 비밀번호 변경 — `PUT /api/accounts/{loginId}/password` (API-21)
DEC-023, DEC-029, AQ-08, AQ-09, AQ-12, **DEC-037**
- 요청: `{ "newPassword": "…", "currentPassword": "…" }`
  - `currentPassword`: **대상이 로그인한 본인 계정일 때만 필수**(AQ-08 (A)). 다른 계정이면 무시.
- 처리·응답 200: `Account`, message "비밀번호가 변경되었습니다."
  | 대상 | `passwordChangeRequired` | 기존 세션 | 근거 |
  |---|---|---|---|
  | 로그인 본인 | `false`(본인 변경 — 강제 제외) | 본인 현재 세션 유지, 다른 세션 무효 | DEC-037, ARCHITECTURE 5.5 |
  | 다른 계정 | **`true`**(다음 로그인 시 변경 강제) | 대상 계정의 기존 세션 **즉시 무효**(다음 요청 401) | DEC-037, AQ-12 (A) |
- 404 `ACCOUNT_NOT_FOUND`, 400 `VALIDATION_FAILED` / `AUTH_CURRENT_PASSWORD_MISMATCH`(본인) / `AUTH_PASSWORD_SAME_AS_CURRENT`(AQ-09 (A), 본인·타인 모두 — 대상 계정의 현재 비밀번호와 비교).

### 7.4 계정 삭제 — `DELETE /api/accounts/{loginId}` (API-22)
DEC-023, DEC-030, AQ-11, AQ-12
- **물리 삭제**(AQ-11 (A)) — 같은 아이디 재등록 가능. 삭제된 계정의 기존 세션은 다음 요청부터 401(AQ-12 (A)).
- 응답 204. 404 `ACCOUNT_NOT_FOUND` / 409 `ACCOUNT_DELETE_SELF` / `ACCOUNT_DELETE_LAST`(검사 순서 ARCHITECTURE 6.7).

---

## 8. API 목록 요약
| No | 메서드 | 경로 | 기능 | REQ | 화면 |
|---|---|---|---|---|---|
| API-01 | GET | /api/groups | 그룹 목록(검색·페이징) | REQ-002-1, 007 | SCR-003 |
| API-02 | GET | /api/groups/{groupCode} | 그룹 단건 | REQ-002-1 | SCR-003-P1 |
| API-03 | POST | /api/groups | 그룹 등록(재등록 복원) | REQ-001-1 | SCR-003-P1 |
| API-04 | PUT | /api/groups/{groupCode} | 그룹 수정 | REQ-003-1 | SCR-003-P1 |
| API-05 | DELETE | /api/groups/{groupCode} | 그룹 삭제(연동 삭제) | REQ-004-1 | SCR-003 |
| API-06 | GET | /api/groups/{groupCode}/details | 상세 목록 | REQ-002-2 | SCR-003 |
| API-07 | GET | /api/groups/{groupCode}/details/{detailCode} | 상세 단건 | REQ-002-2 | SCR-003-P2 |
| API-08 | POST | /api/groups/{groupCode}/details | 상세 등록(재등록 복원) | REQ-001-2 | SCR-003-P2 |
| API-09 | PUT | /api/groups/{groupCode}/details/{detailCode} | 상세 수정 | REQ-003-2 | SCR-003-P2 |
| API-10 | DELETE | /api/groups/{groupCode}/details/{detailCode} | 상세 삭제 | REQ-004-2 | SCR-003 |
| API-11 | GET | /api/deleted-codes/groups | 삭제 그룹 목록 | REQ-013 | SCR-004 |
| API-12 | GET | /api/deleted-codes/details | 삭제 상세 목록 | REQ-013 | SCR-004 |
| API-13 | POST | /api/deleted-codes/groups/restore | 그룹 일괄 복원 | REQ-013 | SCR-004 |
| API-14 | POST | /api/deleted-codes/details/restore | 상세 일괄 복원 | REQ-013 | SCR-004 |
| API-15 | POST | /api/auth/login | 로그인 | REQ-012 | SCR-001 |
| API-16 | POST | /api/auth/logout | 로그아웃 | REQ-012 | 공통 헤더, SCR-002 |
| API-17 | GET | /api/auth/me | 로그인 사용자 | REQ-012 | 앱 시작 |
| API-18 | PUT | /api/auth/password | 본인 비밀번호 변경(강제 변경) | REQ-012 | SCR-002 |
| API-19 | GET | /api/accounts | 계정 목록 | REQ-011 | SCR-005 |
| API-20 | POST | /api/accounts | 계정 등록 | REQ-011 | SCR-005-P1 |
| API-21 | PUT | /api/accounts/{loginId}/password | 계정 비밀번호 변경 | REQ-011 | SCR-005-P2 |
| API-22 | DELETE | /api/accounts/{loginId} | 계정 삭제 | REQ-011 | SCR-005 |
| (없음) | - | - | 복구 기동 옵션(서버 실행 인자) | REQ-014 | 없음(ARCHITECTURE 5.7) |

## 9. 확정 조건 해소 결과
| 조건 | 결정 | 반영 |
|---|---|---|
| Q12(단건/다건 저장) | (A) 단건 — DEC-036 (AQ-02) | API-03~05, 08~10 단건 유지 |
| Q34 | (B) — DEC-037 (CR-001) | API-20 `true`, API-21 타 계정 `true`·본인 `false`(7.2·7.3) |
| AQ-06 | (A) 전체 성공/전체 취소 — DEC-036 | API-13·14 응답 형식(5.3·5.4) |
| AQ-08·09·10·11·12 | 모두 (A) — DEC-036 | API-15·18·21·22(6절·7절) |
| AQ-13·14 | (A) 부분 일치 / 그룹 목록에만·기본 전체 — DEC-036 | API-01(3.1), API-06(4.1) |
| AQ-17 | (A) 기록·표시 — DEC-036 | API-11·12 `deletedAt`, `deletedBy` |
| AQ-21 | (A) 전체 + 일치 행 강조 — DEC-036 | API-06 변경 없음, 프론트 판정(4.1) |

- 남은 확정 조건 없음.

## 10. 프론트·백엔드 경계 점검표 (2026-12-10 AA 점검)
| 화면 기능 | 필요한 계약 | 정의 위치 |
|---|---|---|
| 앱 시작·새로고침 시 로그인 상태 복원, CSRF 토큰 확보 | API-17 + 1.5절 | 1.5, 6.3 |
| 로그인·강제 변경 분기 | API-15 `passwordChangeRequired` | 6.1 |
| 변경 필요 상태 차단 | 403 `AUTH_PASSWORD_CHANGE_REQUIRED` | 1.1, 2 |
| 세션 만료·무효 안내 | 401 `AUTH_UNAUTHENTICATED`, 1.6절 처리 | 1.6 |
| 그룹 목록 검색·페이징·상세 수 표시 | API-01, `detailCount` | 3.1 |
| 그룹 삭제 확인 문구의 하위 건수 | `CodeGroup.detailCount` | 3 |
| 재등록 복원 안내 대화상자 | API-03/08 `restored`, `message` | 3.3, 4.3 |
| 상세 목록 일치 행 강조 | 프론트 판정(검색 조건 `detailName`) | 4.1 |
| 수정 모달 감사정보 표시 | `createdBy/At`, `updatedBy/At` | 3, 4 |
| 삭제 코드 팝업 선택 불가 표시 | `DeletedDetail.groupDeleted`, `deleteType` | 5 |
| 그룹 복원 확인 문구의 함께 복원될 건수 | `DeletedGroup.cascadedDetailCount` | 5 |
| 일괄 복원 실패 대상 표시 | `error.details` | 5.3, 5.4 |
| 계정 목록 본인 표시·삭제 비활성 | `Account.self`, 목록 건수 | 7 |
| 본인 비밀번호 변경 시 현재 비밀번호 입력 | API-21 `currentPassword`(본인만) | 7.3 |
| 등록자 `#SYSTEM` 표시 | 1.1절 시스템 처리 값 | 1.1 |
| 204 응답의 화면 문구 | SCREEN_DESIGN 고정 문구 | 1.2 |
| 없는 API·메서드·형식 오류 표시(DEC-044) | `API_NOT_FOUND`·`METHOD_NOT_ALLOWED`·`NOT_ACCEPTABLE`·`UNSUPPORTED_MEDIA_TYPE` | 1.6, 2 |
- 점검 결과: 승인 화면안(SCREEN_DESIGN)의 모든 데이터·동작이 위 계약으로 충족된다. 이번 확정에서 추가한 계약(1.3 페이징 오류, 1.5 CSRF 흐름, 1.6 공통 처리, 5.4 오류 우선순위, 문자열 정규화)은 승인된 동작을 구체화한 것이며 사용자에게 보이는 새 기능은 없다.

## 변경 이력
| 일자 | 내용 | 작성 | 승인 |
|---|---|---|---|
| 2026-12-10 | 최초 작성(안) | AA | - |
| 2026-12-10 | 승인 확정 반영: 문서 상태 "승인", 기준 v1.1, 단건 저장 확정, 7.2·7.3 Q34 (B) 반영(`passwordChangeRequired`), AQ-06·08~14·17·21 확정 표기, 9절 확정 조건 해소. 경계 점검 결과 보완: 1.1 아이디·문자열 정규화·`#SYSTEM`, 1.3 페이징 오류 처리, 1.5 세션·CSRF 흐름, 1.6 프론트 공통 오류 처리, 5.3·5.4 중복·오류 우선순위, API별 화면 매핑, 10절 경계 점검표. REQ-014는 API 없음 명시 | AA | DEC-036, DEC-037, DEC-039 |
| 2026-12-11 | **명확화(계약 변경 없음, TASK-003·004·012 개발자 질의)**: 7.1 API-19 응답의 `data` 포장 명시(1.2절 공통 형식 적용), 1.3 `page`·`size` 숫자 아님도 `VALIDATION_FAILED`, 2절 `VALIDATION_FAILED`/`BAD_REQUEST` 적용 기준 표 추가(기존 발생 조건 구체화), 1.6 추적번호 없는 오류(네트워크·비표준 응답) 문구 = `INTERNAL_ERROR` 메시지에서 추적번호 생략. 비밀번호 72바이트 문제·프레임워크 오류(404·405·406·415) 코드는 PM 결정 대기로 미반영(→ **해소**: 아래 DEC-043·DEC-044 반영 행) | AA | 명확화(설계서 기존 규정 근거) |
| 2026-12-11 | **DEC-043·DEC-044 반영(REVIEW A-1·A-2 해소)**: 2절 비밀번호 검증 사유 문구 변경("영문과 숫자를 포함하여 8~64자로 입력하세요. (영문·숫자·특수문자만 사용할 수 있습니다)") 및 적용 대상·공백 처리 주석, `VALIDATION_FAILED` 관련 ID에 DEC-043. 2절 공통 오류 코드 4개 추가(`API_NOT_FOUND` 404, `METHOD_NOT_ALLOWED` 405, `NOT_ACCEPTABLE` 406, `UNSUPPORTED_MEDIA_TYPE` 415)와 프레임워크 오류 공통 규칙. 1.6 405·406·415 → 오류 `message` 대화상자 행 추가, 404 `API_NOT_FOUND`는 기존 "400 그 외, 404, 409" 행 적용으로 확정. 6.4 규칙 근거 표기, 10절 점검표 1행 추가 | AA | DEC-043, DEC-044 |
| 2026-12-11 | **DEC-045 반영(REVIEW A-5 해소)**: 6.1 API-15 빈 값 처리 "둘 다 빈 값이면 400" → **아이디·비밀번호 중 하나라도 빈 값이면 400 `VALIDATION_FAILED`**(빈 필드만 `fieldErrors`, 사유 "필수 입력 항목입니다."). 빈 값 판정 표(아이디 = 누락·null·정규화 후 빈 값, 비밀번호 = 누락·null·`""`만, 공백뿐 비밀번호 → 401), 계정 존재 여부 비노출, 타입 불일치는 `BAD_REQUEST` 명시 | AA | DEC-045 |
| 2026-12-11 | **명확화(계약 변경 없음, TASK-014 개발자2 확인 요청)**: 1.1 용어 "사용 중" = 삭제되지 않은 상태(`del_yn='N'`)이며 사용여부(`useYn`)와 무관함을 정의. 3절 `CodeGroup.detailCount`, 3.1 `detailName` 검색 대상을 "삭제되지 않은 상세(사용여부 Y·N 모두)"로 표현 정리. 근거: ARCHITECTURE 6.2 상태 정의, DB_DESIGN 3.2 상세코드명 검색 조건(`d.del_yn = 'N'`만), AQ-14, SCREEN_DESIGN 7.2·7.3 | AA | 명확화(설계서 기존 규정 근거) |
