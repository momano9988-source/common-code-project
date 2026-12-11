# 아키텍처 설계서 (ARCHITECTURE)

| 항목 | 내용 |
|---|---|
| 문서 상태 | **승인** — DEC-036(AQ 결정)·DEC-037(Q34 (B), CR-001)·DEC-039(설계 게이트). REQ-014 상세 설계(5.7절)는 DEC-038(CR-002)이 AA에 위임한 범위로 작성 |
| 작성 | AA, 2026-12-10 |
| 기준 | 요구사항 기준선 **v1.1** (DEC-039), TECH_STACK.md(승인, DEC-033) |
| 관련 문서 | TECH_STACK.md, DB_DESIGN.md, API_SPEC.md, SCREEN_DESIGN.md |

- 이 문서는 승인된 결정(DEC-033~DEC-039)을 반영한 확정본이다. 결정 내용과 다르게 구현하려면 AA 검토와 PM 승인을 거친다.
- 미결 항목: **AQ-22(운영 로그 보존 기간)** 1건 — 8.3절. 개발 착수를 막지 않는다(설정값 하나로 반영).

---

## 1. 시스템 구성 (REQ-005, REQ-012, AS-04, AS-05)

```
[관리자 브라우저 (Chrome/Edge 최신)]
        |  HTTPS (AS-06)
        v
[(선택) 고객 리버스 프록시 / TLS 종료]
        |
        v
+--------------------------------------------------+
| 애플리케이션 서버 (단일 JAR, Java 25)              |
|  - 정적 리소스: React 빌드 결과 (/, /assets/*)      |
|  - REST API: /api/**                              |
|  - Spring Security (세션 인증, CSRF)               |
|  - 세션: 서버 메모리                               |
|  - (별도 실행) 복구용 기동 모드: 웹 서버 없이 실행·종료 (5.7) |
+--------------------------------------------------+
        |  JDBC (커넥션 풀)
        v
[PostgreSQL 18]  code_group / code_detail / account / flyway_schema_history
```

- 배포본 1개(JAR)로 화면과 API를 같은 출처에서 제공한다 → CORS 설정 불필요(AS-05).
- 개발 시에는 Vite 개발 서버(프론트)와 Spring Boot(백엔드)를 따로 띄우고, Vite 프록시로 `/api`를 백엔드에 전달한다.
- SPA 라우팅: `/api/**`와 정적 파일 이외의 경로는 `index.html`로 포워드한다(새로고침 시 404 방지).
- 1차 범위는 관리 화면과 그에 필요한 API, 그리고 설치 담당자용 복구 기동 모드(REQ-014)다. 타 시스템용 조회 API(REQ-010)·권한 등급(REQ-009)은 설계 범위 밖(DEC-011, H-10).
- 캐시 미적용(DEC-036 AQ-04), 단건 저장(AQ-02), 엑셀 미포함(AQ-03). "캐시 미적용"의 대상은 아래 캐시 정책 표의 ① 데이터 캐시다.
- **캐시 정책** (AQ-04, DEC-047) — 서버의 데이터 캐시와 브라우저의 정적 파일 HTTP 캐시는 별개다.
  | 구분 | 대상 | 정책 | 근거 |
  |---|---|---|---|
  | ① 데이터 캐시 | 공통코드 조회 결과 등 서버 애플리케이션 캐시(Spring Cache 등) | **미적용**. 모든 조회는 DB를 직접 조회한다 | Q14 (A) — DEC-036 AQ-04 |
  | ② 정적 파일 브라우저 캐시 — 장기 | `/assets/**` (Vite 빌드 결과, **파일명에 내용 해시 포함**) | 응답 헤더 `Cache-Control: max-age=31536000, immutable`. 내용이 바뀌면 파일명이 바뀌므로 오래된 파일이 쓰이지 않는다 | DEC-047 |
  | ③ 브라우저 캐시 금지 | `index.html`, `/`, SPA 경로(`/login`, `/codes` 등 `index.html`로 포워드되는 주소), 해시 없는 루트 파일(`favicon` 등 빌드 결과 루트의 파일), `/api/**` | **Spring Security 기본 캐시 제어 헤더 유지**(`Cache-Control: no-cache, no-store, max-age=0, must-revalidate` 등). `index.html`이 항상 새로 받아져 배포 후 새 `/assets/**` 파일을 참조한다. API 응답(공통코드 데이터 포함)은 캐시되지 않는다 | DEC-047, AQ-04 |
  - ②는 Spring Security 기본 헤더를 `/assets/**`에 한해서만 덮어쓴다. 구현 방식(정적 리소스 핸들러 설정 등)은 개발자 판단이며, ②·③ 응답 헤더는 **TASK-018에서 JAR 기동 상태로 실측**한다(`/`·`/codes`·`/index.html`·`/assets/*`·`/api/**`).
  - ②는 사용자 기능·요구사항·기술 스택 변경이 아니며 ①(AQ-04)의 변경도 아니다(DECISION_LOG (*43)).
  - 프론트 TanStack Query의 화면 내 조회 상태 보관(TECH_STACK 5절)은 ①·②에 해당하지 않는다(브라우저 메모리의 화면 상태, 변경 후 재조회).

---

## 2. 레이어 구조

### 2.1 백엔드
| 레이어 | 책임 | 금지 사항 |
|---|---|---|
| Controller (`web`) | URL 매핑, 요청 DTO 바인딩·형식 검증(@Valid), 응답 DTO 변환, HTTP 상태 결정 | 업무 규칙 판단, 리포지토리 직접 호출 |
| Service (`service`) | 업무 규칙(중복·복원 판정, 연쇄 삭제, 삭제 제한), **트랜잭션 경계**, 감사정보 설정 | HTTP 객체(HttpServletRequest 등) 의존 |
| Repository (`repository`) | 데이터 조회·저장, 검색 쿼리, 벌크 UPDATE | 업무 규칙 |
| Domain (`domain`) | 엔티티, 상태 전이 메서드(delete/restore/overwrite, 비밀번호 설정) | 외부 의존 |
| Common (`common`) | 응답 포맷, 오류 코드·예외 처리, 보안 설정, 감사 사용자 제공, 로깅 | - |

의존 방향: Controller → Service → Repository → Domain (역방향 금지). 복구 기동 모드(5.7)의 실행기는 Controller 대신 Service를 호출하는 진입점이다.

### 2.2 프론트엔드
| 레이어 | 책임 |
|---|---|
| pages | 화면 단위 컴포넌트(SCREEN_DESIGN.md의 SCR-xxx와 1:1) |
| components | 공통 UI(헤더, 확인 대화상자, 페이지네이션 래퍼 등) |
| features | 화면별 하위 컴포넌트·훅(그룹 목록, 상세 목록, 삭제 코드 팝업, 계정) |
| api | `fetch` 래퍼(CSRF 헤더, 오류 응답 해석, 401/403 처리), API별 함수, 타입 |
| auth | 로그인 사용자 컨텍스트, 라우트 가드(로그인 필수, 강제 변경) |

---

## 3. 패키지·디렉터리 구조

### 3.1 백엔드 (`backend/`)
```
backend/
  build.gradle.kts, settings.gradle.kts, gradlew*
  src/main/java/{기본패키지}/
    CommonCodeApplication.java     (실행 인자 검사 → 일반 기동 / 복구 기동 모드 분기, 5.7)
    common/
      api/          ApiResponse, PageResponse, ErrorResponse
      error/        ErrorCode(enum), BusinessException, GlobalExceptionHandler,
                    FieldValidationException(처리 순서에 따라 서비스에서 판정한 입력 오류 →
                    VALIDATION_FAILED + fieldErrors)
      security/     SecurityConfig, SecurityErrorResponder(보안 필터 단계 오류의 JSON 응답),
                    SessionUser(세션 사용자 속성 4개, 5.2), PasswordChangeRequiredFilter,
                    AccountSessionValidationFilter, CsrfCookieFilter, CurrentUser(감사 사용자 제공)
      audit/        감사 컬럼 공통(등록자·수정자 설정), AuditLogger(업무 감사 로그, 8.2)
      logging/      요청 로그·MDC 필터
      util/         InputNormalizer(문자열 정규화), LikeEscaper(LIKE 검색어 이스케이프),
                    RequestPaths(필터의 경로 판정 — 디코딩 전 URI 정확 일치 + 기본 거부)
      config/       ClockConfig(시각 제공), SpaWebConfig(SPA 포워드, 1절)
    code/
      web/          CodeGroupController, CodeDetailController, DeletedCodeController
      service/      CodeGroupService, CodeDetailService, DeletedCodeService
      repository/   CodeGroupRepository, CodeDetailRepository (+ 검색 쿼리)
      domain/       CodeGroup, CodeDetail, DeleteType
      dto/          요청/응답 record
    account/
      web/          AuthController, AccountController
      service/      AuthService, AccountService, PasswordPolicy(DEC-022 규칙 공통),
                    InitialAdminInitializer, PasswordRecoveryService
      recovery/     PasswordRecoveryRunner (복구 기동 모드 진입점, 5.7)
      repository/   AccountRepository
      domain/       Account
      dto/
  src/main/resources/
    application.yml, application-local.yml (비밀정보 없음)
    db/migration/   V1__init_schema.sql ...
    static/         (빌드 시 frontend/dist 복사, 저장소에는 커밋하지 않음)
  src/test/java/...  단위 테스트, 통합 테스트(Testcontainers)
```
- `{기본패키지}`는 환경구성 시 PL이 지정한다(예: 고객사 도메인 역순 + 프로젝트명).
- `common/util`, `common/config`는 `common` 하위 보조 패키지로, 2.1절 의존 방향을 바꾸지 않는다(REVIEW RV-004 PL 승인, TASK-003 구현 반영).
- 로그인(API-15)은 별도 인증 필터(JSON 로그인 필터·핸들러)가 아니라 `account/web/AuthController` + `AuthService`가 처리한다. 동작(5.1·5.2, API_SPEC 6절)은 같다(REVIEW RV-008 ① PL 승인, TASK-005 구현 반영). `FieldValidationException`·`RequestPaths`는 RV-008 ⑤ PL 승인 사항이다.
- 위 목록은 주요 클래스이며 모든 클래스를 나열하지 않는다.
- `PasswordPolicy`는 API(18·20·21), 초기 admin 생성(5.3), 복구 기동 모드(5.7)가 **같은 검증 로직**을 쓰도록 한 곳에 둔다.

### 3.2 프론트엔드 (`frontend/`)
```
frontend/
  package.json, vite.config.ts, tsconfig.json
  src/
    main.tsx, App.tsx, router.tsx
    api/        client.ts(fetch 래퍼), types.ts(API_SPEC 타입), auth.ts, groups.ts,
                details.ts, deletedCodes.ts, accounts.ts
    auth/       AuthContext.tsx, RequireAuth.tsx, RequirePasswordChanged.tsx
    components/ AppHeader, ConfirmDialog, MessageSnackbar, ...
    pages/      LoginPage(SCR-001), PasswordChangePage(SCR-002),
                CodeManagementPage(SCR-003), AccountManagementPage(SCR-005)
    features/
      codes/    GroupSearchForm, GroupList, DetailList, GroupFormDialog,
                DetailFormDialog, DeletedCodeDialog(SCR-004)
      accounts/ AccountList, AccountCreateDialog, PasswordChangeDialog
    utils/      입력 정규화(대문자 변환)·검증 규칙
  src/test 또는 *.test.tsx, src/mocks/ (MSW 핸들러)
```

---

## 4. 요청·응답 공통 규칙 (상세: API_SPEC.md 1절)
- 모든 API는 `/api` 하위, JSON(UTF-8).
- 성공: `{ "data": ..., "message": "..."(선택) }`. 오류: `{ "error": { "code", "message", "fieldErrors", "details", "traceId" } }`.
- 목록 페이징: 요청 `page`(1부터), `size`(10·20·50, 기본 20 — DEC-035 SC-4). 응답 `{ items, page, size, totalElements, totalPages }`.
- 사용자 안내 문구(복원 안내 등)는 응답 `message`로 서버가 제공하고 화면은 그대로 표시한다(문구 일관성).

---

## 5. 인증·인가 설계 (REQ-011, REQ-012, REQ-014, DEC-012, DEC-020~023, DEC-028~030, DEC-033, DEC-036~038)

### 5.1 적용 범위 (DEC-020, DEC-028 ②)
| 경로 | 비로그인 | 로그인 + 비밀번호 변경 필요 상태 | 로그인(정상) |
|---|---|---|---|
| 정적 리소스(`/`, `/assets/**`, `index.html`) | 허용(화면은 라우트 가드로 로그인 화면 이동) | 허용 | 허용 |
| `POST /api/auth/login` | 허용 | 허용 | 허용 |
| `GET /api/auth/me` | 401 | 허용 | 허용 |
| `POST /api/auth/logout` | 허용(무동작 204) | 허용 | 허용 |
| `PUT /api/auth/password` | 401 | 허용 | 허용 |
| 그 외 `/api/**` | **401 `AUTH_UNAUTHENTICATED`** | **403 `AUTH_PASSWORD_CHANGE_REQUIRED`** | 허용 |

- 권한 등급 구분 없음: 로그인한 모든 계정은 동일한 관리자 권한(DEC-012, REQ-009 보류).
- 화면 차단은 프론트 라우트 가드, **최종 차단은 서버 필터**가 담당한다(DEC-028 ② "변경 전 다른 기능 사용 불가"를 화면·API 모두 적용 — REQ-012 v1.1).
- CSRF: 모든 `POST`/`PUT`/`DELETE`(로그인·로그아웃 포함)에 CSRF 토큰 필요. 토큰 쿠키 발급 방식은 API_SPEC 1.5절.

### 5.2 로그인·로그아웃·세션 (TS-5, TS-9 확정)
1. 로그인: `POST /api/auth/login`(아이디, 비밀번호) → 아이디를 앞뒤 공백 제거 후 **소문자로 변환**(AQ-10 (A)) → 계정 조회 → BCrypt 비교 → 성공 시 **세션 ID 재발급**(세션 고정 공격 방지) 후 세션에 `accountId`, `loginId`, `passwordChangeRequired`, `credentialVersion` 저장.
2. 아이디·비밀번호 중 하나라도 빈 값이면 계정 조회 전에 400 `VALIDATION_FAILED`(판정 기준 5.6절, DEC-045). 그 외 실패 시 아이디 존재 여부와 무관하게 동일 오류(`AUTH_LOGIN_FAILED`). 실패 잠금 없음(DEC-022).
3. 로그아웃: `POST /api/auth/logout` → 세션 무효화, 쿠키 삭제 → 화면은 로그인 화면으로 이동.
4. 세션 만료: 무활동 **30분**(DEC-033 TS-9, DEC-036 AQ-07). 만료 후 API 호출은 401 → 프론트 공통 처리로 "세션이 만료되었습니다. 다시 로그인하세요." 안내 후 로그인 화면 이동.
5. 서버 재기동 시 메모리 세션은 사라지므로 재로그인이 필요하다.
6. 등록자·수정자 값: 세션의 `loginId`를 `CurrentUser`로 얻어 기록(DEC-020, REQ-008).

### 5.3 초기 admin 계정 제공 (DEC-021, DEC-028 ①③, TS-6 = AQ-18 (A) 확정)
1. 스키마(테이블)는 Flyway가 생성한다. **admin 계정 행은 Flyway SQL에 넣지 않는다**(비밀번호를 SQL에 둘 수 없으므로).
2. **일반 기동** 시 `InitialAdminInitializer`가 실행된다(복구 기동 모드에서는 실행하지 않음, 5.7).
   - **account 테이블에 계정이 1건도 없을 때만** 동작한다. 계정이 있으면 아무 것도 하지 않는다(admin이 이후 삭제되어도 재생성되지 않음. 마지막 계정 삭제 불가 규칙(DEC-023)으로 계정 0건 상태는 설치 직후에만 발생).
   - 설치 담당자가 기동 전에 지정한 환경변수 `CCM_INITIAL_ADMIN_PASSWORD`(**이름만 정의, 값은 어떤 문서에도 기재하지 않음**)를 읽는다.
   - 값이 `PasswordPolicy`(5.6절 — DEC-022: 8~64자, 영문·숫자 각 1자 이상, **DEC-043: ASCII 0x21~0x7E만, 공백 불허**)를 만족하면 BCrypt 해시로 `admin` 계정을 생성한다. 컬럼 값은 DB_DESIGN 3.3.1절(`pw_change_required = 'Y'`, 감사 `#SYSTEM`).
   - **미지정 또는 규칙 위반 시 기동을 중단**한다(오류 로그에 원인만 남기고 값은 출력하지 않음). 계정이 없는 상태로 서비스가 열리는 것을 막는다. 한글 등 비ASCII 문자·공백이 포함된 값도 규칙 위반으로 기동 중단된다(DEC-043 — BCrypt 인코딩 단계 예외로 실패하지 않고 규칙 검증에서 먼저 걸러진다).
   - 계정이 이미 있는데 `CCM_INITIAL_ADMIN_PASSWORD`가 설정되어 있으면 WARN 로그 "초기 admin 비밀번호 환경변수가 남아 있습니다. 제거하세요."를 남긴다(값 미출력, 동작 영향 없음).
3. 기동 성공 후 설치 담당자는 환경변수에서 해당 값을 제거한다(10.2절).
4. 설치 담당자가 admin으로 최초 로그인 → 5.4절 강제 변경 흐름.

### 5.4 비밀번호 변경 강제 (DEC-028 ②, DEC-037 Q34 (B) — CR-001, DEC-038)
- **판정 데이터**: 계정의 `pw_change_required`(Y/N). 로그인 시 세션에 복사한다.
- **적용 대상(확정)** — 아래 경우 `Y`로 저장되어 **다음 로그인 시** 변경이 강제된다. 설정 시점 상세는 DB_DESIGN 3.3.1절.
  | 대상 | 설정 시점 | 근거 |
  |---|---|---|
  | 초기 admin | 최초 기동 시 생성(5.3) | DEC-028 |
  | 관리자가 등록한 계정 | API-20 계정 등록 | DEC-037 |
  | 다른 관리자가 비밀번호를 변경한 계정 | API-21(대상 ≠ 로그인 본인) | DEC-037 |
  | 복구 기동 옵션으로 비밀번호를 재지정한 계정 | REQ-014 복구 기동 모드(5.7) | DEC-038 |
- **제외(본인이 직접 바꾼 경우)**: API-18(강제 변경 화면 포함)과 API-21(대상 = 로그인 본인)은 `N`으로 저장한다(DEC-037).
- **차단 방식**: `PasswordChangeRequiredFilter`가 세션 플래그가 `Y`이면 5.1절 표의 허용 API 외 모든 `/api/**`에 403 `AUTH_PASSWORD_CHANGE_REQUIRED`를 반환한다.
- **화면 흐름**(DEC-035 SC-3): 로그인 응답 `passwordChangeRequired: true` → SCR-002 이동. 다른 화면 주소 직접 입력 시에도 라우트 가드가 SCR-002로 되돌린다. 헤더에는 로그아웃만 표시. 로그인 상태의 `/login` 직접 접근, 변경 불필요 상태의 `/password-change` 직접 접근 시 이동 규칙은 SCREEN_DESIGN 4절(DEC-046).
- **변경 처리**: `PUT /api/auth/password`(현재 비밀번호, 새 비밀번호) → 현재 비밀번호 확인 → `PasswordPolicy` 검증 → **현재와 같은 비밀번호 불허**(AQ-09 (A)) → 해시 저장, `pw_change_required = 'N'`, `credential_version + 1`, 세션의 플래그 해제·버전 갱신 → 화면은 SCR-003으로 이동.

### 5.5 계정 삭제·비밀번호 변경과 기존 세션 (DEC-023, DEC-029, AQ-12 (A) 확정)
- 매 요청마다 `AccountSessionValidationFilter`가 세션의 `accountId`로 계정을 조회한다(PK 조회 1회, AS-07 규모에서 부담 없음). 필터 순서: 세션 검증 → 비밀번호 변경 필요 검사(5.4).
  - 계정이 삭제되었으면(물리 삭제, AQ-11 (A)) 세션 무효화 후 401 `AUTH_UNAUTHENTICATED`.
  - `credential_version`이 세션 값과 다르면(다른 관리자의 변경, 복구 기동 옵션 재지정) 세션 무효화 후 401 `AUTH_UNAUTHENTICATED`.
  - 본인이 변경한 경우(API-18, API-21 본인)는 같은 요청 처리 중 본인 세션의 `credentialVersion`을 새 값으로 갱신하므로 유지된다. 본인의 **다른** 세션(다른 브라우저)은 버전 불일치로 무효가 된다.
- 결과: 다른 관리자가 비밀번호를 변경한 계정은 즉시(다음 요청 시) 로그아웃되고, 다음 로그인 시 변경이 강제된다(DECISION_LOG (*29)).

### 5.6 비밀번호 처리 규칙 (RSK-005, DEC-033, AQ-10 확정)
- 저장: BCrypt 단방향 해시(`{bcrypt}` 접두어 포함). 평문·가역 암호화 저장 금지.
- 전송: HTTPS(AS-06). 요청 본문 로깅 금지.
- 응답: 어떤 API도 비밀번호·해시를 응답에 포함하지 않는다.
- 규칙(`PasswordPolicy`): **8~64자, 영문 1자 이상, 숫자 1자 이상**(DEC-022, AQ-10 최대 64자), **허용 문자는 ASCII 출력 가능 문자 0x21~0x7E만, 공백(0x20) 불허**(DEC-043). 화면(즉시 안내)과 서버(최종) 양쪽에서 검증. 로그인 요청(API-15)에는 규칙 검증을 적용하지 않는다. 로그인에서 400이 되는 경우는 **빈 값뿐**이며, **아이디·비밀번호 중 하나라도 빈 값이면** 400 `VALIDATION_FAILED`(빈 필드만 `fieldErrors`, 사유 "필수 입력 항목입니다.")다. 빈 값 판정: 아이디 = 누락·null 또는 정규화(앞뒤 공백 제거·소문자 변환) 후 빈 문자열, 비밀번호 = 누락·null 또는 `""`만(정규화하지 않으므로 공백뿐인 값은 빈 값이 아님). 빈 값 판정은 계정 조회 전에 하므로 계정 존재 여부를 드러내지 않는다. 그 외 불일치(공백뿐인 비밀번호 포함)는 401 `AUTH_LOGIN_FAILED` — API_SPEC 6.1, DEC-045.
  | 항목 | 정의 |
  |---|---|
  | 영문 | `A-Z`, `a-z` |
  | 숫자 | `0-9` |
  | 특수문자 | 0x21~0x7E 중 영문·숫자를 제외한 키보드 특수문자 32자: ``! " # $ % & ' ( ) * + , - . / : ; < = > ? @ [ \ ] ^ _ ` { \| } ~`` |
  | 불허 | 공백(0x20), 탭·줄바꿈 등 제어 문자, 한글·전각 문자·이모지 등 0x7E 초과 문자 |
  | 길이 단위 | 문자(코드 포인트) 수. 허용 문자가 모두 ASCII이므로 규칙을 통과한 값은 코드 포인트 수 = UTF-16 단위 수 = UTF-8 바이트 수다 |
  | 정규화 | 하지 않는다(앞뒤 공백 제거 없음 — 공백이 있으면 규칙 위반) |
  | 위반 시 사유 | 어느 항목을 위반해도 API_SPEC 2절 "비밀번호" 문구 1개 |
- **BCrypt 72바이트 제한과의 관계(DEC-043 근거)**: BCrypt는 입력 72바이트까지만 처리하며, 현재 사용하는 `PasswordEncoder`는 72바이트를 넘는 입력에 예외를 던진다(REVIEW RV-005 A-1에서 실측 — 종전 규칙을 통과한 한글 포함 비밀번호가 `IllegalArgumentException`). 허용 문자가 1자 1바이트(ASCII)이고 최대 64자이므로 규칙을 통과한 비밀번호는 **최대 64바이트**로 72바이트를 넘지 않는다. 따라서 API-18·20·21, 초기 admin(5.3), 복구 기동 모드(5.7)에서 인코딩 단계 예외가 발생하지 않는다. `PasswordPolicy`는 반드시 인코딩 전에 호출한다.
- 적용 범위: API-18·20·21, 초기 admin 환경변수 `CCM_INITIAL_ADMIN_PASSWORD`(5.3), 복구 기동 모드 `CCM_RECOVERY_PASSWORD`(5.7) — 모두 같은 `PasswordPolicy`(3.1절).
- 기존 비밀번호: 이 규칙 이전에 저장된 비밀번호가 있더라도 로그인(API-15)은 규칙 검증 없이 해시 비교만 하므로 영향이 없다. 규칙은 새로 지정하는 비밀번호에만 적용된다.
- 아이디: 앞뒤 공백 제거 후 소문자 변환, `^[a-z0-9]{4,20}$`(AQ-10 (A)). 로그인·계정 등록·경로 변수(`{loginId}`)·복구 기동 모드 모두 같은 정규화.

### 5.7 계정 비밀번호 복구용 기동 옵션 (REQ-014, DEC-038, CR-002)

설치 담당자가 서버에서 애플리케이션을 **복구 기동 모드**로 실행해 지정 계정의 비밀번호를 재지정한다. 사용자 화면 기능이 아니며(계정관리 화면의 비밀번호 초기화 미채택 유지 — DEC-023), **신규 화면·API·스키마 변경은 없다**(DB_DESIGN 7절).

#### 5.7.1 기동 옵션 형태·입력 수단
| 항목 | 설계 | 이유 |
|---|---|---|
| 기동 방식 | 운영 서비스와 **같은 배포본(JAR)** 을 실행 인자와 함께 실행: `java -jar <배포본>.jar --ccm.recovery.login-id=<대상 아이디>` | 별도 도구 배포 불필요, DB 접속 설정을 그대로 사용 |
| 복구 모드 판정 | **실행 인자**에 `--ccm.recovery.login-id`가 있을 때만 복구 모드. 같은 이름의 환경변수·설정 파일 값은 **무시** | 설정이 상시로 남아 기동할 때마다 비밀번호가 재지정되는 사고 방지 |
| 대상 계정 지정 | 실행 인자 `--ccm.recovery.login-id` (아이디는 비밀정보가 아님). 1회 실행에 1계정 | 명시적 지정 |
| 새 비밀번호 입력 | 환경변수 **`CCM_RECOVERY_PASSWORD`** 로만 받는다(TS-6과 같은 방식). **값은 어떤 산출물에도 기재하지 않는다**(DEC-028) | 실행 인자는 프로세스 목록·셸 이력에 노출되므로 금지 |
| 실행 인자로 비밀번호 전달 | 실행 인자 이름에 `recovery.password`가 포함되면(대소문자 무관) **처리 거부**(종료 코드 1) | 노출 방지 강제 |
| 웹 서버 | 복구 모드에서는 **웹 서버를 띄우지 않는다**(HTTP 포트 미사용). 처리 후 프로세스 **종료** | 운영 서비스 기동 중에도 포트 충돌 없이 실행 가능, 복구 상태로 서비스가 열리지 않음 |
| 초기 admin 초기화 | 복구 모드에서는 실행하지 않는다(5.3) | 역할 분리 |
| Flyway | 일반 기동과 동일하게 동작 | **운영 중인 배포본과 같은 버전 JAR**를 사용해야 한다(다른 버전이면 마이그레이션이 적용될 수 있음 — 10.3 절차에 명시) |

#### 5.7.2 처리 순서 (1 트랜잭션)
1. 실행 인자 검사: 비밀번호가 실행 인자로 전달되었으면 거부.
2. 아이디 정규화(앞뒤 공백 제거, 소문자 변환) 및 형식 검증 `^[a-z0-9]{4,20}$`.
3. `CCM_RECOVERY_PASSWORD` 존재 확인, `PasswordPolicy`(5.6절 — DEC-022 + 최대 64자 + DEC-043 허용 문자 ASCII 0x21~0x7E·공백 불허) 검증 — **DEC-022 적용 전제**(REQUIREMENTS REQ-014), DEC-043(복구 모드 적용).
4. `login_id`로 계정 행을 잠금 조회(`SELECT ... FOR UPDATE`).
5. **계정이 없으면 실패**: 아무것도 변경하지 않는다. **계정을 새로 만들지 않는다**(DEC-038은 "지정 계정의 비밀번호 재지정"이며 계정 생성은 범위 밖).
6. 갱신(DB_DESIGN 3.3.1): `password_hash` = 새 비밀번호의 BCrypt 해시, `pw_change_required = 'Y'`, `credential_version + 1`, `pw_changed_at`·`updated_at` = 현재 시각, `updated_by = '#SYSTEM'`. `created_*`는 유지.
7. 감사 로그 기록(5.7.4), 콘솔에 결과 출력, 종료 코드 0.
- 어느 단계든 실패하면 롤백·종료 코드 1, 원인 메시지 출력(5.7.3). 비밀번호 값·해시는 어떤 메시지·로그에도 출력하지 않는다.
- 현재 비밀번호와 같은 값인지 검사(AQ-09)는 **적용하지 않는다**: 재지정 값은 다음 로그인 때 반드시 바꿔야 하는 임시 값이며, 그 변경(API-18)에서 AQ-09가 적용된다.
- 대상 계정 수 조건은 두지 않는다: 계정이 여러 개여도 지정한 계정에 적용한다(REQ-014 "계정이 1개뿐인 상태에서 비밀번호를 잊는 **등** 화면상 복구 수단이 없을 때").

#### 5.7.3 결과 메시지 (콘솔·로그)
| 경우 | 종료 코드 | 메시지 |
|---|---|---|
| 성공 | 0 | 계정 {아이디}의 비밀번호를 재지정했습니다. 다음 로그인 시 비밀번호를 변경해야 합니다. 환경변수 CCM_RECOVERY_PASSWORD를 제거하세요. |
| 비밀번호를 실행 인자로 전달 | 1 | 비밀번호는 실행 인자로 지정할 수 없습니다. 환경변수 CCM_RECOVERY_PASSWORD를 사용하세요. |
| 아이디 형식 오류 | 1 | 아이디 형식이 올바르지 않습니다. (영문·숫자 4~20자) |
| 비밀번호 미지정 | 1 | 환경변수 CCM_RECOVERY_PASSWORD가 지정되지 않았습니다. |
| 비밀번호 규칙 위반(길이·영문/숫자 포함·허용 문자 중 어느 것이든, DEC-043) | 1 | 비밀번호는 영문과 숫자를 포함하여 8~64자로 지정하세요. (영문·숫자·특수문자만 사용할 수 있으며 공백은 사용할 수 없습니다) |
| 계정 없음 | 1 | 계정 {아이디}이(가) 존재하지 않습니다. 변경한 내용이 없습니다. |
| DB 접속 실패 등 | 1 | 복구 처리 중 오류가 발생했습니다. 변경한 내용이 없습니다. (원인은 로그 참조) |

#### 5.7.4 세션·감사·로그
- **기존 세션**: `credential_version + 1`로, 운영 서비스가 기동 중이면 대상 계정의 기존 세션은 다음 요청 시 401로 무효가 된다(5.5). 서비스가 중지 상태면 메모리 세션은 이미 없다.
- **감사정보(DB)**: `updated_by = '#SYSTEM'`, `updated_at`, `pw_changed_at`(DB_DESIGN 2.4·3.3.1).
- **감사 로그**: **성공 WARN, 실패 ERROR**(8.2절 표와 같음) `[AUDIT] PASSWORD_RECOVERY result=SUCCESS|FAILURE loginId=… osUser=… host=… reason=…`(실행한 OS 사용자·서버명 포함 — 누가 어디서 복구했는지는 DB가 아닌 로그로 추적, 8.2절).
- 일반 기동 시 `CCM_RECOVERY_PASSWORD`가 설정되어 있으면 WARN 로그 "복구용 비밀번호 환경변수가 남아 있습니다. 제거하세요."(값 미출력, 동작 영향 없음).

#### 5.7.5 사용자에게 보이는 동작
- 대상 계정 사용자는 설치 담당자에게 전달받은 재지정 비밀번호로 로그인 → **기존 SCR-002 강제 변경 화면**(안내 문구 "비밀번호를 변경해야 이용할 수 있습니다." — DEC-035/(*27))으로 이동한다. 신규 화면·문구 없음.
- 재지정 비밀번호를 사용자에게 전달하는 방법은 고객 운영 절차에 따른다(문서에 값 기재 금지). 전달 값은 첫 로그인 시 바로 바뀌므로 노출 기간이 짧다.
- 운영 절차: 10.3절.

---

## 6. 트랜잭션 처리 및 삭제·복원 상태 전이 (REQ-001-1~REQ-004-2, REQ-013, DEC-005, 013, 014, 024, 025, H-1, H-3, H-15)

### 6.1 원칙
- **API 1회 호출 = 트랜잭션 1개**(Service 메서드 단위). 다건 처리(연쇄 삭제, 일괄 복원)도 1개 트랜잭션.
- 삭제·복원은 대상 행을 `SELECT ... FOR UPDATE`로 잠근 뒤 상태를 확인하고 변경한다. 여러 행을 잠글 때는 PK 오름차순으로 잠가 교착을 피한다.
- 벌크 `UPDATE`(연쇄 삭제·연쇄 복원) 후에는 영속성 컨텍스트를 비워(clear) 오래된 엔티티 상태를 사용하지 않는다(TS-3 JPA).
- 같은 트랜잭션 안의 삭제·복원 시각은 하나의 값(트랜잭션 시작 시 취득한 현재 시각)을 그룹과 하위 상세코드에 동일하게 기록한다.

### 6.2 코드 상태와 삭제 구분 (H-3, DB-2 확정)
| 대상 | 상태 | `del_yn` | `del_type` | 의미 |
|---|---|---|---|---|
| 그룹 | 사용 중 | N | (NULL) | 관리 화면 표시 |
| 그룹 | 삭제 | Y | (NULL) | 팝업에서만 표시 |
| 상세 | 사용 중 | N | NULL | 관리 화면 표시 |
| 상세 | 개별 삭제 | Y | **S** | 상세코드를 직접 삭제(REQ-004-2) |
| 상세 | 그룹 연동 삭제 | Y | **G** | 그룹 삭제 때 함께 삭제(REQ-004-1, DEC-014) |

**불변식**: `del_type = 'G'`인 상세코드는 소속 그룹이 반드시 삭제 상태다(그룹 복원 시 G가 모두 복원되므로). QC 검증 항목으로 사용.

### 6.3 등록 처리 — 중복·복원 판정 (H-1, DEC-013, DEC-024, DEC-025)
그룹코드 등록(REQ-001-1):
1. 코드값 정규화(앞뒤 공백 제거, 대문자 변환) 및 형식 검증(DEC-003).
2. 같은 코드값의 행을 잠금 조회.
   - 없음 → 신규 INSERT(등록자·수정자 = 로그인 아이디). 응답 201, `restored: false`.
   - 있음 + 사용 중 → 409 `GROUP_CODE_DUPLICATE`.
   - 있음 + 삭제 → **복원**: 입력값으로 속성 덮어쓰기, `del_yn='N'`, 삭제 정보 초기화, 등록자·등록일시 **유지**, 수정자·수정일시 **갱신**(DEC-024). 이어서 6.4절의 "그룹 연동 삭제 하위 복원"을 같은 트랜잭션에서 수행(DEC-025). 응답 200, `restored: true`, `restoredDetailCount`, 안내 `message`.
3. 동시에 같은 신규 코드값이 INSERT되면 DB UNIQUE 제약 위반 → 409 `GROUP_CODE_DUPLICATE`로 변환.

상세코드 등록(REQ-001-2):
1. 소속 그룹을 조회 — 없거나 삭제 상태이면 404 `GROUP_NOT_FOUND`(DEC-025 "그룹 삭제 상태에서 상세 단독 복원 불가"도 이 단계에서 보장).
2. (그룹, 상세코드값) 행 잠금 조회 → 그룹과 같은 규칙으로 신규/중복(409 `DETAIL_CODE_DUPLICATE`)/복원(200, `restored: true`).
   - 그룹이 사용 중이면 불변식(6.2절)에 따라 해당 상세는 `S`(개별 삭제)만 존재하므로 단건 복원으로 끝난다.

### 6.4 삭제·복원 처리 (AQ-17 (A), AQ-20 확정 — DEC-036)
| 처리 | 트랜잭션 내 동작 | 근거 |
|---|---|---|
| 그룹 삭제 | ① 그룹 잠금, 사용 중 확인(아니면 404) ② 그룹 `del_yn='Y'`, 삭제일시·삭제자 기록 ③ 해당 그룹의 **사용 중(`del_yn='N'`) 상세코드만** `del_yn='Y'`, `del_type='G'`, 같은 삭제일시·삭제자 기록 (이미 개별 삭제된 `S`는 변경하지 않음) | DEC-014, DEC-025, AQ-17 |
| 상세 삭제 | 상세 잠금, 사용 중 확인 → `del_yn='Y'`, `del_type='S'`, 삭제일시·삭제자 | DEC-005, AQ-17 |
| 그룹 복원(팝업·재등록 공통) | ① 그룹 잠금, 삭제 상태 확인 ② 그룹 복원(팝업 복원은 속성 유지, 재등록 복원은 입력값 덮어쓰기) ③ `del_type='G'`인 하위만 복원(`del_yn='N'`, 삭제 정보 초기화, 수정자·수정일시 갱신) ④ `S`는 삭제 유지 | DEC-025 |
| 상세 복원(팝업) | 상세 잠금 → 소속 그룹이 삭제 상태면 409 `DETAIL_GROUP_DELETED` → 아니면 복원(수정자·수정일시 갱신) | DEC-025 |

- **삭제자·삭제일시 기록(확정, AQ-17 (A))**: 삭제한 로그인 아이디·시각을 기록하고 삭제 코드 팝업(SCR-004)에 표시한다. 복원 시 NULL로 초기화.
- **복원 시 감사정보(확정, AQ-20)**: 등록자·등록일시 유지, 수정자·수정일시를 복원한 계정·시각으로 갱신(재등록 복원 DEC-024와 동일).
- **삭제 시 감사정보(확정, AQ-20)**: 수정자·수정일시는 변경하지 않고 삭제자·삭제일시에만 기록.

### 6.5 일괄 복원 처리 단위 (H-15) — **확정: (A) 전체 성공 또는 전체 취소** (DEC-036 AQ-06)
- 선택한 모든 대상을 먼저 잠금·검증하고, 하나라도 복원 불가(이미 복원됨·존재하지 않음, 그룹 삭제 상태의 상세)이면 **아무것도 복원하지 않고** 오류와 불가 대상 목록(`details`)을 반환한다(API_SPEC 5.3·5.4).
- 요청 목록의 중복 항목은 1건으로 처리한다.
- 화면(SCR-004)에서 복원 불가 대상(그룹이 삭제된 상세코드)은 선택 자체를 막으므로 실패는 동시 작업 충돌 시에만 발생한다.
- 그룹 일괄 복원 시 각 그룹의 연동 삭제 하위 복원도 같은 트랜잭션에 포함한다.
- 미채택 (B) 건별 처리(부분 성공).

### 6.6 동시 수정 (DEC-008, H-8)
- 속성 수정은 **마지막 저장 우선**(버전 체크 없음). 수정 API는 전달된 값으로 전체 속성을 덮어쓴다.
- 단, 수정 대상이 그 사이 삭제되었다면 404 `GROUP_NOT_FOUND`/`DETAIL_NOT_FOUND`를 반환한다.

### 6.7 계정 삭제 제한의 동시성 (DEC-023, DEC-030, AQ-11 (A))
- 삭제 트랜잭션에서 계정 행 전체를 잠근 뒤(`SELECT ... FOR UPDATE` 전체 또는 테이블 잠금) 남은 계정 수를 센다. 계정이 2개일 때 두 관리자가 서로를 동시에 삭제해 0개가 되는 경우를 방지한다.
- 검사 순서: 대상 없음 → 404 `ACCOUNT_NOT_FOUND`, 본인 계정 → 409 `ACCOUNT_DELETE_SELF`, 마지막 1개 → 409 `ACCOUNT_DELETE_LAST`. admin 계정도 동일 규칙(DEC-030 ③).
- 삭제는 **물리 삭제**(행 삭제). 같은 아이디로 재등록 가능. 삭제된 계정의 기존 세션은 다음 요청 시 401(5.5).

---

## 7. 예외·오류 처리 규칙

| 구분 | 발생 위치 | 처리 | HTTP |
|---|---|---|---|
| 형식 검증 실패 | Controller(@Valid) | `VALIDATION_FAILED` + `fieldErrors[]`(필드, 사유) | 400 |
| 업무 규칙 위반 | Service | `BusinessException(ErrorCode)` → `GlobalExceptionHandler`가 오류 응답 변환 | ErrorCode에 정의(400/404/409) |
| DB 제약 위반(UNIQUE) | Repository | 해당 업무 오류 코드로 변환(예: 동시 등록 → `*_DUPLICATE`) | 409 |
| 인증 실패·미인증 | Security 필터 | `AUTH_*` 오류 응답(JSON). 로그인 화면으로의 리다이렉트는 하지 않음(SPA가 처리) | 401/403 |
| CSRF 토큰 오류 | Security 필터 | `AUTH_CSRF_INVALID` | 403 |
| `/api/**` 프레임워크 오류(일치하는 API 없음, 미지원 메서드, `Accept` 불일치, `Content-Type` 불일치) | 전역(`GlobalExceptionHandler`) | `API_NOT_FOUND` / `METHOD_NOT_ALLOWED` / `NOT_ACCEPTABLE` / `UNSUPPORTED_MEDIA_TYPE` — Spring 기본 오류 형식 대신 공통 `error` 형식(DEC-044, API_SPEC 2절) | 404/405/406/415 |
| 그 외 예기치 못한 오류 | 전역 | `INTERNAL_ERROR`, 사용자에게는 일반 문구만, 상세는 서버 로그(추적 ID 포함) | 500 |

- 오류 코드 목록과 메시지는 API_SPEC.md 2절이 기준이다. 신규 오류 코드는 AA 승인 후 추가한다(CLAUDE.md 7절).
- 오류 응답에 스택 트레이스·SQL·내부 클래스명을 포함하지 않는다.
- 500 응답에는 `traceId`를 포함하고 같은 값을 서버 로그에 남겨 추적한다.
- 프론트 공통 처리: API_SPEC 1.6절.

---

## 8. 로깅 및 운영 로그 정책 (Q15 보안 항목 보완 — DEC-030 ④ 고객 보안 기준 없음 전제)

고객 보안 기준이 없으므로(DEC-030 ④, DECISION_LOG (*25)) 아래는 AA 기본 정책이다. 고객 보안 기준이 제시되면 CR로 재검토한다.

### 8.1 출력·형식
| 항목 | 정책 |
|---|---|
| 출력 대상 | 콘솔 + 파일(Spring Boot 기본 Logback 파일 롤링). 파일 경로는 설치 시 Spring Boot 표준 환경변수 `LOGGING_FILE_NAME`으로 지정(미지정 시 실행 디렉터리 `logs/ccm.log`) |
| 형식 | 시각(ISO-8601, 오프셋 포함), 레벨, `traceId`, 로그인 아이디(MDC, 비로그인은 `-`), 메시지 |
| 요청 로그 | `/api/**` 요청 1건당 1줄: 메서드, URI(쿼리 문자열 포함 — 검색어만 포함되고 비밀정보 없음), 응답 상태, 처리 시간(ms). 정적 리소스 요청은 기록하지 않음 |
| 레벨 | 운영 `INFO`. SQL·바인딩 값 로그는 운영에서 끈다(개발 프로파일에서만 허용) |
| 롤링 | 일 단위 + 파일당 최대 100MB. 보존 기간은 8.3절(AQ-22), 전체 용량 상한 5GB(초과 시 오래된 파일부터 삭제). Spring Boot 속성 `logging.logback.rollingpolicy.max-history`·`max-file-size`·`total-size-cap`으로 설정 — 코드 변경 없이 운영 환경변수로 조정 가능 |

### 8.2 업무(감사) 로그 — 접두어 `[AUDIT]`, 검색용 고정 키
변경 이력 테이블이 없고(DEC-008) 계정은 물리 삭제(AQ-11)되므로, 계정·삭제·복원 행위의 추적은 이 로그가 유일한 수단이다.

| 이벤트 | 레벨 | 기록 항목 |
|---|---|---|
| 로그인 성공 / 실패 | INFO / WARN | 아이디(입력값 정규화 후), 클라이언트 IP |
| 로그아웃, 세션 무효화(계정 삭제·인증정보 변경) | INFO | 아이디, 사유 |
| 계정 등록·삭제·비밀번호 변경 | INFO | 수행자, 대상 아이디, 본인/타인 구분 |
| 비밀번호 강제 변경 완료 | INFO | 아이디 |
| 초기 admin 생성 | WARN | `#SYSTEM`, 결과 |
| 복구 기동 옵션 실행(REQ-014) | WARN(성공) / ERROR(실패) | 대상 아이디, OS 사용자, 서버명, 결과·사유(5.7.4) |
| 코드 삭제·복원(팝업·재등록), 연쇄 삭제 | INFO | 수행자, 대상 코드, 건수 |

- 클라이언트 IP: 리버스 프록시 사용 시 신뢰할 프록시의 `X-Forwarded-For`만 반영(Spring Boot `server.forward-headers-strategy` 설정, 환경구성 시 고객 인프라에 맞춤). 같은 설정이 `XSRF-TOKEN` 쿠키의 `Secure`에도 영향을 준다(10.4).

### 8.3 보존 기간 — **PM 확인 필요 (AQ-22)**
| 선택지 | 내용 | 장점 | 단점 |
|---|---|---|---|
| (A) 90일 | `max-history=90` | 디스크 사용 최소 | 분기 이전 계정·삭제 행위 추적 불가 |
| **(B) 1년 (권고)** | `max-history=365` | 계정 물리 삭제·변경 이력 테이블 미채택(DEC-008, AQ-11) 상황에서 연 단위 감사 추적 가능. 사용자 10명 이하(AS-07)로 용량 부담 작음(상한 5GB) | 90일보다 디스크 사용 증가 |
| (C) 고객 운영 정책에 위임 | 설치 시 고객이 지정(기본값은 (B)) | 고객 상황 반영 | 기준 부재 시 담당자마다 달라짐 |

- 어느 안이든 구현은 설정값 1개 차이이며 **개발 착수를 막지 않는다**. 결정 전에는 (B) 값을 기본 설정으로 둔다.

### 8.4 금지·보호
- 금지: 비밀번호·해시·세션 ID·CSRF 토큰·요청 본문 전체·환경변수 값(`CCM_*`, DB 비밀번호) 로깅.
- 로그 파일 접근: 애플리케이션 실행 OS 계정과 운영 담당자만 읽을 수 있도록 디렉터리 권한을 제한한다(설치 절차 10.2).
- 1차 미적용: 중앙 로그 수집, 로그 위변조 방지(해시 체인 등), 별도 감사 테이블 — 고객 보안 기준 없음(DEC-030 ④). 필요 시 CR.

---

## 9. 입력 검증 적용 위치 (H-7, DEC-003, DEC-006, DEC-022, DEC-043, AQ-10, AQ-15, AQ-16)
| 규칙 | 화면 | 서버 | DB |
|---|---|---|---|
| 코드값 대문자 변환 | 입력 즉시 대문자로 표시 | 정규화(앞뒤 공백 제거, 대문자 변환) 후 검증 — **최종 기준** | - |
| 코드값 형식 `^[A-Z0-9_]{1,20}$` | 즉시 안내 | Bean Validation | CHECK 제약 |
| 코드값 수정 불가(DEC-006) | 수정 폼에서 읽기 전용 | 수정 API 요청 본문에 코드값 필드 없음(URL 경로로만 식별) | - |
| 코드명 필수·100자 | 즉시 안내 | Bean Validation(앞뒤 공백 제거 후 공백만 입력 불가) | NOT NULL + CHECK |
| 설명·비고 500자 | 즉시 안내 | Bean Validation | VARCHAR(500) |
| 정렬순서 0~9999 정수, 미입력 0 | 즉시 안내 | Bean Validation | CHECK |
| 아이디 규칙(소문자 변환 후 `^[a-z0-9]{4,20}$`) | 즉시 안내 | Bean Validation | CHECK |
| 비밀번호 규칙(8~64자, 영문·숫자 포함, 허용 문자 ASCII 0x21~0x7E·공백 불허 — 5.6절) | 즉시 안내(같은 규칙, 길이는 코드 포인트 수 — SCREEN_DESIGN 6절) | `PasswordPolicy`(API-18·20·21, 초기 admin, 복구 모드) — **최종 기준** | - |

- **결정 반영(2026-12-11)**: REVIEW A-1(비밀번호 UTF-8 72바이트 초과 시 BCrypt 예외)은 DEC-043으로 해소 — 허용 문자를 ASCII 0x21~0x7E로 제한하여 규칙 통과 값이 최대 64바이트(5.6절). REVIEW A-2(`/api/**` 404·405·406·415 응답 형식 미정의)는 DEC-044로 해소 — 공통 오류 코드 4개(7절, API_SPEC 2절). 화면 즉시 검증과 서버 판정이 같은 결과를 내도록 화면 길이 단위를 코드 포인트로 정했다(REVIEW RV-006-4).

---

## 10. 설치·운영 절차 (운영 안내서 작성 기준)

설치·운영 안내서에는 아래 절차와 환경변수 **이름**만 기재하고 **비밀번호 값·예시 값은 기재하지 않는다**(DEC-028, RSK-005).

### 10.1 환경변수 목록
| 이름 | 용도 | 비밀정보 | 지정 시점 |
|---|---|---|---|
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | DB 접속(Spring Boot 표준) | 비밀번호는 비밀정보 | 상시 |
| `CCM_INITIAL_ADMIN_PASSWORD` | 초기 admin 비밀번호(5.3) | 예 | 최초 설치 기동 1회 → 기동 후 제거 |
| `CCM_RECOVERY_PASSWORD` | 복구 기동 모드 새 비밀번호(5.7) | 예 | 복구 실행 1회(해당 셸 세션에만) → 실행 후 제거 |
| `LOGGING_FILE_NAME` | 로그 파일 경로(8.1) | 아니오 | 상시(선택) |
| `LOGGING_LOGBACK_ROLLINGPOLICY_MAX_HISTORY` | 로그 보존 일수(8.3) | 아니오 | 상시(선택, 기본값 AQ-22) |
| `SERVER_FORWARD_HEADERS_STRATEGY` | 리버스 프록시의 forward 헤더 반영 방식(Spring Boot 표준 `server.forward-headers-strategy`, 10.4) | 아니오 | 상시(**리버스 프록시 사용 시**. 기본값 없음 — 고객 인프라에 맞춤) |

- 비밀정보 환경변수는 시스템 전역(상시) 설정이 아니라 실행하는 셸 세션 또는 서비스 실행 설정의 보호된 위치에 두고, 셸 이력에 값이 남지 않는 방식(숨김 입력 등)으로 지정한다.

### 10.2 최초 설치
1. PostgreSQL 18 설치, DB·접속 계정 생성(고객 담당자).
2. DB 접속 정보를 환경변수로 지정(10.1).
3. 설치 담당자가 초기 admin 비밀번호를 정하여 `CCM_INITIAL_ADMIN_PASSWORD`로 지정(5.6절 규칙 — DEC-022·DEC-043: 영문·숫자 포함 8~64자, 영문·숫자·특수문자만, 공백 불가. 값 문서화 금지).
4. 애플리케이션 기동 → Flyway가 스키마 생성 → admin 계정 생성(5.3). 실패 시 로그의 원인을 확인하고 재기동.
5. `CCM_INITIAL_ADMIN_PASSWORD` 제거(서비스 실행 설정에 넣었다면 그 설정에서 삭제 후 서비스 재기동).
6. 로그 디렉터리 접근 권한 제한(8.4).
7. admin 로그인 → 비밀번호 변경 강제(5.4, SCR-002).

### 10.3 계정 비밀번호 복구 (REQ-014)
전제: 화면에서 복구할 수 없는 경우(예: 계정이 1개뿐인데 비밀번호를 잊음). 계정이 2개 이상이고 다른 관리자가 로그인할 수 있으면 계정관리 화면(SCR-005-P2)에서 비밀번호를 변경한다(DEC-029).
1. 복구 요청자·대상 아이디를 고객 운영 절차에 따라 확인한다.
2. 서버에 접속해 **운영 중인 서비스와 같은 버전의 배포본**을 확인한다(서비스는 중지하지 않아도 된다).
3. 해당 셸 세션에만 DB 접속 환경변수와 `CCM_RECOVERY_PASSWORD`를 지정한다(값은 숨김 입력, 5.6절 규칙 — DEC-022·DEC-043).
4. `java -jar <배포본>.jar --ccm.recovery.login-id=<대상 아이디>` 실행.
5. 결과 메시지와 종료 코드를 확인한다(5.7.3). 실패 시 아무것도 변경되지 않았으므로 원인을 해결하고 다시 실행한다.
6. `CCM_RECOVERY_PASSWORD`를 제거하고 셸 세션을 종료한다.
7. 재지정 비밀번호를 대상 사용자에게 고객 운영 절차로 전달한다(문서·메신저 기록에 남기지 않는 방식 권장).
8. 대상 사용자가 로그인하면 비밀번호 변경이 강제된다(SCR-002). 로그 `[AUDIT] PASSWORD_RECOVERY`로 실행 기록을 확인할 수 있다.

### 10.4 리버스 프록시(TLS 종료) 사용 시 설정 (AS-06, 1절 구성도의 "(선택) 고객 리버스 프록시")
TLS를 리버스 프록시에서 끝내고 애플리케이션에는 HTTP로 전달하는 구성이면, 애플리케이션은 forward 헤더(`X-Forwarded-For`, `X-Forwarded-Proto` 등)를 반영하도록 `SERVER_FORWARD_HEADERS_STRATEGY`를 지정해야 한다. 이 설정 하나가 아래 두 가지에 함께 영향을 준다.

| 영향 대상 | 미설정 시 | 설정 시 | 근거 |
|---|---|---|---|
| 감사 로그의 클라이언트 IP(8.2) | 프록시 서버의 IP가 기록되어 접속자 추적 불가 | 프록시가 전달한 실제 클라이언트 IP 기록 | 8.2절, REVIEW RV-004 (d) |
| CSRF 토큰 쿠키 `XSRF-TOKEN`의 `Secure` 속성 | 애플리케이션이 받은 요청이 HTTP이므로 **운영에서도 `Secure`가 붙지 않는다** | 원 요청이 HTTPS로 인식되어 `Secure`가 붙는다 | API_SPEC 1.5, REVIEW RV-008-2 |

- 세션 쿠키(`JSESSIONID`)의 `Secure`는 설정 파일 고정값(기본 true, 5.2·TECH_STACK)이므로 이 설정과 무관하게 붙는다. API_SPEC 1.5가 `Secure`를 요구하는 것은 세션 쿠키이며, `XSRF-TOKEN`의 `Secure` 누락은 계약 위반은 아니지만 HTTPS 운영에서는 설정을 권장한다.
- forward 헤더는 **신뢰하는 프록시가 보낸 것만** 반영되도록 한다. 프록시 없이 애플리케이션을 직접 노출하는 구성에서는 지정하지 않는다(클라이언트가 보낸 위조 헤더가 IP·HTTPS 판정에 쓰일 수 있음). 값(NATIVE/FRAMEWORK)과 신뢰 프록시 범위는 고객 인프라에 맞춰 설치 시 정한다.
- 설치 후 확인: 브라우저 개발자 도구에서 `XSRF-TOKEN` 쿠키에 `Secure`가 표시되는지, 로그인 감사 로그(`[AUDIT]` 로그인 성공)의 IP가 실제 접속 PC의 IP인지 확인한다.
- OP-1(설치·운영 안내서) 기재 대상이다(12.3).

---

## 11. 설계 확인 항목 결정 결과

AQ-01~AQ-21은 Q35~Q55로 등록되어 결정되었다(Q 번호 = AQ 번호 + 34, REQUIREMENTS.md 4절).

| AQ | Q | 내용 | 결정 | DEC | 반영 절 |
|---|---|---|---|---|---|
| AQ-01 | Q35 (= Q15) | Q15 가정값 | AS-01~AS-08 승인 | DEC-033, DEC-036 | TECH_STACK 1 |
| AQ-02 | Q36 (= Q12 잔여) | 저장 방식 | (A) 단건 | DEC-036 | API_SPEC 3·4 |
| AQ-03 | Q37 (= Q13) | 엑셀 | (A) 미포함 | DEC-036 | TECH_STACK 7 |
| AQ-04 | Q38 (= Q14) | 캐시 | (A) 미적용 (서버 데이터 캐시. 정적 파일 브라우저 캐시는 DEC-047 별도) | DEC-036 | TECH_STACK 7, 1절 캐시 정책 |
| AQ-05 | Q39 | REQ-002 "상세"의 의미 | (A) 목록 + 수정 모달 | DEC-035, DEC-036 | SCREEN_DESIGN 2 |
| AQ-06 | Q40 | 일괄 복원 처리 단위 | (A) 전체 성공/전체 취소 | DEC-036 | 6.5 |
| AQ-07 | Q41 | 세션 무활동 만료 | 30분 | DEC-033, DEC-036 | 5.2 |
| AQ-08 | Q42 | 본인 비밀번호 변경 시 현재 비밀번호 확인 | (A) 확인 | DEC-036 | API_SPEC 7.3 |
| AQ-09 | Q43 | 새 비밀번호 = 현재 | (A) 불허 | DEC-036 | 5.4 |
| AQ-10 | Q44 | 아이디 대소문자 / 비밀번호 최대 길이 | (A) 구분 안 함(소문자 저장) / 64자 | DEC-036 | 5.6 |
| AQ-11 | Q45 | 계정 삭제 방식 | (A) 물리 삭제 | DEC-036 | 6.7 |
| AQ-12 | Q46 | 계정 삭제·타인 변경 시 기존 세션 | (A) 둘 다 즉시 무효 | DEC-036 | 5.5 |
| AQ-13 | Q47 | 검색 텍스트 일치 방식 | (A) 부분 일치 | DEC-036 | API_SPEC 3.1 |
| AQ-14 | Q48 | 사용여부 조건 적용 대상·기본값 | (A) 그룹 목록에만, 기본 전체 | DEC-036 | SCREEN_DESIGN 7.1 |
| AQ-15 | Q49 | 정렬순서 입력 규칙 | 0~9999, 기본 0 | DEC-034, DEC-036 | 9 |
| AQ-16 | Q50 | 코드명·설명·비고 최대 길이 | 100/500/500 | DEC-034, DEC-036 | 9 |
| AQ-17 | Q51 | 삭제자·삭제일시 | (A) 기록·표시 | DEC-036 | 6.4 |
| AQ-18 | Q52 | 초기 admin 비밀번호 지정 방식 | (A) 최초 기동 시 환경변수 | DEC-033, DEC-036 | 5.3 |
| AQ-19 | Q53 | 계정 1개 시 비밀번호 분실 복구 | (A) 복구용 기동 옵션 → CR-002, REQ-014 | DEC-038 | 5.7, 10.3 |
| AQ-20 | Q54 | 복원·삭제 시 감사정보 | AA 안대로 | DEC-036 | 6.4 |
| AQ-21 | Q55 | 상세코드명 검색 후 상세 목록 | (A) 전체 + 일치 행 강조 | DEC-036 | SCREEN_DESIGN 7.3 |
| Q34 | Q34 | 비밀번호 변경 강제 적용 대상 | (B) 확대(다음 로그인 시, 본인 변경 제외) — CR-001 | DEC-037 | 5.4 |
| **AQ-22** | (신규) | **운영 로그 보존 기간** | **PM 확인 필요** — 권고 (B) 1년 | - | 8.3 |

---

## 12. 구현 범위 요약 (PL 작업 분해 입력)

TASK 분해·담당 지정은 PL 소관이다. 아래는 설계서 기준 구현 단위와 선후 관계다.

### 12.1 백엔드 (개발자1)
| 단위 | 내용 | 설계 근거 | 선행 |
|---|---|---|---|
| BE-1 기반 | 프로젝트 생성(Gradle, Java 25, Boot 4.2.x), 응답·오류 포맷, `GlobalExceptionHandler`, 로깅·MDC·요청 로그·`[AUDIT]` 로거, SPA 포워드, 프론트 빌드 결과 JAR 포함 | 3.1, 4, 7, 8, TECH_STACK | - |
| BE-2 스키마 | Flyway `V1__init_schema.sql`(DB_DESIGN 4절 그대로), Testcontainers 통합 테스트 기반 | DB_DESIGN 4 | BE-1 |
| BE-3 인증 | SecurityConfig, JSON 로그인/로그아웃/me, CSRF 쿠키 발급, 세션 30분, `AccountSessionValidationFilter`, `PasswordChangeRequiredFilter`, API-15~18, `PasswordPolicy` | 5.1~5.6, API_SPEC 1.5·6 | BE-2 |
| BE-4 초기 admin | `InitialAdminInitializer`(환경변수, 기동 중단 조건, 잔존 경고) | 5.3 | BE-3 |
| BE-5 계정 관리 | API-19~22, 비밀번호 컬럼 갱신 규칙, 삭제 잠금·제한 | 5.4, 5.5, 6.7, DB_DESIGN 3.3.1, API_SPEC 7 | BE-3 |
| BE-6 복구 기동 모드 | `CommonCodeApplication` 분기, `PasswordRecoveryRunner`/`Service`, 메시지·종료 코드, 감사 로그 | 5.7 | BE-3(PasswordPolicy) |
| BE-7 그룹코드 | API-01~05(검색·페이징·재등록 복원·연쇄 삭제) | 6.3, 6.4, API_SPEC 3 | BE-3 |
| BE-8 상세코드 | API-06~10 | 6.3, 6.4, API_SPEC 4 | BE-7 |
| BE-9 삭제 코드 | API-11~14(목록, 일괄 복원 전체 성공/전체 취소) | 6.4, 6.5, API_SPEC 5 | BE-8 |

### 12.2 프론트엔드 (개발자2) — 백엔드 완성 전에는 MSW로 API_SPEC 기준 개발
| 단위 | 내용 | 설계 근거 | 선행 |
|---|---|---|---|
| FE-1 기반 | Vite·React·TS·MUI 구성, `api/client.ts`(CSRF·오류 공통 처리), `types.ts`, MSW 핸들러, 레이아웃·헤더, `AuthContext`·라우트 가드 | 3.2, API_SPEC 1, SCREEN_DESIGN 3·4 | - |
| FE-2 로그인·강제 변경 | SCR-001, SCR-002 | SCREEN_DESIGN 5·6 | FE-1 |
| FE-3 공통코드 관리 | SCR-003, SCR-003-P1·P2 | SCREEN_DESIGN 7 | FE-1 |
| FE-4 삭제 코드 팝업 | SCR-004 | SCREEN_DESIGN 8 | FE-3 |
| FE-5 계정 관리 | SCR-005, SCR-005-P1·P2 | SCREEN_DESIGN 9 | FE-1 |

### 12.3 문서·운영
| 단위 | 내용 | 설계 근거 |
|---|---|---|
| OP-1 설치·운영 안내서 | 10절 절차를 운영 산출물로 작성(값 기재 금지). **작성 주체 미지정 — PL이 지정** | 10 |

- REQ-014는 API·화면이 없으므로 프론트엔드 작업이 없다. QC는 프로세스 실행(종료 코드·메시지·DB 상태·세션 무효) 기준으로 검증한다.

---

## 변경 이력
| 일자 | 내용 | 작성 | 승인 |
|---|---|---|---|
| 2026-12-10 | 최초 작성(안) | AA | - |
| 2026-12-10 | 승인 확정 반영: 문서 상태 "승인", 기준 v1.1. 5.2 AQ-07·AQ-10, 5.3 TS-6 확정(잔존 경고 추가), 5.4 Q34 (B) 적용 대상·제외 기준, 5.5 AQ-12 (A), 5.6 AQ-10 확정, **5.7 REQ-014 상세 설계 신규**, 6.4 AQ-17·AQ-20, 6.5 AQ-06 (A), 6.7 AQ-11, 8절 운영 로그 정책 보완(고객 보안 기준 없음 전제, 보존 기간 AQ-22 PM 확인 필요), 9절 검증 규칙 확정값, 10절 설치·운영·복구 절차, 11절 결정 결과, 12절 구현 범위 요약 | AA | DEC-036, DEC-037, DEC-038, DEC-039 (AQ-22는 PM 확인 대기) |
| 2026-12-11 | **DEC-043·DEC-044 반영(REVIEW A-1·A-2 해소)**: 5.6 비밀번호 허용 문자(ASCII 0x21~0x7E, 공백 불허)·문자 분류·길이 단위(코드 포인트)·무정규화 명시, BCrypt 72바이트 미초과 근거, 적용 범위(API·초기 admin·복구 모드). 5.3 초기 admin 환경변수에 같은 정책 적용(비ASCII·공백 → 기동 중단). 5.7.2·5.7.3 복구 모드 검증 범위·규칙 위반 메시지 변경. 7절 `/api/**` 프레임워크 오류 행 추가(오류 코드 4개). 9절 비밀번호 행 갱신·결정 반영 기재. 10.2·10.3 규칙 참조 갱신. 3.1 `common/util`·`common/config` 패키지 추가(REVIEW RV-004 PL 승인 사항 반영 — 구조 변경 아님) | AA | DEC-043, DEC-044 (3.1은 RV-004) |
| 2026-12-11 | **구현 반영·명확화(설계 변경 없음, REVIEW RV-008·RV-010 AA 통보)**: 3.1 `common/security`에서 `JsonLoginFilter/Handler` 삭제(로그인은 `AuthController`+`AuthService`), `SecurityErrorResponder`·`SessionUser` 추가, `common/error`에 `FieldValidationException`, `common/util`에 `RequestPaths` 추가 및 주석. 10.1 `SERVER_FORWARD_HEADERS_STRATEGY` 행 추가, **10.4 리버스 프록시 사용 시 설정 신설**(클라이언트 IP·`XSRF-TOKEN` `Secure` 영향, OP-1 기재 대상 — RV-004 (d)·RV-008-2), 8.2 참조 추가. REVIEW A-5~A-7은 PM 결정 대기로 미반영(→ **해소**: 아래 DEC-045~DEC-047 반영 행) | AA | 구현 반영(RV-008 PL 승인), 운영 명확화 |
| 2026-12-11 | **DEC-045~DEC-047 반영(REVIEW A-5~A-7 해소)**: 5.6 로그인 빈 값 처리 문언을 API_SPEC 6.1과 일치(하나라도 빈 값이면 400, 빈 필드만 `fieldErrors`, 아이디 = 정규화 후 빈 값·null, 비밀번호 = `""`·null만, 공백뿐 → 401, 계정 존재 여부 비노출) 및 5.2 2항 반영(DEC-045). 5.4 화면 흐름에 SCREEN_DESIGN 4절 이동 규칙 참조(DEC-046). 1절 캐시 정책 표 신설 — ① 서버 데이터 캐시 미적용(AQ-04) / ② `/assets/**` `Cache-Control: max-age=31536000, immutable` / ③ `index.html`·`/`·SPA 경로·해시 없는 루트 파일·`/api/**`는 Spring Security 기본 유지, TASK-018 실측. 11절 AQ-04 행 대상 표기(DEC-047). **명확화**: 5.7.4 복구 감사 로그 레벨을 8.2절과 일치(성공 WARN, 실패 ERROR — 설계 변경 없음) | AA | DEC-045, DEC-046, DEC-047 (5.7.4는 명확화) |
