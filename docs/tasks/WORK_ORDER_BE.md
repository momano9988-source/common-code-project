# 작업 지시서 — 백엔드 (개발자1, dev-backend)

| 항목 | 내용 |
|---|---|
| 작성 | PL, 2026-12-10 |
| 대상 TASK | TASK-001, 003, 004, 005, 006, 007, 008, 009, 010, 011, 018, 020 |
| 기준 | 설계서 5종 승인본(DEC-033~DEC-039), 요구사항 기준선 v1.1 |
| 목록·상태·결과 보고 | `docs/tasks/TASKS.md` (공통 완료 기준 4절, 착수 전제 5절, 결과 보고 6절) |

- 이 지시서는 설계서를 **대체하지 않는다**. 각 TASK의 "읽을 설계" 절을 먼저 읽고, 지시서와 설계서가 다르면 설계서를 따르고 결과 보고에 "PL 확인 필요"로 적는다.
- 작업 범위는 `backend/`뿐이다. `frontend/`는 읽기만 한다(TASK-018 빌드 연계).
- 비밀번호·해시·DB 비밀번호 **값**은 소스·설정·테스트·로그·문서·커밋 어디에도 두지 않는다(DEC-028, TECH_STACK 8.1). 테스트는 실행 시 임의 값을 생성한다.

---

## 0. PL 지정 사항 (ARCHITECTURE 3.1에서 PL에 위임된 값)
| 항목 | 지정값 | 비고 |
|---|---|---|
| 기본 패키지 `{기본패키지}` | `com.ccm` | 고객사 도메인 미확인으로 프로젝트 약칭(ccm = common code management) 사용. 고객 명명 규칙이 확인되면 TASK-003 착수 전까지만 변경(PL 지시) |
| 메인 클래스 | `com.ccm.CommonCodeApplication` | ARCHITECTURE 3.1 |
| Gradle 프로젝트 | `rootProject.name = "ccm"`, `group = "com.ccm"`, `version = "0.1.0"` | |
| 배포본 파일명 | `ccm-0.1.0.jar` (`bootJar` 산출물, plain jar 비활성) | 운영 안내서(OP-1)의 `<배포본>.jar` |
| 서버 포트 | 8080(기본값 유지) | 프론트 Vite 프록시 대상 |
| 프로파일 | 기본(운영) / `local`(개발 PC) / 테스트는 Testcontainers | |
| 개발 DB | `backend/compose.yaml`, DB명·사용자명 `ccm`, 비밀번호는 `backend/.env`의 `CCM_DEV_DB_PASSWORD`(커밋 금지) | 6절 TECH_STACK |

---

## TASK-001 백엔드 프로젝트 골격 (1차 착수 대상 — 상세)

**설계 단위**: BE-1(프로젝트 생성 부분), BE-2(스키마·통합 테스트 기반) / **REQ**: REQ-005 / **선행**: 없음 / **공수**: 1.5인일
**착수 전제**: TASKS.md 5절 E-1(JDK 25), E-3(Docker 데몬). 미해소 시 착수하지 말고 PL에 보고.

### 1. 읽을 설계
- TECH_STACK.md 2절(백엔드 버전), 3절(PostgreSQL 18.x), 6절(개발·테스트 환경), 8.1·8.2절(코딩 규칙), 9절(버전 출처)
- ARCHITECTURE.md 1절(시스템 구성), 3.1절(패키지 구조), 8.1절(로그 설정 — 설정 키만 이번에 준비)
- DB_DESIGN.md 4절(DDL — **그대로** 사용), 2절·3절(제약 의도)

### 2. 작업 내용
1. **Gradle**
   - Gradle Wrapper **9.x 최신 패치**(확인 시점 9.9.3) 생성, Kotlin DSL(`build.gradle.kts`, `settings.gradle.kts`).
   - Java toolchain **25**. Spring Boot 플러그인 **4.2.x 최신 패치**, 의존성 관리는 Boot BOM.
   - 의존성(이번 TASK): Spring Web MVC, Spring Data JPA, Validation, Flyway(+`flyway-database-postgresql`), PostgreSQL JDBC, 테스트(`spring-boot-starter-test`, Boot Testcontainers 지원, Testcontainers PostgreSQL).
     - Boot 4.x는 스타터·자동구성 모듈이 세분화되어 있다. 좌표는 Boot 4.2 공식 문서 기준으로 고른다.
     - **Spring Security 스타터는 이번에 넣지 않는다**(TASK-005에서 추가 — 기본 생성 비밀번호가 로그에 출력되는 것 방지).
     - Lombok 미사용(TECH_STACK 2절), springdoc 등 7절 미적용 기술 추가 금지.
   - 테스트는 JUnit Platform. `./gradlew build`가 테스트 포함 성공해야 한다.
2. **패키지 골격**: `com.ccm` 아래 ARCHITECTURE 3.1의 패키지(`common/*`, `code/*`, `account/*`)를 만든다(빈 패키지는 `package-info.java`로 유지 가능). `CommonCodeApplication`은 일반 기동만(복구 모드 분기는 TASK-008).
3. **설정 파일** (`src/main/resources/`)
   - `application.yml`(공통): 
     - `spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.open-in-view=false`
     - Flyway 활성, 위치 `classpath:db/migration`
     - DB 접속은 Spring Boot 표준 환경변수(`SPRING_DATASOURCE_URL/USERNAME/PASSWORD`)로 주입 — **yml에 비밀번호 값·기본값을 두지 않는다**
     - 시간대: API 직렬화 기준 Asia/Seoul(상세 구현은 TASK-003)
   - `application-local.yml`: 개발 DB URL(`jdbc:postgresql://localhost:5432/ccm`)·사용자명, SQL 로그 허용(운영 프로파일에서는 끔 — ARCHITECTURE 8.1). 비밀번호는 환경변수.
4. **Flyway**: `db/migration/V1__init_schema.sql` = DB_DESIGN.md 4절 DDL **그대로**(테이블·제약·인덱스 이름 포함). 내용 변경·추가 금지(스키마 변경은 PM 승인 사항). 주석의 REQ-ID 유지.
5. **개발 DB**: `backend/compose.yaml` — PostgreSQL **18.x 최신 패치 태그 고정**(예: `postgres:18.<patch>`), 이름 있는 볼륨으로 데이터 영구 저장(DEC-010), 포트 5432, `POSTGRES_PASSWORD: ${CCM_DEV_DB_PASSWORD}`. `backend/.env.example`에는 **변수 이름만**(값 비움) 두고 `.env`는 `.gitignore`.
6. **통합 테스트 기반**: 공통 추상 클래스(예: `IntegrationTestSupport`) — Testcontainers PostgreSQL(compose와 **같은 이미지 태그**), `@ServiceConnection` 방식, 컨테이너 재사용(클래스 간 공유)으로 실행 시간 단축. H2 등 인메모리 DB 금지.
7. **저장소 파일**(`backend/` 안): `.gitignore`(`build/`, `.gradle/`, `.env`, `src/main/resources/static/`, IDE 파일), `.gitattributes`(텍스트 LF, `gradlew.bat`은 CRLF, `*.jar` binary — TECH_STACK 8.1. 저장소 루트 파일은 소유자 미정이므로 `backend/`에 둔다).
8. **README 대신** 실행 방법은 결과 보고에 적는다(개발 DB 기동, `--spring.profiles.active=local` 실행, 테스트 명령).

### 3. 테스트 (최소)
| 테스트 | 기대 | 관련 |
|---|---|---|
| 컨텍스트 기동(Testcontainers) | Flyway V1 적용 후 JPA `validate` 통과(엔티티 없음 단계에서는 기동만 확인) | REQ-005 |
| `flyway_schema_history`에 V1 성공 기록 | 1건, success | REQ-005 |
| `code_group.group_code` 소문자 INSERT | CHECK 위반(`ck_code_group_code`) | DEC-003 |
| `code_group` 같은 `group_code` 2회 INSERT | UNIQUE 위반(`uk_code_group_code`) | DB_DESIGN 2.1 |
| `code_group` `del_yn='Y'`인데 `deleted_at` NULL | CHECK 위반(`ck_code_group_del_info`) | AQ-17 |
| `code_detail` `del_yn='Y'`, `del_type` NULL | CHECK 위반(`ck_code_detail_del_info`) | DEC-014 |
| `account.login_id`에 대문자 또는 `#SYSTEM` | CHECK 위반(`ck_account_login_id`) | AQ-10 |
- 테스트는 JDBC(`JdbcTemplate`)로 직접 SQL 실행해도 된다(엔티티는 TASK-004·009에서 작성). 감사 컬럼 값으로 비밀정보를 쓰지 않는다.

### 4. 버전 확인 보고 (TECH_STACK 9절 — 기록은 AA가 한다)
결과 보고 6절 "확인 버전" 칸에 **실제 사용한 값**을 적는다. 개발자는 TECH_STACK을 수정하지 않는다.
| 항목 | 보고 내용 |
|---|---|
| JDK | 배포판·정확한 버전(`java -version` 출력) |
| Gradle Wrapper | 정확한 버전 |
| Spring Boot | 사용한 4.2.x 패치 |
| Boot 관리 버전 | Hibernate, Flyway, PostgreSQL JDBC, Testcontainers, JUnit Jupiter의 실제 해석 버전(`./gradlew dependencies` 또는 `dependencyInsight`) — TECH_STACK 2·6절 값과 다르면 표시 |
| PostgreSQL 이미지 | 고정한 태그(18.x) |
| Docker | `docker version` 서버 버전 |
- 승인 라인(Java 25, Boot 4.2.x, Gradle 9.x, PostgreSQL 18.x)과 맞지 않는 상황이면 **버전을 바꾸지 말고** "AA 확인 필요"로 보고하고 멈춘다.

### 5. 완료 기준 (DoD)
- [ ] `./gradlew build` 성공(위 테스트 전부 통과, 실행 출력 기준 통과 수 보고)
- [ ] `docker compose up -d`(backend/)로 개발 DB 기동 → `--spring.profiles.active=local`로 애플리케이션 기동 시 Flyway V1 적용 확인(로그 발췌 보고, 비밀정보 제외)
- [ ] 재기동 후 `flyway_schema_history`가 유지됨(영구 저장, DEC-010)
- [ ] V1 스크립트가 DB_DESIGN 4절과 동일(차이 없음을 보고 — 예: 비교 명령)
- [ ] 저장소에 비밀번호 값 없음: `.env` 미추적, `git grep -i password` 결과 설명
- [ ] 버전 확인 보고(4항) 기록
- [ ] TASKS.md 결과 보고 기록, 상태 "리뷰요청"

---

## TASK-003 백엔드 공통 기반

**설계 단위**: BE-1 / **REQ**: REQ-005, REQ-008, REQ-007(페이징) / **선행**: TASK-001 / **공수**: 2.0인일

### 읽을 설계
ARCHITECTURE 2.1·3.1·4·7·8절, API_SPEC 1.1~1.4·2절, TECH_STACK 8.1·8.2절

### 작업 내용
1. **응답 포맷**(`common/api`): `ApiResponse<T>(data, message)` — `message`는 값이 있을 때만 출력. `PageResponse<T>(items, page, size, totalElements, totalPages)`. `ErrorResponse` — `{ "error": { code, message, fieldErrors, details, traceId } }`, **해당 없는 필드는 `null`로 출력**(API_SPEC 1.4).
2. **오류 체계**(`common/error`): `ErrorCode` enum에 API_SPEC 2절의 **19개 코드 전부**(HTTP 상태·메시지 문구 일치). `BusinessException(ErrorCode[, details])`. `GlobalExceptionHandler`:
   - Bean Validation 실패 → 400 `VALIDATION_FAILED`, `fieldErrors[{field, reason}]`(reason은 API_SPEC 2절 "검증 사유 표준 문구")
   - 본문 해석 불가·타입 불일치 → 400 `BAD_REQUEST`
   - `BusinessException` → 정의된 상태·코드
   - 그 외 → 500 `INTERNAL_ERROR`, `traceId` 포함, 같은 값을 ERROR 로그에 기록. 응답에 스택·SQL·클래스명 금지(ARCHITECTURE 7절)
3. **페이징 요청 검증**(API_SPEC 1.3): `page` 기본 1·1 이상, `size` 기본 20·허용 10/20/50. 위반 → `VALIDATION_FAILED`(해당 필드, 사유 "허용되지 않은 값입니다."). 마지막 페이지 초과 → 200 빈 `items`. `totalElements=0`이면 `totalPages=0`. API-01·11·12에서 재사용할 공통 부품으로 만든다.
4. **입력 정규화·검색 유틸**(API_SPEC 1.1, 3.1):
   - 코드값: 앞뒤 공백 제거 + 대문자 변환 **후** 형식 검증(예: 요청 record의 compact constructor에서 정규화) — ARCHITECTURE 9절
   - 코드명·설명·비고: 앞뒤 공백 제거, 설명·비고 빈 문자열 → `null`
   - LIKE 검색어 이스케이프(`%`, `_`, 이스케이프 문자) — 코드값의 밑줄도 문자 그대로 검색
5. **시간**: `OffsetDateTime`을 ISO-8601 오프셋 포함·Asia/Seoul 기준으로 직렬화(예 `2026-12-10T14:03:00+09:00`). 테스트 가능한 `Clock` 빈 제공(트랜잭션 내 단일 시각 — ARCHITECTURE 6.1).
6. **로깅**(ARCHITECTURE 8절):
   - MDC `traceId`(요청마다 생성), `loginId`(비로그인 `-`; 로그인 값 설정은 TASK-005)
   - 로그 형식: 시각(ISO-8601 오프셋), 레벨, traceId, loginId, 메시지
   - 요청 로그 필터: `/api/**` 1건 1줄(메서드, URI+쿼리, 상태, ms). 정적 리소스 제외. **요청 본문 로깅 금지**
   - 파일 롤링: `logging.file.name` 기본 `logs/ccm.log`(환경변수 `LOGGING_FILE_NAME`로 변경), `max-file-size=100MB`, `total-size-cap=5GB`, `max-history=365`(**AQ-22 미결 — 권고안 (B) 기본값**, 결정되면 설정값만 변경)
   - `AuditLogger`(`common/audit`): `[AUDIT] {EVENT} key=value ...` 고정 키 형식 제공(8.2절 이벤트는 각 TASK에서 호출)
   - 운영 프로파일 SQL·바인딩 로그 끔
7. **SPA 포워드**: `/api/**`·정적 파일(확장자 있는 경로) 외 GET 요청 → `index.html` 포워드(ARCHITECTURE 1절).
8. `server.forward-headers-strategy`는 기본값을 두지 않고 환경변수(`SERVER_FORWARD_HEADERS_STRATEGY`)로 지정 가능하게 둔다(고객 인프라 맞춤 — OP-1 기재 대상). 결과 보고에 적는다.

### 테스트
- 오류 응답 형식(필드 5개, null 처리), 19개 ErrorCode의 상태·메시지(API_SPEC 2절 표와 대조)
- 검증 실패 → `fieldErrors`, 잘못된 JSON → `BAD_REQUEST`, 예외 → 500 + `traceId` 로그 일치
- 페이징: page 0, size 15, page 문자열, 초과 페이지, 0건
- 정규화(공백·소문자 코드값, 빈 설명→null), LIKE 이스케이프(`%`, `_`)
- 시각 직렬화 형식, 요청 로그 1줄·본문 미기록, SPA 포워드(`/codes` → index.html, `/api/x`·`/assets/a.js`는 포워드 안 함)

### 완료 기준
공통 DoD + 위 테스트 통과. 테스트용 컨트롤러는 `src/test`에만 둔다.

---

## TASK-004 계정 공통 부품 (PasswordPolicy 선행)

**설계 단위**: BE-3의 선행 부품 / **REQ**: REQ-011, REQ-012, REQ-014 / **선행**: TASK-001 / **공수**: 1.0인일

### 읽을 설계
ARCHITECTURE 3.1(마지막 문단), 5.6, 9절 / DB_DESIGN 3.3, 3.3.1, 4절(account) / API_SPEC 2절(아이디·비밀번호 사유 문구)

### 작업 내용
1. **`PasswordPolicy`**(`account/service`): 8~64자, 영문 1자 이상, 숫자 1자 이상(DEC-022, AQ-10). **API(18·20·21), 초기 admin(TASK-006), 복구 기동 모드(TASK-008)가 모두 이 클래스 하나를 사용**한다. Bean Validation 제약(예: `@ValidPassword`)도 내부적으로 이 클래스를 호출한다(규칙 중복 구현 금지). 위반 사유 문구는 API_SPEC 2절 "비밀번호" 문구.
   - 해석(설계 문언 그대로): "영문" = `A-Z`/`a-z`, "숫자" = `0-9`, 길이 = 문자 수, 그 외 문자는 제한하지 않음. **AA 확인 요청 중(비차단)** — 다른 답이 오면 이 클래스만 수정.
2. **아이디 정규화**: 앞뒤 공백 제거 → 소문자 변환(`Locale.ROOT`) → `^[a-z0-9]{4,20}$` 검증. 로그인·계정 등록·경로 변수·복구 모드 공통(ARCHITECTURE 5.6).
3. **`Account` 엔티티**(`account/domain`): DB_DESIGN 3.3 매핑. 비밀번호 변경은 DB_DESIGN **3.3.1 표의 행별 도메인 메서드**로만 한다:
   | 메서드(예) | `pw_change_required` | `credential_version` | `pw_changed_at` | `updated_by` |
   |---|---|---|---|---|
   | 생성(초기 admin / API-20) | Y | 0 | now | `#SYSTEM` / 등록 관리자 (created_by 동일) |
   | 본인 변경(API-18, API-21 본인) | N | +1 | now | 본인 |
   | 타인 변경(API-21 타인) | Y | +1 | now | 변경 관리자 |
   | 복구 재지정(REQ-014) | Y | +1 | now | `#SYSTEM` (created_* 유지) |
4. **`AccountRepository`**: `login_id` 조회, `login_id` 잠금 조회(`PESSIMISTIC_WRITE`), 전체 잠금 조회(계정 삭제용, ARCHITECTURE 6.7), 건수.
5. **PasswordEncoder 빈**: `DelegatingPasswordEncoder`(저장값 `{bcrypt}` 접두어). 이 단계에서는 `spring-security-crypto`만 추가해도 된다.
6. 예약값 `#SYSTEM` 상수 1곳 정의.

### 테스트
- `PasswordPolicy` 경계값: 7/8/64/65자, 영문만, 숫자만, 빈 값·null — **테스트 입력은 코드로 생성**(예: 반복 문자 조합). 실제 비밀번호처럼 보이는 문자열 상수 금지
- 아이디 정규화: 앞뒤 공백·대문자 → 소문자, 3자/21자/특수문자 거부
- 엔티티 메서드 4종의 컬럼 변화(3.3.1 표 대조)
- 리포지토리(Testcontainers): 저장·조회, 해시가 `{bcrypt}`로 시작, 잠금 조회 동작

---

## TASK-005 인증·보안

**설계 단위**: BE-3 / **REQ**: REQ-012, REQ-011, REQ-008 / **API**: API-15~18 / **선행**: TASK-003, TASK-004 / **공수**: 3.0인일

### 읽을 설계
ARCHITECTURE 5.1~5.6, 7, 8.2절 / API_SPEC 1.1, **1.5**, 2, 6절 / TECH_STACK 4절

### 작업 내용
1. `spring-boot-starter-security` 추가. `SecurityConfig`:
   - 접근 규칙 = ARCHITECTURE **5.1 표 그대로**(정적 리소스·SPA 경로 허용, 로그인·로그아웃 허용, `me`·`password`는 로그인 필요, 그 외 `/api/**` 로그인 + 변경 강제 검사)
   - 미인증 → 401 `AUTH_UNAUTHENTICATED` **JSON**(리다이렉트·로그인 폼·HTTP Basic 금지)
2. **CSRF(API_SPEC 1.5)**: 쿠키 `XSRF-TOKEN`(HttpOnly 아님) 발급, 헤더 `X-XSRF-TOKEN` 검증. 모든 POST/PUT/DELETE(**로그인·로그아웃 포함**). `GET /api/auth/me`는 **200·401 무관하게** 토큰 쿠키가 없으면 발급. SPA가 쿠키 값을 **그대로** 헤더에 넣는 방식으로 동작해야 한다(Spring Security 7의 토큰 처리 방식 확인). 오류 → 403 `AUTH_CSRF_INVALID`.
3. **세션**: 무활동 30분, 쿠키 `HttpOnly`·`SameSite=Lax`, `Secure`는 기본 true·`local` 프로파일만 false. 로그인 성공 시 세션 ID 재발급(세션 고정 방지). 세션 속성: `accountId`, `loginId`, `passwordChangeRequired`, `credentialVersion`.
4. **API-15 로그인**: 아이디 정규화 후 조회 → BCrypt 비교. 빈 값 → 400 `VALIDATION_FAILED`(형식 규칙 검증 안 함). 실패는 아이디 존재와 무관하게 401 `AUTH_LOGIN_FAILED`. 이미 로그인 상태면 기존 세션 폐기 후 새로 로그인. 응답 `{loginId, passwordChangeRequired}`.
5. **API-16 로그아웃**: 세션 무효화·쿠키 삭제, 항상 204(비로그인 포함).
6. **API-17 me**: 200 `{loginId, passwordChangeRequired}` / 401.
7. **`AccountSessionValidationFilter`**(5.5): 세션이 있으면 매 요청 `accountId`로 계정 조회 → 없음 또는 `credential_version` 불일치 → 세션 무효화 + 401 `AUTH_UNAUTHENTICATED`. **필터 순서: 세션 검증 → 변경 강제 검사**.
8. **`PasswordChangeRequiredFilter`**(5.4): 세션 플래그 Y이면 `me`·`password`·`logout` 외 `/api/**`에 403 `AUTH_PASSWORD_CHANGE_REQUIRED`.
9. **API-18 본인 비밀번호 변경**: 처리 순서 ARCHITECTURE 5.4 — 현재 비밀번호 확인(`AUTH_CURRENT_PASSWORD_MISMATCH`) → `PasswordPolicy`(`VALIDATION_FAILED`, field `newPassword`) → 현재와 동일 불허(`AUTH_PASSWORD_SAME_AS_CURRENT`) → 엔티티 "본인 변경" 메서드 → **같은 요청 안에서 세션의 플래그 해제·`credentialVersion` 갱신**(본인 세션 유지, 다른 세션은 무효). 응답 message "비밀번호가 변경되었습니다."
10. **`CurrentUser`**: 세션의 `loginId` 제공(감사 컬럼용, TASK-009~011·007 사용). MDC `loginId` 설정.
11. **감사 로그**(8.2): 로그인 성공 INFO / 실패 WARN(정규화 아이디, 클라이언트 IP), 로그아웃·세션 무효화(사유) INFO, 비밀번호 강제 변경 완료 INFO. 비밀번호·세션 ID·CSRF 토큰 로그 금지.

### 테스트 (통합, Testcontainers + MockMvc)
- 5.1 표의 **모든 칸**(3가지 상태 × 경로 5종)
- CSRF: 헤더 누락·불일치 → 403 `AUTH_CSRF_INVALID`(로그인·로그아웃 포함), `me` 401 응답에도 `XSRF-TOKEN` 쿠키 발급
- 로그인: 대문자 아이디 성공(소문자 변환), 없는 아이디·틀린 비밀번호 동일 응답, 빈 값 400, 세션 ID 변경
- 세션 무효: 계정 행 삭제 후 요청 → 401, `credential_version` 변경 후 → 401
- API-18: 오류 3종, 성공 후 같은 세션 유지·플래그 해제·다른 세션 401
- 세션 만료 설정 30분·쿠키 속성 확인
- 계정·비밀번호는 테스트 안에서 임의 생성(TASK-004 부품 사용)

---

## TASK-006 초기 admin 생성

**설계 단위**: BE-4 / **REQ**: REQ-011, REQ-012 / **선행**: TASK-004, TASK-003 / **공수**: 1.0인일

### 읽을 설계
ARCHITECTURE **5.3**, 8.2, 8.4, 10.1·10.2절 / DB_DESIGN 3.3.1(초기 admin 행)

### 작업 내용
1. `InitialAdminInitializer`: **일반 기동 시에만**(복구 기동 모드에서는 실행 안 함 — TASK-008에서 분기 연결).
2. account 0건일 때만: 환경변수 `CCM_INITIAL_ADMIN_PASSWORD` 읽기 → `PasswordPolicy` 통과 시 `admin` 생성(엔티티 "생성" 메서드, `#SYSTEM`, `pw_change_required=Y`).
3. **미지정·규칙 위반 → 기동 중단**(컨텍스트 기동 실패로 프로세스 종료). 오류 로그에는 원인만, **값은 출력하지 않는다**.
4. 계정이 있고 환경변수가 남아 있으면 WARN "초기 admin 비밀번호 환경변수가 남아 있습니다. 제거하세요."(값 미출력), 동작 영향 없음.
5. 감사 로그 WARN(`#SYSTEM`, 결과).
6. **기존·이후 통합 테스트 영향**: 이 TASK 이후 계정 0건으로 기동하는 모든 `@SpringBootTest`가 실패할 수 있다. 통합 테스트 기반(TASK-001)에서 **실행 시 생성한 임의 값**을 설정값으로 주입하도록 보완한다(값을 파일에 기재 금지).

### 테스트
- 0건 + 미지정 → 기동 실패, 0건 + 규칙 위반 → 기동 실패(로그에 값 없음 — 출력 캡처로 확인)
- 0건 + 유효 → admin 1건, 컬럼 값 3.3.1 일치, 해시 `{bcrypt}`
- 계정 있음 → 아무것도 하지 않음, 계정 있음 + 환경변수 → WARN 1회·값 미출력
- admin 삭제 후(다른 계정 존재) 재기동 → 재생성 안 함

---

## TASK-007 계정 관리 API

**설계 단위**: BE-5 / **REQ**: REQ-011 / **API**: API-19~22 / **선행**: TASK-005 / **공수**: 2.0인일

### 읽을 설계
API_SPEC **7절** / ARCHITECTURE 5.4, 5.5, **6.7**, 8.2 / DB_DESIGN 3.3.1

### 작업 내용
1. **API-19 목록**: 페이징 없음, `loginId` 오름차순, `self`(로그인 본인), `passwordChangeRequired`, 감사 필드. 비밀번호·해시 미포함.
2. **API-20 등록**: 아이디 정규화·형식, `PasswordPolicy`, 중복 → 409 `ACCOUNT_ID_DUPLICATE`(동시 등록 UNIQUE 위반도 409로 변환). 생성 시 `pw_change_required=Y`(DEC-037), 등록자·수정자 = 로그인 관리자. 201 `Account`, message "계정이 등록되었습니다."
3. **API-21 비밀번호 변경**: 경로 `{loginId}` 정규화. 대상 = 본인이면 `currentPassword` **필수**(누락 → `VALIDATION_FAILED`, 불일치 → `AUTH_CURRENT_PASSWORD_MISMATCH`), 타인이면 무시. `PasswordPolicy`, 대상 계정 현재 비밀번호와 동일 → `AUTH_PASSWORD_SAME_AS_CURRENT`(본인·타인 모두). 본인 → "본인 변경"(N, 현재 세션 갱신 유지), 타인 → "타인 변경"(Y, 대상 세션 무효). 없음 → 404 `ACCOUNT_NOT_FOUND`.
4. **API-22 삭제**: 계정 행 전체 잠금 후 검사 순서 **404 → 본인 409 `ACCOUNT_DELETE_SELF` → 마지막 1개 409 `ACCOUNT_DELETE_LAST`**(admin도 동일), 물리 삭제, 204.
5. 감사 로그(8.2): 수행자, 대상 아이디, 본인/타인 구분.

### 테스트
- 각 API 정상·오류 코드 전부, 대문자 아이디 등록 → 소문자 저장, 삭제 후 같은 아이디 재등록 가능
- 타인 변경 후 대상 계정 기존 세션 401, 다음 로그인 `passwordChangeRequired=true`
- 본인 변경 후 현재 세션 유지·`passwordChangeRequired=false`
- 계정 2개에서 서로 동시 삭제(병렬 실행) → 정확히 1건만 삭제, 계정 0건 불가
- 응답 JSON에 `password`·`hash` 문자열 키 없음

---

## TASK-008 비밀번호 복구 기동 모드 (REQ-014, 백엔드 전용)

**설계 단위**: BE-6 / **REQ**: REQ-014 / **API**: 없음 / **선행**: TASK-004, TASK-003 / **공수**: 1.5인일
- 프론트 작업 없음(SCR-002 재사용). QC는 프로세스 실행 기준으로 검증한다(ARCHITECTURE 12.3).

### 읽을 설계
ARCHITECTURE **5.7 전체**, 5.3(일반 기동과의 분리), 8.2, 10.3 / DB_DESIGN 3.3.1(복구 행), 7절

### 작업 내용
1. `CommonCodeApplication`의 실행 인자 검사(Spring 기동 **전**):
   - 인자 이름에 `recovery.password`(대소문자 무관) 포함 → 메시지 출력, 종료 코드 1
   - **실행 인자**에 `--ccm.recovery.login-id`가 있을 때만 복구 모드. 같은 이름의 환경변수·설정 파일 값은 무시
2. 복구 모드: **웹 서버 없이** 기동(HTTP 포트 미사용), `InitialAdminInitializer` 실행 안 함, Flyway는 일반과 동일. `PasswordRecoveryRunner` → `PasswordRecoveryService` 실행 후 **프로세스 종료**(종료 코드 반환).
3. 처리 순서 5.7.2(1 트랜잭션): 아이디 정규화·형식 → `CCM_RECOVERY_PASSWORD` 존재 → `PasswordPolicy` → `login_id` 잠금 조회 → 없으면 실패(**계정 생성 안 함**) → 엔티티 "복구 재지정" 메서드 → 감사 로그·콘솔 출력.
   - 현재 비밀번호와 같은지 검사(AQ-09)는 **하지 않는다**(5.7.2). 계정 수 조건 없음.
4. 메시지·종료 코드: **5.7.3 표 문구 그대로**(7가지 경우). 비밀번호 값·해시는 어떤 출력에도 없음.
5. 감사 로그: `[AUDIT] PASSWORD_RECOVERY result=SUCCESS|FAILURE loginId=… osUser=… host=… reason=…`. 레벨은 ARCHITECTURE 8.2 표(성공 WARN / 실패 ERROR)를 따른다 — 5.7.4 문언("WARN 레벨")과 차이가 있어 **AA 확인 요청 중(비차단)**.
6. 일반 기동 시 `CCM_RECOVERY_PASSWORD`가 설정되어 있으면 WARN "복구용 비밀번호 환경변수가 남아 있습니다. 제거하세요."(값 미출력).
7. 테스트 가능성: 환경변수 읽기를 주입 가능한 부품으로 분리하되, **운영 코드에서 값의 출처는 환경변수뿐**이어야 한다.

### 테스트
- 5.7.3 표 7가지 경우 각각: 종료 코드·메시지 문구
- 성공 후 DB: 해시가 새 값과 일치(encoder 검증), `pw_change_required=Y`, `credential_version+1`, `updated_by='#SYSTEM'`, `created_*` 불변
- 계정 없음 → 계정 생성 안 됨(건수 불변), 실패 시 롤백
- 복구 모드에서 웹 서버 미기동·초기 admin 미실행(계정 0건 DB에서 복구 실행 → 실패, 0건 유지)
- 출력·로그에 비밀번호 값 미포함(출력 캡처)
- 일반 기동 + `CCM_RECOVERY_PASSWORD` 설정 → WARN
- (연계) 복구 후 운영 서비스의 기존 세션이 401이 되는 것은 TASK-005의 `credential_version` 검증으로 보장 — 통합 테스트 1건으로 확인

---

## TASK-009 그룹코드 API

**설계 단위**: BE-7 / **REQ**: REQ-001-1, REQ-002-1, REQ-003-1, REQ-004-1, REQ-006, REQ-007, REQ-008 / **API**: API-01~05 / **선행**: TASK-005 / **공수**: 3.0인일

### 읽을 설계
API_SPEC 1, **3절** / ARCHITECTURE **6.1~6.4, 6.6**, 8.2, 9절 / DB_DESIGN 2, 3.1, 3.2, 5절

### 작업 내용
1. 엔티티 `CodeGroup`, `CodeDetail`(연쇄 처리용), `DeleteType`. 상태 전이 메서드(delete/restore/overwrite)는 도메인에 둔다.
2. **API-01 목록**: 조건 `groupCode`(대문자 변환 후 부분 일치), `groupName`(ILIKE), `detailName`(사용 중 상세 EXISTS, ILIKE), `useYn`(생략 시 전체), 빈 문자열 = 조건 없음, AND, LIKE 이스케이프(TASK-003). 삭제 그룹 제외. 정렬 `sortOrder` → `groupCode`. `detailCount` = 사용 중 상세 수(N+1 쿼리 금지). 페이징 1.3절.
3. **API-02 단건**: 없음·삭제 → 404 `GROUP_NOT_FOUND`.
4. **API-03 등록**(6.3): 정규화·검증 → 같은 코드 행 잠금 조회 → 신규 201(`restored:false, restoredDetailCount:0`, "등록되었습니다.") / 사용 중 409 `GROUP_CODE_DUPLICATE` / 삭제 → 입력값 덮어쓰기 복원 + `G` 하위 복원(같은 트랜잭션·같은 시각), 등록자·등록일시 유지·수정자·수정일시 갱신, 200 `restored:true`, 메시지(n=0이면 뒷문장 생략). 동시 신규 INSERT UNIQUE 위반 → 409.
5. **API-04 수정**: 본문의 `groupCode` 무시, 전체 덮어쓰기, 없음·삭제 → 404. message "수정되었습니다."
6. **API-05 삭제**(6.4): 그룹 잠금·사용 중 확인 → 그룹 삭제 + **사용 중 상세만** `G` 벌크 UPDATE(같은 삭제일시·삭제자, `S`는 변경 안 함), `updated_*` 변경 안 함, 벌크 후 영속성 컨텍스트 clear. 응답 `{groupCode, cascadedDetailCount}`, 메시지 규칙.
7. 감사 컬럼: `CurrentUser`. 감사 로그: 삭제·재등록 복원(수행자, 대상, 건수).

### 테스트
- 검색: 각 조건 단독·조합, 부분 일치, 대소문자 무시(코드명), `_`·`%` 문자 그대로 검색, 삭제 그룹 미표시, 정렬, 페이징 경계, `detailCount`
- 등록 3분기 + 복원 시 `S`는 삭제 유지·`G`만 복원, 감사 필드 유지/갱신, 메시지 문구
- 동시 신규 등록 2건(병렬) → 201 1건 + 409 1건
- 삭제: `G`/`S` 구분, 삭제 정보 기록, `updated_*` 불변, 불변식(ARCHITECTURE 6.2: `G` 상세의 그룹은 삭제 상태)
- 수정: 덮어쓰기, 삭제된 그룹 404

---

## TASK-010 상세코드 API

**설계 단위**: BE-8 / **REQ**: REQ-001-2, REQ-002-2, REQ-003-2, REQ-004-2, REQ-006, REQ-008 / **API**: API-06~10 / **선행**: TASK-009 / **공수**: 2.0인일

### 읽을 설계
API_SPEC **4절** / ARCHITECTURE 6.3(상세코드 등록), 6.4, 6.6

### 작업 내용
1. **API-06 목록**: 그룹 단위 전체(페이징 없음), 삭제 제외, 사용·미사용 모두, 정렬 `sortOrder` → `detailCode`, 쿼리 파라미터 없음. 그룹 없음·삭제 → 404 `GROUP_NOT_FOUND`. 응답 `{ items }`.
2. **API-07 단건**: 404 `GROUP_NOT_FOUND` / `DETAIL_NOT_FOUND`.
3. **API-08 등록**: 그룹 없음·삭제 → 404 `GROUP_NOT_FOUND`(삭제된 그룹의 상세 재등록 복원 불가, DEC-025). 신규 201 / 중복 409 `DETAIL_CODE_DUPLICATE` / 삭제(`S`) → 입력값 덮어쓰기 복원 200, 메시지 문구.
4. **API-09 수정**: `detailCode` 무시, 404 2종.
5. **API-10 삭제**: `del_type='S'`, 삭제 정보, 응답 `{groupCode, detailCode}`, "삭제되었습니다."

### 테스트
각 API 정상·오류, 삭제 그룹 하위 등록 시도 404, 재등록 복원 감사 필드, 그룹 간 같은 상세코드 허용, 동시 신규 등록 409

---

## TASK-011 삭제 코드 조회·일괄 복원 API

**설계 단위**: BE-9 / **REQ**: REQ-013, REQ-008 / **API**: API-11~14 / **선행**: TASK-010 / **공수**: 2.5인일

### 읽을 설계
API_SPEC **5절(특히 5.3·5.4 오류 우선순위)** / ARCHITECTURE 6.4, **6.5** / DB_DESIGN 5절

### 작업 내용
1. **API-11**: 삭제 그룹, 조건 `groupCode`·`groupName` 부분 일치, 정렬 `deletedAt` desc → `groupCode`, `cascadedDetailCount`(= 해당 그룹의 `G` 상세 수), 페이징.
2. **API-12**: 삭제 상세(그룹 연동 포함), 조건 3종, `groupDeleted`, `deleteType`, 정렬 `deletedAt` desc → `groupCode` → `detailCode`.
3. **API-13 그룹 일괄 복원**: 1~100건(위반 → `VALIDATION_FAILED`, 사유 "1~100건을 선택하세요."), 중복 1건 처리, 코드값 정규화. **전부 PK 오름차순 잠금·검증 후** 하나라도 무효 → 409 `RESTORE_TARGET_INVALID` + `details[{groupCode, reason}]`, **아무것도 복원 안 함**. 성공 시 그룹 + `G` 하위 복원(수정자·수정일시 갱신, 삭제 정보 초기화), 응답 `{restoredGroupCount, restoredDetailCount}`, 메시지(m=0이면 괄호 생략).
4. **API-14 상세 일괄 복원**: 같은 건수·중복 규칙. 그룹 삭제 상태 항목 → `DETAIL_GROUP_DELETED`, 그 외 무효 → `RESTORE_TARGET_INVALID`, **섞이면 `DETAIL_GROUP_DELETED` 우선 + details에 두 종류 모두**(API_SPEC 5.4). 성공 `{restoredDetailCount}`.
5. 감사 로그: 복원(수행자, 대상, 건수).

### 테스트
- 목록 조건·정렬·`cascadedDetailCount`·`groupDeleted`
- 일괄 복원 전체 성공 / 일부 무효 시 **DB 변경 0건** 확인 / 오류 우선순위·details 내용 / 중복 요청 / 0건·101건
- 복원 후 불변식 유지, `S` 하위 삭제 유지, 감사 필드(등록 유지·수정 갱신·삭제 정보 null)

---

## TASK-018 단일 배포본(JAR) 빌드

**설계 단위**: BE-1(프론트 빌드 결과 JAR 포함) / **REQ**: REQ-005(AS-05) / **선행**: TASK-002, TASK-003 / **공수**: 1.0인일

### 읽을 설계
ARCHITECTURE 1절, 3.1(`static/` 비고) / TECH_STACK 1절 AS-05, 5절(운영 서버 Node 불필요)

### 작업 내용
1. `backend/build.gradle.kts`에 프론트 빌드 연계 태스크: `../frontend`에서 `npm ci` → `npm run build`(산출물 `frontend/dist` — TASK-002가 보장) → 결과를 **빌드 산출 리소스의 `static/`** 으로 복사해 `bootJar`에 포함. `src/main/resources/static/`에 커밋하지 않는다.
2. 백엔드만 빠르게 빌드·테스트할 수 있도록 프론트 빌드 생략 옵션(예: `-PskipFrontend`)을 둔다. **기본 `bootJar`는 프론트 포함**.
3. `frontend/`의 파일은 수정하지 않는다. 프론트 빌드 명령·출력 경로가 맞지 않으면 PL에 보고.

### 테스트·확인
- JAR 안에 `static/index.html`, `static/assets/*` 존재 확인(자동 검사 태스크 또는 테스트)
- `java -jar ccm-0.1.0.jar`(local DB, 초기 admin 환경변수는 실행 셸에서만 지정) 실행 후: `/` → index.html, `/codes`(SPA 경로) → index.html, `/assets/…` 정적 파일, `/api/auth/me` → 401 JSON — 결과 보고에 확인 명령·상태 코드 기록(비밀정보 제외)

### 추가 (2026-12-11, DEC-047 — REVIEW A-7 해소)
- `/assets/**`만 `Cache-Control: max-age=31536000, immutable`. `index.html`·`/`·SPA 경로·해시 없는 루트 파일·`/api/**`는 Spring Security 기본 캐시 금지 헤더 유지(ARCHITECTURE 1절 "캐시 정책" 표). 구현 방식은 개발자 판단(보안 헤더 설정 또는 정적 리소스 핸들러 — `/assets/**`에 `Pragma`·`Expires` 캐시 금지 값이 남지 않게).
- 테스트: 경로별 응답 헤더 자동 테스트 + JAR 기동 실측 결과(`/`·`/codes`·`/index.html`·`/assets/*`·`/api/auth/me`의 `Cache-Control`·`Pragma`·`Expires`)를 결과 보고에 기록. RV-004-1·RV-004-3도 함께 보고.

---

## TASK-020 로그인 빈 값 400 반영 (DEC-045 — REVIEW A-5 해소)

**설계 단위**: BE-3 보완 / **REQ**: REQ-012 / **API**: API-15 / **선행**: TASK-005 / **공수**: 0.5인일

### 읽을 설계
API_SPEC **6.1**(빈 값 판정 표), ARCHITECTURE 5.2-2·5.6, DECISION_LOG DEC-045

### 작업 내용
1. `AuthController.login`: 아이디(누락·null·정규화 후 빈 값) **또는** 비밀번호(누락·null·`""`만 — 정규화 안 함) 중 하나라도 빈 값이면 **계정 조회 전에** 400 `VALIDATION_FAILED`. `fieldErrors`는 빈 필드만, 사유 "필수 입력 항목입니다."(둘 다 비면 2건).
2. 공백뿐인 비밀번호는 빈 값이 아니다 → 해시 비교 → 401 `AUTH_LOGIN_FAILED`. 형식 규칙 검증은 계속 하지 않는다.
3. 그 외 동작(세션 재발급, CSRF, 감사 로그, 72바이트 초과 입력 처리)은 변경하지 않는다.

### 테스트 (`AuthApiTest`)
- 기존 "한쪽만 빈 값 → 401" 테스트를 400 기대로 변경(빈 필드만 `fieldErrors`).
- **RV-008-1 흡수**: `{"password":"…"}`(loginId 누락), `{"loginId":null,…}`, `{"loginId":"…"}`(password 누락), `{"password":null,…}` → 각각 400(500 아님).
- 공백뿐 아이디 → 400, 공백뿐 비밀번호 → 401, 없는 아이디·있는 아이디에서 같은 400 본문, `"loginId": 123` → 400 `BAD_REQUEST`.

---

## 부록. 리뷰 시 PL 확인 항목 (미리 공개)
- API_SPEC 문구·필드·상태 코드 일치, ErrorCode 19종
- 트랜잭션 경계 = Service 메서드, 조회 `readOnly`, 잠금 순서(PK 오름차순)
- 엔티티 직접 반환 없음, DTO `record` (`XxxRequest`/`XxxResponse`)
- 비밀번호·해시·비밀정보 값 부재(소스·테스트·로그 출력)
- `@DisplayName`에 REQ-ID, 실행 결과 수치 보고
