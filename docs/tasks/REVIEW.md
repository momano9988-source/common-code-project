# 코드 리뷰 결과 (REVIEW)

| 항목 | 내용 |
|---|---|
| 작성 | PL |
| 대상 | `docs/tasks/TASKS.md`에서 상태가 "리뷰요청"인 TASK(및 개발자가 확인을 요청한 "보류" TASK) |
| 판정 | **승인** / **조건부 승인**(완료 처리하되 지정한 후속 시점까지 낮은 심각도 지적을 조치 — 조치 확인 시점을 지적 사항에 명시) / **수정요청** / **보류**(개발자 수정 사항이 아닌 PM·AA 결정 대기로 승인 불가) |

## 확인 기준
1. 설계서·API 명세 준수(ARCHITECTURE, DB_DESIGN, API_SPEC, SCREEN_DESIGN 승인본)
2. 코딩 규칙(CLAUDE.md 7절, TECH_STACK 8절), 작업 지시서(WORK_ORDER_BE/FE) 부록의 리뷰 확인 항목
3. 테스트 존재 및 통과 — PL이 빌드·테스트를 직접 실행한 결과를 근거로 판정
4. 비밀번호·해시·비밀정보 값 부재(DEC-028)

## 리뷰 이력
| 리뷰 ID | 일자 | TASK-ID | 판정 | 실행 근거(명령 / 결과) | 지적 사항 | 조치 확인 |
|---|---|---|---|---|---|---|
| RV-001 | 2026-12-10 | TASK-001 | **보류** | `./gradlew --no-daemon clean build` 실패 — 8건 중 7 통과 / 1 실패 / skip 0 | RV-001-1(높음, 설계 결함), RV-001-2(낮음), RV-001-3~4(참고) | RV-003에서 확인 |
| RV-002 | 2026-12-10 | TASK-002 | **승인** | typecheck·lint·build 성공, `npm test -- --run` 7 통과 / 0 실패 | RV-002-1~3(낮음, 후속 TASK-012에서 조치) | RV-006에서 해소 확인(2026-12-11) |
| RV-003 | 2026-12-10 | TASK-001 (재리뷰) | **승인** | `./gradlew --no-daemon clean build` 성공 — 11 통과 / 0 실패 / skip 0 | 신규 지적 없음 | RV-001-1·2 해소. RV-001-3 해소(2026-12-11, `backend/gradlew` 100755 커밋 확인), RV-001-4는 TASK-009·010 리뷰 시 확인 |
| RV-004 | 2026-12-11 | TASK-003 | **조건부 승인** | `./gradlew --no-daemon clean build` 성공 — 전체 94 통과 / 0 실패 / skip 0(14개 클래스) | RV-004-1(낮음), RV-004-2~3(참고), AA 결정 대기 1건(A-2) | RV-004-1은 TASK-018 리뷰 시 확인 |
| RV-005 | 2026-12-11 | TASK-004 | **조건부 승인** | RV-004와 같은 빌드 | 개발자 귀책 지적 없음. AA 결정 대기 1건(A-1, 높음 — 설계 결함) | A-1 반영은 TASK-005~008 리뷰 시 확인 |
| RV-006 | 2026-12-11 | TASK-012 | **조건부 승인** | typecheck·lint·build 성공, `npm test -- --run` 11 파일 **91 통과 / 0 실패**, `prettier --check` 통과 | RV-006-1~2(낮음), RV-006-3~4(참고), AA 결정 대기 3건(A-2~A-4) + 확인 1건(A-5) | RV-006-1은 TASK-014, RV-006-2는 TASK-013 리뷰 시 확인 |

---

## RV-004~006 공통: PL 재실행·확인 결과 (2026-12-11)

| 확인 | 결과 |
|---|---|
| 백엔드 `./gradlew --no-daemon clean build` (JDK Temurin 25.0.5, Docker 실행 중) | **성공**(1분 10초). 테스트 결과 XML 기준 **94 통과 / 0 실패 / skip 0** — SchemaMigration 11, Account 6, AccountConstraint 3, AccountRepository 8, LoginIdPolicy 3, PasswordPolicy 14, Paging 16, AuditLogger 4, JsonTimeAndSpa 4, ErrorCode 2, GlobalExceptionHandler 12, RequestLoggingFilter 5, InputNormalizer 3, LikeEscaper 3. `ccm-0.1.0.jar` 생성. 개발자 보고(94/94)와 일치 |
| 백엔드 로그 형식(빌드 출력) | `2026-12-11T09:31:04.773+09:00  INFO [-] [-] ...` — ISO-8601 오프셋, 레벨, traceId, loginId 순 |
| `@DisplayName` REQ-ID | TASK-003·004 테스트 전부 표기(누락 0건, `grep`) |
| 프론트 (Node v26.15.0) | `npm run typecheck` 성공(src·node 설정 둘 다), `npm run lint` 성공(비타입 규칙, DEC-042), `npm test -- --run` **11 파일 91 통과 / 0 실패**(stderr 경고 없음), `npm run build` 성공(`dist/index.html` + `dist/assets/index-*.js`, 번들에 msw·워커 문자열 없음), `prettier --check .` 통과. 개발자 보고와 일치 |
| RV-002-1 확인 | 임시 파일(`any`, `@ts-ignore` 포함)로 lint 실행 → `no-restricted-syntax`, `no-warning-comments` 2건 오류 검출. 확인 후 임시 파일 삭제 |
| RV-002-2·3 확인 | `tsconfig.json`은 `types: ["vite/client"]`, `include: ["src"]`, `tsconfig.node.json` 분리, `typecheck`·`build`가 둘 다 실행 / `.gitignore`에 `*.local`(`git check-ignore`로 `.env.mock.local` 제외 확인) — **RV-002-1~3 해소** |
| 비밀정보 | `backend/.env`의 개발 DB 비밀번호 값을 추적·미추적(비무시) 전체 파일과 `backend/logs/`에서 검색 → 0건. BCrypt 해시 형태(`$2a$` 등) 0건. `password = "..."` 형태 리터럴은 프론트 검증 문구 상수 1건뿐. 테스트의 해시 자리는 `placeholder-hash-n` 문자열(실제 해시 아님) |
| `.gitignore` | `backend/.env`, `backend/logs/`, `backend/build/`, `backend/.gradle/`, `frontend/dist/`, `frontend/node_modules/` 모두 무시됨(`git status --ignored`). 미추적 파일 중 커밋하면 안 되는 파일 없음 |
| 범위 | 개발자1 변경은 `backend/`만, 개발자2 변경은 `frontend/`만(+ TASKS.md 결과 보고 칸). `frontend/package-lock.json` 변경 없음(의존성 추가 없음 보고와 일치). `backend/gradlew` 실행 권한 100755 커밋됨(RV-001-3 해소) |

---

## RV-004 TASK-003 백엔드 공통 기반 — 조건부 승인

### 확인 결과
| 항목 | 결과 |
|---|---|
| 응답 포맷(API_SPEC 1.2·1.4) | `ApiResponse`의 `message`는 null이면 생략, `ErrorResponse`는 5개 필드를 항상 출력(null 포함) — 일치 |
| ErrorCode 19종(API_SPEC 2절) | 코드·HTTP 상태·메시지 글자 단위 대조 일치. 검증 사유 문구(`ValidationMessages`) 10종 일치 |
| 예외 처리(ARCHITECTURE 7절) | Bean Validation → `VALIDATION_FAILED`+`fieldErrors`, 본문 해석 불가·타입 불일치 → `BAD_REQUEST`, `BusinessException` → 정의 상태, 그 외 → 500 + `traceId`(응답·ERROR 로그 동일). 응답에 예외 메시지·SQL·클래스명 없음(테스트로 확인) |
| 페이징(1.3) | 기본값·허용값·`page<1`·`size` 외 값·문자열 page → `VALIDATION_FAILED`, 초과 페이지 빈 `items`, 0건 `totalPages=0` — 테스트 16건 |
| 정규화·LIKE | `strip()`으로 탭·줄바꿈 포함 공백 제거(RV-001-4 대응 부품), `%`·`_`·`\` 이스케이프 |
| 시간 | `spring.jackson.time-zone: Asia/Seoul` + `Clock` 빈(Asia/Seoul). UTC 값이 `+09:00`으로 직렬화됨을 테스트로 확인 |
| 로깅 | MDC `traceId`·`loginId`(`-`), `/api/**`만 1건 1줄(메서드·URI+쿼리·상태·ms), 본문 미기록, 롤링 100MB·5GB·365일(AQ-22 (B) 기본값) |
| `[AUDIT]` | 고정 키 `key=value`, 공백·따옴표·등호 값은 따옴표 처리, 제어 문자 제거(로그 주입 방지) |
| SPA | `/codes` 등 무확장자 경로 → index.html, `/` → forward, `/api/**`·없는 정적 파일 → 404 |
| 의존성 | `spring-boot-starter-webmvc-test`(테스트), `spring-security-crypto`(TASK-004). Security 스타터 없음 — 지시서 준수 |

### 지적 사항
| 번호 | 심각도 | 내용 | 조치 (담당 / 확인 시점) |
|---|---|---|---|
| RV-004-1 | 낮음 (보안 심층 방어) | `SpaWebConfig.SpaFallbackResolver.getResource(String, Resource)`가 `PathResourceResolver`의 같은 메서드를 재정의하면서 상위 구현이 하는 위치 검사(`checkResource` — 해석된 리소스가 `classpath:/static/` 아래인지 확인)를 건너뛴다. `ResourceHttpRequestHandler`의 경로 검사(`..` 등)가 앞에서 막으므로 현재 확인된 취약점은 아니지만 이중 방어가 사라진다 | dev-backend / **TASK-018 리뷰 시 확인**. 기존 파일은 `super.getResource(resourcePath, location)`로 먼저 찾고, null이고 API·확장자 경로가 아닐 때만 index.html을 돌려주도록 변경. 경로 이탈 요청(예: 인코딩된 `..`)이 index.html 또는 404로 끝나는 테스트 1건 추가 |
| RV-004-2 | 참고 | `GlobalExceptionHandler.toItem`은 바인딩 실패(타입 변환 실패)이면 필드와 관계없이 사유를 "허용되지 않은 값입니다."로 고정한다. 현재 모델 속성 바인딩은 `PageQuery`뿐이라 맞다 | dev-backend / TASK-009·011에서 검색 조건 객체에 문자열이 아닌 필드를 추가하면 사유 문구를 다시 확인 |
| RV-004-3 | 참고 | index.html 응답에 캐시 제어 헤더가 없다. 재배포 후 브라우저가 이전 index.html(이전 번들 참조)을 쓸 수 있다 | dev-backend / TASK-018에서 실제 JAR 기동 시 index.html·`/assets/*` 응답 헤더를 확인해 보고(변경이 필요하면 PL에 보고) |

### 개발자 확인 요청에 대한 PL 판단
| 요청 | 판단 |
|---|---|
| (c) 로그 시각 시간대: JVM 기본 시간대(오프셋 포함), JSON만 Asia/Seoul | **현행 유지 승인.** ARCHITECTURE 8.1의 요구는 "ISO-8601, 오프셋 포함"이며 충족한다. 오프셋이 있으므로 시각은 모호하지 않다. 운영 서버에서 로그를 Asia/Seoul로 보이게 하려면 OS·JVM 시간대(`TZ` 또는 `-Duser.timezone`) 설정으로 처리할 일이며 OP-1(운영 안내서) 기재 대상이다. 코드 변경 지시 없음 |
| ① SPA 포워드를 `/**` 리소스 리졸버로 구현 | **승인.** ARCHITECTURE 1절의 목적(새로고침 시 404 방지, `/api/**`·정적 파일 제외)을 충족하고 지시서 테스트(`/codes` → index.html, `/api/x`·`/assets/a.js` 미포워드)도 통과한다. 브라우저 입장에서 forward와 index.html 본문 응답은 같다. 단 RV-004-1 조치 |
| ② `common/util`, `common/config` 패키지 추가 | **승인.** `common` 하위 보조 패키지로 레이어 의존 방향(ARCHITECTURE 2.1)을 어기지 않는다. ARCHITECTURE 3.1 목록 반영은 AA에 통보(비차단, 아래 AA 통보 사항) |
| (b) 쿼리 파라미터 오류 구분: `@RequestParam` 누락·타입 불일치 → `BAD_REQUEST`, `PageQuery` 바인딩 실패(`page=abc`) → `VALIDATION_FAILED` | **승인.** API_SPEC 2절의 `BAD_REQUEST`("해석 불가 본문, 타입 불일치")와 1.3절(페이징 위반 → `VALIDATION_FAILED`+해당 필드), 지시서 테스트 항목("page 문자열")에 모두 맞는다. 화면은 `page` 필드 오류를 입력란이 아닌 일반 처리로 다루므로 영향 없음. 이 구분을 이후 API(TASK-007·009~011)에도 같게 적용한다 |
| (a) `/api/**` 404·405·415·406 오류 형식 | **AA 결정 대기**(A-2). PL은 판단하지 않는다 |
| (d) `SERVER_FORWARD_HEADERS_STRATEGY` 기본값 없음 | 지시서 8항대로. OP-1 기재 대상으로 기록 |
| (e) 테스트용 `src/test/resources/static/` | 이상 없음. 테스트 클래스패스에만 있고 `bootJar`에 포함되지 않는다. TASK-018의 JAR 검사에서 실제 프론트 산출물만 들어갔는지 함께 확인 |

---

## RV-005 TASK-004 계정 공통 부품 — 조건부 승인

### 확인 결과
| 항목 | 결과 |
|---|---|
| `PasswordPolicy` | 8~64자(코드 포인트 수), 영문 `A-Za-z`·숫자 `0-9` 각 1자 이상, 그 외 문자 무제한 — 지시서 1항의 문언 해석과 일치. `@ValidPassword`가 이 클래스를 호출(규칙 중복 없음) |
| 아이디 정규화 | `strip()` → `toLowerCase(Locale.ROOT)` → `^[a-z0-9]{4,20}$`. `@ValidLoginId`가 같은 클래스 사용 |
| `Account` 엔티티 | DB_DESIGN 3.3 컬럼·타입 매핑(`pw_change_required` Y/N 변환, `login_id`·`created_*` 수정 불가), JPA `validate` 통과. 3.3.1 표 4행(생성/본인/타인/복구)과 메서드별 컬럼 변화 대조 일치. 평문 비밀번호는 엔티티에 들어오지 않음 |
| `AccountRepository` | `login_id` 조회, `PESSIMISTIC_WRITE` 잠금 조회, 전체 잠금 PK 오름차순(ARCHITECTURE 6.7), `count()`. 잠금 대기 동작을 Testcontainers로 확인 |
| PasswordEncoder | `DelegatingPasswordEncoder`, 저장값 `{bcrypt}` 접두어(테스트) |
| `#SYSTEM` | `SystemUser.ID` 1곳 |
| 테스트 입력 | 비밀번호·해시 형태 상수 없음(코드·UUID 생성) |

### 지적 사항
- 개발자 귀책 지적 없음. 설계 문언대로 구현했다.
- **A-1(AA 결정 대기, 높음 — 설계 결함)**: 아래 "AA 결정 대기 항목" 참조. 정책을 통과한 비밀번호가 인코딩 단계에서 예외가 되는 문제이며 TASK-005(API-18)·006(초기 admin 기동)·007(API-20·21)·008(복구)에 영향이 있다.
  - 조건: **AA 결정 반영 전에는 TASK-005~008을 승인하지 않는다**(착수는 가능). 결정이 나면 개발자1이 `PasswordPolicy`만 수정하고 72바이트 경계 테스트를 추가한다. 개발자2는 화면 즉시 검증(`utils/validation.ts`)을 같은 규칙으로 맞춘다(RV-006-4).
- 개발자 안내 사항(DTO에 `@NotEmpty`/`@NotBlank(message = REQUIRED)` 병기, 요청 record에서 `LoginIdPolicy.normalize`) — 승인. TASK-005·007 리뷰 시 확인한다.

---

## RV-006 TASK-012 프론트 공통 기반 — 조건부 승인

### 확인 결과
| 항목 | 결과 |
|---|---|
| `types.ts` | API_SPEC 1~7절 타입 전부(공통·그룹·상세·삭제코드·인증·계정, ErrorCode 19종). Y/N `'Y'\|'N'`, `message?: string \| null`, 오류 필드 null 가능 — 지시서 1항 일치. API-19는 A-4(AA 확인) |
| `client.ts` | CSRF 헤더는 POST/PUT/DELETE에만, 쿠키 값 가공 없이 요청마다 읽음(1.5). 204·JSON 파싱, 비JSON·네트워크 오류 → 일반 문구. 1.6 표 각 행 구현·테스트. `fetch` 호출은 `api/client.ts`와 MSW 테스트 파일뿐 |
| 비밀번호 캐시 | `useMutation`·`localStorage`·`sessionStorage` 사용 없음. `login`·`changePassword`는 직접 호출, mutation 기본 `gcTime: 0` |
| 인증·가드 | 앱 시작 API-17(로딩 중 이동 보류), `RequireAuth` → `/login`, `RequirePasswordChanged` → `/password-change`(`/codes`·`/accounts`·`/` 직접 입력 포함). `/password-change`는 로그인 필요 |
| 헤더(SCREEN_DESIGN 3절) | SCR-001 시스템명만, SCR-002 [로그아웃]만, 그 외 메뉴 2개·"{loginId} 님"·[로그아웃] |
| 공통 컴포넌트·유틸 | ConfirmDialog, ErrorDialog(details 목록), MessageSnackbar, PaginationBar(10/20/50, 1부터), 일시 `YYYY-MM-DD HH:mm:ss`(Asia/Seoul 고정), `#SYSTEM` → "시스템", 검증 규칙·문구가 API_SPEC 2절과 글자 단위 일치 |
| MSW | 상태 저장소(`mocks/db.ts`, 테스트마다 초기화), 인증 핸들러 API-15~18, CSRF 403·비로그인 401·변경 필요 403 재현, 오류 표(`mocks/errors.ts`)가 API_SPEC 2절과 일치. 목에 비밀번호 저장 없음 |

### 타입 기반 검사 대체 확인 (DEC-042 — PL 직접 확인)
`src/`(테스트·목 제외)의 Promise 사용 전수(`.then(`, `async`, `await`, `navigate(`) 확인.

| 위치 | 판단 |
|---|---|
| `AuthContext`의 `getMe().then(onFulfilled, onRejected)` | **문제 없음.** 거부 처리기가 있어 미처리 거부가 생기지 않고, 언마운트 후 상태 변경도 `active` 플래그로 막는다 |
| `ApiErrorBridge`의 `showError` | **문제 없음.** 동기 함수(상태 설정)이며 Promise를 만들지 않는다. 단 같은 콜백 안의 `navigate(...)` 반환값(React Router 8 타입 `void \| Promise<void>`)을 버린다 → RV-006-2 |
| `App.tsx` `handleLogout` | **실질 위험 낮음.** `logout()` 거부는 내부 `try/catch`가 처리한다. 다만 `async` 함수를 `onLogout: () => void`로 넘겨 반환 Promise가 버려지고, 안의 `navigate(...)`도 기다리지 않는다 → RV-006-2 |
| `main.tsx` 최상위 `await startApiMock()` | TASK-002 승인 범위. `dev:mock`에서만 워커 시작 |
| `api/*` | 모든 Promise를 `await`/반환 |

### 지적 사항
| 번호 | 심각도 | 내용 | 조치 (담당 / 확인 시점) |
|---|---|---|---|
| RV-006-1 | 낮음 | 공통 처리(500·네트워크 오류 대화상자)가 `send()` 안에서 **요청 시도마다** 호출되는데, 쿼리 기본 설정은 5xx·네트워크 오류를 최대 2회 재시도한다. `useQuery` 조회가 서버 오류이면 같은 오류 대화상자가 최대 3번 열린다(사용자가 닫은 뒤 다시 열림) | dev-frontend / **TASK-014 리뷰 시 확인**(첫 `useQuery` 사용 화면). 둘 중 하나로 조치: 쿼리는 5xx·네트워크 오류도 재시도하지 않음, 또는 재시도가 끝난 최종 실패에서만 공통 안내. 조회 실패 시 대화상자 1회 테스트 추가 |
| RV-006-2 | 낮음 | 의도적으로 기다리지 않는 Promise가 코드에 드러나지 않는다(타입 기반 lint 부재로 PL이 직접 확인 — DEC-042). `navigate(...)`(ApiErrorBridge 2곳, App.tsx 1곳)와 `onLogout={handleLogout}` | dev-frontend / **TASK-013 리뷰 시 확인**. `void navigate(...)`, `onLogout={() => void handleLogout()}`처럼 의도를 표기. 이후 화면 TASK도 같은 규칙(버리는 Promise는 `void` 표기, 그 외는 `await` 또는 거부 처리기) |
| RV-006-3 | 참고 | 목 로그인은 API_SPEC 6.1 문언("둘 다 빈 값이면 400")대로 **둘 다 빈 경우만** 400, 한쪽만 비면 401 `AUTH_LOGIN_FAILED`다. WORK_ORDER_BE TASK-005 4항·ARCHITECTURE 5.6은 "빈 값 → 400"으로 적혀 한쪽만 빈 경우의 해석이 갈린다. 화면(SCR-001)은 빈 입력을 먼저 막으므로 사용자 영향은 없다 | AA 확인(A-5, 비차단). 결정 전까지 목은 현행 유지, TASK-005는 결정에 맞춘다 |
| RV-006-4 | 참고 | `validatePassword`는 길이를 UTF-16 단위(`value.length`)로 세고 서버 `PasswordPolicy`는 코드 포인트로 센다. 이모지 등 보조 평면 문자에서 화면·서버 판정이 다르다 | dev-frontend / A-1 결정 반영 시 서버 규칙과 함께 맞춘다(TASK-013) |

### 개발자 확인 요청에 대한 PL 판단
| 요청 | 판단 |
|---|---|
| (3) 세션 만료 안내를 `/login` 이동과 동시에 대화상자로 표시 | **SCREEN_DESIGN 3절 "안내 후 SCR-001"과 같은 의미로 인정(승인).** 사용자는 안내를 보고 SCR-001에 남는다는 결과가 같고, 대화상자(`FeedbackProvider`)가 모든 화면의 공통 틀(`App`, 최상위 라우트 요소)에 있어 하위 경로 이동 후에도 유지된다. 확인 전까지 이전 화면에 머물면 만료된 세션으로 추가 요청이 나갈 수 있어 현재 방식이 낫다. 동시 401 여러 건에도 안내 1회(테스트 확인). 설계서 변경 불필요. QC는 "대화상자 표시 + 로그인 화면"을 기대 결과로 쓴다 |
| `ApiError.handled` 플래그 | **승인.** 공통 처리 여부를 client 한 곳에서 정하고 화면은 `showApiError`로 중복 안내를 피한다. 후속 화면 TASK 규칙: catch한 오류는 `useFeedback().showApiError(error)`로 표시하고 `error.message`를 직접 띄우지 않는다(`VALIDATION_FAILED`는 입력란 표시). 화면 TASK 리뷰 시 확인 |
| 타입 기반 lint 대체 확인 3건 | 위 "타입 기반 검사 대체 확인" 표. 미처리 거부가 실제로 생기는 곳은 없음, 표기 보완만 RV-006-2 |
| (1) API-19 `data` 포장 / (2) traceId 없는 500 문구 | **AA 결정 대기**(A-3, A-4). PL은 판단하지 않는다. 현재 구현(포장 해석, 추적번호 생략)은 결정 전 임시값으로 둔다 |

---

## RV-004~006 AA 결정 대기 항목 (PL은 판단하지 않음 — 결정 후 해당 개발자에게 지시)
| ID | 항목 | 영향 | 제기 |
|---|---|---|---|
| A-1 | **비밀번호 UTF-8 72바이트 초과 시 BCrypt 예외.** `PasswordPolicy`(8~64자, 그 외 문자 무제한)를 통과하는 한글 등 비ASCII 비밀번호(예: 영문·숫자 + 한글 62자)가 `PasswordEncoder.encode`에서 `IllegalArgumentException`("more than 72 bytes")을 던진다 | API-18·20·21 → 500, 초기 admin 환경변수 → 기동 실패, 복구 모드 → 실패. TASK-005~008 승인 조건(RV-005). 프론트 즉시 검증(RV-006-4) | 개발자1(TASK-004) |
| A-2 | **`/api/**` 프레임워크 오류(없는 경로 404, 405, 415, 406) 응답 형식 미정의.** API_SPEC 2절에 코드가 없어 현재는 Spring 기본(`application/problem+json`, 상태 유지) | 프론트는 `error` 형식이 아니므로 "처리 중 오류가 발생했습니다."(일반 문구)로 표시한다(`client.ts`의 비JSON·비계약 처리). 통일하려면 신규 오류 코드 필요(ARCHITECTURE 7절 — AA 승인) | 개발자1(TASK-003) |
| A-3 | **traceId 없는 500(네트워크 오류·비JSON 응답) 문구 미정의.** 현재 "처리 중 오류가 발생했습니다."(추적번호 부분 생략) | API_SPEC 1.6 문구 | 개발자2(TASK-012) |
| A-4 | **API-19 응답 `data` 포장 여부.** API_SPEC 7.1이 `{ "items": Account[] }`로만 적혀 있다. 프론트는 1.2절에 따라 `{ data: { items } }`로 해석 | TASK-007·017의 계약 | 개발자2(TASK-012) |
| A-5 | (참고·비차단) **API-15 "둘 다 빈 값이면 400"의 해석**(둘 다 빈 경우만인지, 어느 하나라도인지). API_SPEC 6.1과 ARCHITECTURE 5.6("빈 값만 400")·WORK_ORDER_BE의 표현이 다르다 | TASK-005 서버 구현, 목 핸들러(RV-006-3) | PL(리뷰 중 발견) |

#### 리뷰 중 확인된 설계서 갱신 (2026-12-11, 작업 트리의 미커밋 변경 — AA 작성)
리뷰 도중 `docs/architecture/API_SPEC.md`에 AA의 "명확화(계약 변경 없음)" 변경이 들어왔다(변경 이력 2026-12-11 행). PL은 내용을 판단하지 않고 현재 구현과의 대조만 기록한다. 이 변경의 확정·커밋 여부는 AA/PM 소관이다.
| 항목 | API_SPEC 갱신 내용 | 현재 구현과 대조 |
|---|---|---|
| A-3 | 1.6에 "추적번호가 없는 오류 → '처리 중 오류가 발생했습니다.'(추적번호 생략)" 행 추가 | `client.ts` `serverErrorMessage`와 일치 |
| A-4 | 7.1 API-19 응답을 `{ "data": { "items": [...] } }`로 명시 | `types.ts` `AccountListResult` 해석과 일치 |
| RV-004 판단 (b) | 1.3에 `page=abc`도 `VALIDATION_FAILED`, 2절에 `VALIDATION_FAILED`/`BAD_REQUEST` 적용 기준 표 추가(쿼리 타입 변환 실패·필수 파라미터 누락 → `BAD_REQUEST`) | `GlobalExceptionHandler`와 일치. 표의 "`useYn` 등 허용값 필드는 문자열로 받아 검증" 규칙은 TASK-009~011 리뷰 확인 항목으로 추가 |
| A-1, A-2 | 변경 이력에 "PM 결정 대기로 미반영"으로 기재 | 미해소 — 계속 대기 |

### AA 통보 사항 (결정 아님, 설계서 반영 검토)
- ARCHITECTURE 3.1에 `common/util`(InputNormalizer, LikeEscaper), `common/config`(ClockConfig, SpaWebConfig) 추가(RV-004 판단 ②).
- 쿼리 파라미터 오류 구분(RV-004 판단 (b)) — 위 API_SPEC 갱신으로 반영된 것으로 보임(확정 시 통보 종료).
- 로그 시각 시간대는 운영 서버 시간대를 따른다는 점을 OP-1(운영 안내서)에 기재(RV-004 판단 (c)).

---

## RV-003 TASK-001 백엔드 프로젝트 골격 재리뷰 — 승인

### PL 재실행·확인 결과 (2026-12-10, DEC-040 반영 후)
| 확인 | 결과 |
|---|---|
| `./gradlew --no-daemon clean build` | **성공** — `SchemaMigrationTest` 11 통과 / 0 실패 / skip 0, `ccm-0.1.0.jar` 생성. 개발자 보고와 일치 |
| V1 ↔ DB_DESIGN 4절 DDL `diff` | 차이 없음 |
| V1 ↔ 변경 전(HEAD) DB_DESIGN 4절 `diff` | 1줄만 다름 — `ck_code_detail_del_info` 삭제 분기의 `del_type IS NOT NULL AND`. DEC-040 승인 범위와 일치 |
| DEC-040 전제 | `backend/`의 V1은 아직 미커밋(`git ls-files backend`는 `.gitkeep`뿐) — "커밋 전 반영" 조건 충족 |
| 개발 DB(재생성된 볼륨) + `local` 프로파일 기동 | Flyway 검증 1건, 현재 버전 1, 추가 적용 없음, 기동 성공(웹 서버 미기동 옵션으로 확인 후 자동 종료). 이력 1행, 업무 테이블 3개 0행 |
| 카탈로그 제약식과 조합 평가(읽기 전용 SELECT) | 허용 조합은 `N`(모두 NULL), `Y`+`S`, `Y`+`G`(삭제일시·삭제자 있음) 3가지뿐. UNKNOWN으로 통과하는 조합 없음 |
| RV-001-2 테스트 | 삭제 상세 `S`·`G` 저장 성공, `X` 거부 — 추가 확인, `@DisplayName`에 REQ-ID 표기 |
| 비밀정보 | 실제 개발 DB 비밀번호 문자열은 `backend/.env`(git 제외)에만 있음(`backend/`, `docs/`, `frontend/src/`, 이번 기동 로그 검색) |
| 정리 | 개발 DB 컨테이너 `ccm-db-1` 중지, 볼륨 `ccm_ccm-db-data` 유지, 남은 java 프로세스 없음 |

### 지적 사항
- 신규 지적 없음. TASK-001을 **완료** 처리한다.
- DEC-040의 1회 예외는 여기서 끝난다. 이후 스키마 변경은 PM 승인 후 새 버전 스크립트로만 하며 V1은 수정하지 않는다(TECH_STACK 8.2).
- DEC-041의 "알려진 실패 1건" 예외는 해당 테스트 통과로 끝난다.
- RV-001-3(커밋 시 `backend/gradlew` 실행 권한)은 아직 커밋 전이므로 커밋 담당이 처리한다.
- 다른 PC에 수정 전 V1을 적용한 DB가 있으면 Flyway 체크섬 불일치가 난다(개발자 보고).

---

## RV-001 TASK-001 백엔드 프로젝트 골격 — 보류 (RV-003에서 해소, 아래는 당시 기록)

### PL 재실행·확인 결과 (JDK Temurin 25.0.5.1+2, Docker 29.10.1)
| 확인 | 결과 |
|---|---|
| `./gradlew --no-daemon clean build` | **실패** — 8건 중 7 통과 / 1 실패(`ck_code_detail_del_info`). 개발자 보고와 일치. `bootJar`는 생성됨 |
| V1 ↔ DB_DESIGN 4절 DDL `diff` | 차이 없음 |
| 개발 DB 기동 + `--spring.profiles.active=local` | Flyway 검증 1건, 현재 버전 1, 추가 적용 없음, 기동 성공. 이력 1행 유지, 업무 데이터 0행 |
| 해석 버전 | Boot 4.2.0, Hibernate 7.4.15.Final, Flyway 12.11.0, JDBC 42.7.14, Testcontainers PostgreSQL 2.0.5, JUnit Jupiter 6.1.3 — 보고와 일치 |
| 비밀정보 | 실제 개발 DB 비밀번호 문자열은 `backend/.env`(git 제외)에만 있음. `git grep --untracked`의 password 검출은 변수명·컬럼명·주석·임의값 생성 코드뿐 |
| 패키지 골격 | ARCHITECTURE 3.1의 16개 패키지와 일치. Security·Lombok 등 제외 대상 의존성 없음 |
| 정리 | 리뷰용 앱 프로세스 종료, 개발 DB 컨테이너 중지(볼륨 `ccm_ccm-db-data` 유지) |

### 지적 사항
| 번호 | 심각도 | 내용 | 조치 |
|---|---|---|---|
| RV-001-1 | **높음** (설계 결함 — 개발자 귀책 아님) | 승인 DDL `ck_code_detail_del_info`가 `del_yn='Y'`, `del_type` NULL, `deleted_at`·`deleted_by` 값 있음인 행을 허용한다. 개발자 보고가 맞다 | PM 승인(스키마 변경) + AA의 DB_DESIGN 반영. 결정 전까지 V1·설계서·실패 테스트 변경 금지 |
| RV-001-2 | 낮음 | 제약 수정 시 과잉 차단을 확인할 테스트가 없다 | RV-001-1 조치와 함께 추가: 삭제 상세 `S`·`G` 정상 INSERT 성공, `del_type='X'` 거부 |
| RV-001-3 | 참고 | `gradlew` 실행 권한 | 커밋 시 `git update-index --add --chmod=+x backend/gradlew` |
| RV-001-4 | 참고 (AA) | `ck_code_group_name`·`ck_code_detail_name`의 `btrim`은 공백 문자(space)만 제거하므로 탭·줄바꿈만 있는 이름은 DB를 통과한다. API_SPEC 1절의 앞뒤 공백 제거와 Bean Validation이 서버에서 막는 설계(ARCHITECTURE 9절 표)이므로 스키마 변경은 권고하지 않음 | TASK-009·010에서 탭·줄바꿈만 입력한 이름의 거부 테스트 확인 |

실패 1건 외에 개발자가 고쳐야 할 코드 지적은 없다. RV-001-1이 해소되고 build가 전부 통과하면 승인 대상이다.

### RV-001-1 CHECK 전수 확인 (DB_DESIGN 4절, 14개)
일회용 `postgres:18.7` 컨테이너에 V1을 적용해 카탈로그와 조합값으로 확인했다(개발 DB 미사용).

| CHECK | NULL 허용 컬럼 참조 | NULL로 인한 통과 |
|---|---|---|
| `ck_code_group_code`, `_name`, `_use_yn`, `_sort`, `_del_yn` | 없음(NOT NULL) | 없음 |
| `ck_code_detail_code`, `_name`, `_use_yn`, `_sort`, `_del_yn` | 없음(NOT NULL) | 없음 |
| `ck_account_login_id`, `ck_account_pw_change` | 없음(NOT NULL) | 없음 |
| `ck_code_group_del_info` | `deleted_at`, `deleted_by` (`IS [NOT] NULL`로만 비교) | 없음 — UNKNOWN이 되는 조합 0건 |
| `ck_code_detail_del_info` | `del_type`, `deleted_at`, `deleted_by` | **있음** — `del_type IN ('S','G')`만 해당. `Y`/NULL/값/값 1개 조합이 통과 |

- 결함은 **1건뿐**이다.
- 수정식 확인: 삭제 분기에 `del_type IS NOT NULL AND`를 추가하면 허용 조합이 `N`(모두 NULL), `Y`+`S`, `Y`+`G`(삭제일시·삭제자 있음) 3가지만 남는다. 정상 `S` INSERT 성공, NULL INSERT 거부 확인.

---

## RV-002 TASK-002 프론트 프로젝트 골격 — 승인

### PL 재실행·확인 결과 (Node 26.15.0, npm 11.21.3)
| 확인 | 결과 |
|---|---|
| `npm run typecheck` | 성공 |
| `npm run lint` | 성공(비타입 규칙 — 아래 예외) |
| `npm test -- --run` | 파일 2, **7 통과 / 0 실패** |
| `npm run build` | 성공. `dist/index.html` + `dist/assets/index-*.js`, 워커 파일·목 응답 코드 없음 |
| `prettier --check .` | 통과 |
| `dev:mock` (headless Edge, CDP 수집) | `[MSW] Mocking enabled.`, 서비스 워커 1, `/api/auth/me` 401, `/` → `/codes` |
| `dev` (같은 방법) | MSW 표시 없음, 서비스 워커 0, `/api`는 8080 프록시(백엔드 미기동 502) |
| 설치 버전 | `npm ls --depth=0`이 보고 값과 일치. `npm ci`는 재실행하지 않고 설치된 `node_modules` 사용 |
| 비밀정보·`any`·`@ts-ignore`·`eslint-disable` | 없음. `fetch` 직접 호출은 MSW 테스트 파일뿐 |

### 확인 요청에 대한 PL 의견
- **typescript-eslint / TS 7.0**: 보고가 맞다. typescript-eslint 8.75.0의 peer는 `typescript >=4.8.4 <6.1.0`이고, TS 7.0.2 패키지의 기본 진입점은 버전 정보만 내보낸다(`unstable/*` API만 제공). 작업 지시서 4항의 예외를 적용해 **AA 결정 전까지 비타입 규칙 lint를 DoD 충족으로 처리**한다. Hooks 규칙·기본 규칙이 TSX에서 동작함은 위반 코드를 표준 입력으로 넣어 확인했다. 권고: TS 7.0 유지 + RV-002-1 보완, typescript-eslint의 TS 7 지원 시 전환.
- **MSW `onUnhandledFrame`**: 보고가 맞다. MSW 3.0.10에서 `onUnhandledFrame: 'error'`는 요청을 차단하지만, 옛 이름 `onUnhandledRequest: 'error'`는 **오류 없이 무시되어 경고만** 남고 요청이 실제로 나간다. 개발자 구현이 옳으며 WORK_ORDER_FE의 문구를 정정했다.

### 지적 사항 (재작업 아님 — TASK-012에서 함께 조치)
| 번호 | 심각도 | 내용 | 조치 |
|---|---|---|---|
| RV-002-1 | 낮음 | `any`, `@ts-ignore`가 lint에 걸리지 않는다(부록 확인 항목) | `eslint.config.js`에 `no-restricted-syntax: ['error', 'TSAnyKeyword']`, `no-warning-comments`(`terms: ['@ts-ignore', '@ts-nocheck']`, `location: 'anywhere'`) 추가. 현재 설정에서 동작함을 PL이 `--rule`로 확인 |
| RV-002-2 | 낮음 | `tsconfig.json`의 `types: ["node"]`가 `src/`에도 적용되어 브라우저 코드에서 Node 전용 API를 타입 검사가 허용한다 | `vite.config.ts`용 설정을 분리하거나, 분리하지 않는 사유 보고 |
| RV-002-3 | 낮음 | `.gitignore`가 `.env.local`만 제외해 `.env.mock.local` 등은 추적 대상이 된다 | `*.local` 추가 |

- 후속 주의: lint가 타입 기반 검사(처리하지 않은 Promise 등)를 하지 못하므로 PL이 TASK-012 이후 리뷰에서 직접 확인한다.

## 변경 이력
| 일자 | 내용 | 작성 |
|---|---|---|
| 2026-12-10 | 양식 작성 | PL |
| 2026-12-10 | RV-001(TASK-001 보류), RV-002(TASK-002 승인) 기록 | PL |
| 2026-12-10 | RV-003(TASK-001 재리뷰 승인, DEC-040 반영 확인) 기록 | PL |
| 2026-12-11 | 판정에 "조건부 승인" 추가. RV-004(TASK-003), RV-005(TASK-004), RV-006(TASK-012) 조건부 승인 기록, RV-002-1~3·RV-001-3 해소 확인, AA 결정 대기 A-1~A-5 정리 | PL |
