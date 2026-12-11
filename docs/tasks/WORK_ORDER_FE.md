# 작업 지시서 — 프론트엔드 (개발자2, dev-frontend)

| 항목 | 내용 |
|---|---|
| 작성 | PL, 2026-12-10 |
| 대상 TASK | TASK-002, 012, 013, 014, 015, 016, 017, 019, 021, 022 |
| 기준 | 설계서 5종 승인본(DEC-033~DEC-039), 요구사항 기준선 v1.1 |
| 목록·상태·결과 보고 | `docs/tasks/TASKS.md` (공통 완료 기준 4절, 착수 전제 5절, 결과 보고 6절) |

- 이 지시서는 설계서를 **대체하지 않는다**. 화면 문구·동작은 SCREEN_DESIGN.md, API 계약은 API_SPEC.md가 기준이다. 둘이 다르거나 정의가 없으면 결과 보고에 "PL/AA 확인 필요"로 적는다.
- 작업 범위는 `frontend/`뿐이다.
- **백엔드 완성 전에는 MSW 목으로 개발한다.** 목은 API_SPEC의 요청·응답·오류(코드·메시지·HTTP 상태)를 **그대로** 재현해야 한다. 목에 맞추느라 계약과 다르게 만들지 않는다. 실제 백엔드와의 정합은 TASK-019에서 확인한다.
- 비밀번호 **값**을 소스·목 데이터·테스트·문서에 두지 않는다(DEC-028, TECH_STACK 6·8절). 테스트 입력은 실행 시 생성한다.

---

## 0. PL 지정 사항
| 항목 | 지정값 | 비고 |
|---|---|---|
| 패키지 관리자 | **npm**(Node 동봉), `package-lock.json` 커밋 | TECH_STACK 미지정 — PL 지정 |
| Node 버전 | **v26 LTS** — `.nvmrc`(26), `package.json` `engines.node` `>=26` | TECH_STACK 5절 |
| npm 스크립트 | `dev`(Vite, `/api` → `http://localhost:8080` 프록시), `dev:mock`(MSW 브라우저 목), `build`(→ `frontend/dist`), `typecheck`, `lint`, `format`, `test`(Vitest) | `build` 출력 경로 `dist`는 TASK-018(JAR 포함)의 계약 — 변경 금지 |
| 목 전환 | 환경변수 `VITE_API_MOCK=true`일 때만 MSW 워커 시작(`dev:mock`). 운영 빌드에서는 워커를 등록하지 않는다 | |
| 라우트 경로 | `/login`(SCR-001), `/password-change`(SCR-002), `/codes`(SCR-003, `/`는 여기로 이동), `/accounts`(SCR-005), 그 외 → `/` | SCR-003-P1·P2, SCR-004, SCR-005-P1·P2는 모달(경로 없음) |
| 디렉터리 | ARCHITECTURE 3.2 그대로(`api/`, `auth/`, `components/`, `pages/`, `features/`, `utils/`, `mocks/`) | |

---

## TASK-002 프론트 프로젝트 골격 (1차 착수 대상 — 상세)

**설계 단위**: FE-1(프로젝트 구성 부분) / **선행**: 없음 / **공수**: 1.0인일
**착수 전제**: TASKS.md 5절 E-2(Node v26). 현재 PC는 v22.22 — v22로 골격 작성은 가능하나 **완료 판정은 v26에서 재실행한 결과로 한다**.

### 1. 읽을 설계
- TECH_STACK.md 1절(AS-03 Chrome·Edge, ES2022+), **5절**(버전), 6절(프론트 테스트), **8.1·8.3절**(코딩 규칙), **9절**(버전 출처, "환경구성 시 확인으로 남은 항목")
- ARCHITECTURE.md 1절(개발 시 Vite 프록시), 2.2·3.2절(레이어·디렉터리)
- API_SPEC.md 1절(목 작성 기준 — 이번 TASK는 기반만)

### 2. 작업 내용
1. **프로젝트 생성**(`frontend/`): Vite **8.x**, React **19.3.x**, TypeScript **7.0.x**(`strict: true`, 대상 ES2022), 각 승인 라인의 최신 패치.
2. **라이브러리**: MUI **9.x** + 필수 동반 패키지(`@emotion/react`, `@emotion/styled` — MUI 설치 안내 기준), React Router **8.x**, TanStack Query **5.x**.
3. **테스트**: Vitest **5.x**, `@testing-library/react` **16.x**(+ 동반 `@testing-library/dom`), `@testing-library/user-event`, MSW **3.x**. 테스트 DOM 환경(jsdom 등)은 Vitest 표준 방식으로 선택하고 **보고**한다.
   - `src/mocks/server.ts`(Node, 테스트용)·`src/mocks/browser.ts`(브라우저, `dev:mock`용)·`src/mocks/handlers/index.ts`(빈 목록 + 예시 1개: `GET /api/auth/me` → 401 `AUTH_UNAUTHENTICATED` 형식, API_SPEC 1.4)
   - Vitest 설정 파일에서 MSW 서버 `listen`/`resetHandlers`/`close`, **처리되지 않은 요청은 오류**(`onUnhandledFrame: 'error'` — MSW 3.x 이름. 2.x의 `onUnhandledRequest`는 오류 없이 무시되므로 사용 금지, REVIEW.md RV-002)로 설정
4. **정적 분석**: ESLint **10.x**(flat config) + typescript-eslint, React Hooks 규칙, Prettier **3.x**. 
   - **typescript-eslint의 TypeScript 7.0 호환 여부를 확인**한다(TECH_STACK 9절 미확인 항목). 비호환이면 **TypeScript 버전을 내리지 말고** 그 사실과 오류 출력을 보고하고(AA 확인 필요), `lint`는 가능한 범위(비타입 규칙)로 두거나 보류로 표시한다. 이 경우 DoD의 `lint` 항목은 AA 결정 전까지 PL이 예외 처리한다.
5. **Vite 설정**: 개발 서버 프록시 `/api` → `http://localhost:8080`(쿠키 전달 포함), `build.outDir = dist`, 빌드 대상 ES2022.
6. **앱 골격**: `main.tsx`(QueryClientProvider, MUI ThemeProvider·CssBaseline, RouterProvider), `App.tsx`, `router.tsx`(0절 경로에 **자리표시 페이지** — 화면 이름만 표시), `VITE_API_MOCK` 조건부 MSW 시작.
7. **저장소 파일**(`frontend/` 안): `.gitignore`(`node_modules/`, `dist/`, `coverage/`, `.env.local`), `.gitattributes`(LF — TECH_STACK 8.1), `.nvmrc`, `.prettierrc`.
8. 실행 방법(설치·개발 서버·목 모드·테스트·빌드)은 결과 보고에 적는다.

### 3. 테스트 (최소)
| 테스트 | 기대 |
|---|---|
| App 렌더링 | `/` 진입 시 `/codes` 자리표시 페이지 표시(RTL) |
| MSW 연결 | 테스트에서 `fetch('/api/auth/me')` → 401, 본문이 API_SPEC 1.4 오류 형식 |
| 미처리 요청 | 핸들러 없는 `/api/x` 요청 시 테스트가 오류로 감지됨 |

### 4. 버전 확인 보고 (TECH_STACK 9절 — 기록은 AA가 한다)
결과 보고 6절 "확인 버전" 칸에 **`package-lock.json` 기준 실제 설치 버전**을 적는다. 개발자는 TECH_STACK을 수정하지 않는다.
| 구분 | 항목 |
|---|---|
| **9절 미확인 항목(필수)** | typescript-eslint(및 ESLint 설정 패키지)와 **TS 7.0 호환 여부**, `@emotion/react`, `@emotion/styled`, `@testing-library/dom`, `@testing-library/user-event` |
| 승인 라인 실제 패치 | Node(`node -v`), npm, React, react-dom, Vite, TypeScript, React Router, TanStack Query, MUI, Vitest, `@testing-library/react`, MSW, ESLint, Prettier |
| TECH_STACK에 없는 추가 개발 의존성 | 예: `@vitejs/plugin-react`, jsdom, `eslint-plugin-react-hooks` 등 — 이름·버전·용도 (AA가 기록 여부 판단) |
- 승인 라인과 맞지 않거나 peer 의존성 충돌이 있으면 **버전을 임의로 바꾸지 말고** 충돌 내용을 보고(AA 확인 필요).

### 5. 완료 기준 (DoD)
- [ ] Node v26에서 `npm ci` → `npm run typecheck` / `npm run lint` / `npm test -- --run` / `npm run build` 성공(실행 출력 기준 보고). lint는 4항 예외 시 그 사유
- [ ] `npm run build` 결과가 `frontend/dist/index.html` + `dist/assets/*`
- [ ] `npm run dev:mock` 기동 시 브라우저 콘솔에 MSW 활성 표시, `npm run dev`에서는 비활성
- [ ] 버전 확인 보고(4항) 기록
- [ ] TASKS.md 결과 보고 기록, 상태 "리뷰요청"

---

## TASK-012 프론트 공통 기반

**설계 단위**: FE-1 / **REQ**: REQ-012, REQ-008 / **선행**: TASK-002 / **공수**: 3.0인일

### 읽을 설계
API_SPEC **1절 전체(특히 1.5 CSRF, 1.6 공통 오류 처리)**, 2절, 6절, 8절 / SCREEN_DESIGN 3·4절 / ARCHITECTURE 2.2, 3.2 / TECH_STACK 8.3

### 작업 내용
1. **`api/types.ts`**: API_SPEC의 **모든** 요청·응답 타입(공통 `ApiResponse`, `PageResponse`, `ErrorBody`, `CodeGroup`, `CodeDetail`, `DeletedGroup`, `DeletedDetail`, `Account`, 각 API 요청/응답 data). Y/N은 `'Y' | 'N'`, `message`는 선택(`message?: string | null`), `fieldErrors`·`details`·`traceId`는 `null` 가능.
2. **`api/client.ts`**(fetch 래퍼 — 컴포넌트에서 fetch 직접 호출 금지):
   - 요청마다 쿠키 `XSRF-TOKEN`을 읽어 POST/PUT/DELETE에 헤더 `X-XSRF-TOKEN`(토큰 저장 금지 — 1.5-3)
   - 204 처리, JSON 파싱, 오류 → `ApiError`(status, code, message, fieldErrors, details, traceId). JSON이 아닌 오류·네트워크 오류는 500과 같은 일반 문구로 처리
   - **공통 처리(1.6 표 그대로)**: 401 `AUTH_UNAUTHENTICATED` → (앱 시작 `me` 호출이면 안내 없이) / 그 외 "세션이 만료되었습니다. 다시 로그인하세요." 안내 후 SCR-001, 403 `AUTH_PASSWORD_CHANGE_REQUIRED` → SCR-002, 403 `AUTH_CSRF_INVALID` → 메시지 대화상자, 500 → "처리 중 오류가 발생했습니다. (추적번호: {traceId})". `VALIDATION_FAILED`·400/404/409는 호출 화면에 넘긴다(화면별 처리)
3. **API 함수 모듈**: `auth.ts`(API-15~18). `groups.ts`·`details.ts`·`deletedCodes.ts`·`accounts.ts`는 각 화면 TASK에서 추가해도 된다.
4. **인증**(`auth/`): `AuthContext`(앱 시작 시 API-17 호출 → 로딩/비로그인/로그인(+변경 필요)), `RequireAuth`(비로그인 → `/login`), `RequirePasswordChanged`(변경 필요 → `/password-change`, 다른 주소 직접 입력도 되돌림 — DEC-028 ②). 로그아웃 → API-16 → `/login`.
5. **레이아웃·공통 컴포넌트**(`components/`): `AppHeader`(SCREEN_DESIGN 3절: 시스템명, [공통코드 관리]·[계정 관리] 메뉴, "{loginId} 님", [로그아웃]. SCR-001은 메뉴 없음, SCR-002는 [로그아웃]만), `ConfirmDialog`, `MessageSnackbar`(처리 결과), `ErrorDialog`(오류 `message` + 선택적 `details` 목록), 페이지네이션 래퍼(10/20/50).
6. **유틸**(`utils/`): 일시 표시 `YYYY-MM-DD HH:mm:ss`(TECH_STACK 8.1), `#SYSTEM` → "시스템" 표시, 코드값 대문자 변환, 화면 즉시 검증 규칙(코드값 `^[A-Z0-9_]{1,20}$`, 코드명 필수·100자, 설명·비고 500자, 정렬순서 0~9999 정수, 아이디 `^[a-z0-9]{4,20}$`(소문자 변환 후 판정), 비밀번호 8~64자·영문·숫자). 오류 문구는 API_SPEC 2절 "검증 사유 표준 문구".
7. **MSW 기반**(`mocks/`): 상태를 가진 메모리 저장소(로그인 상태, 계정, 그룹, 상세) + 이번 TASK에서 **인증 핸들러(API-15~18)**. 목도 CSRF 헤더 누락 시 403 `AUTH_CSRF_INVALID`, 비로그인 401, 변경 필요 상태 403을 재현한다. 각 화면 TASK는 자기 API 핸들러를 추가한다.
   - 목 로그인은 **비밀번호 값을 저장하지 않는다**: 목 계정 아이디가 있으면 비어 있지 않은 비밀번호로 성공, 없는 아이디는 401 `AUTH_LOGIN_FAILED` 등으로 동작을 정의하고 결과 보고에 적는다.
8. **TanStack Query 설정**: 4xx 재시도 안 함. **비밀번호가 포함된 요청은 `useMutation` 변수로 캐시에 남지 않게 한다**(TECH_STACK 8.3 — 직접 호출하거나 캐시 보관 시간 0). 리뷰 확인 항목.
9. **TASK-002 리뷰 후속**(REVIEW.md RV-002-1~3): lint에 `any`·`@ts-ignore` 금지 규칙 추가, `vite.config.ts`와 `src/`의 타입 설정(`types: ["node"]`) 분리, `.gitignore`에 `*.local` 추가.

### 테스트
- client: CSRF 헤더(쿠키 값 그대로, POST/PUT/DELETE에만), 204, 오류 파싱, 1.6 표 각 행(401 시작/일반, 403 두 종류, 500 추적번호)
- 라우트 가드: 비로그인 → `/login`, 변경 필요 → `/password-change`(주소 직접 입력 포함), 정상 → 접근 가능
- 헤더 표시 3가지 상태, 유틸(일시·`#SYSTEM`·검증 규칙 경계값 — 비밀번호 입력은 코드로 생성)

---

## TASK-013 로그인·비밀번호 강제 변경 화면

**설계 단위**: FE-2 / **REQ**: REQ-012, REQ-011, REQ-014(화면 영향 없음) / **화면**: SCR-001, SCR-002 / **API**: API-15~18 / **선행**: TASK-012 / **공수**: 1.5인일

### 읽을 설계
SCREEN_DESIGN **5·6절**, 3·4절 / API_SPEC 6절

### 작업 내용
- **SCR-001**: 아이디·비밀번호, Enter 로그인, 빈 값 문구("아이디를 입력하세요." / "비밀번호를 입력하세요."), 실패 문구 "아이디 또는 비밀번호가 올바르지 않습니다."(공통 처리 대상 아님), 회원가입·비밀번호 찾기 링크 없음. 성공 시 `passwordChangeRequired`로 SCR-002 또는 SCR-003 분기.
- **SCR-002**: 안내 "비밀번호를 변경해야 이용할 수 있습니다."(대상과 관계없이 하나의 문구 — 초기 admin·등록 계정·타인 변경·**복구 재지정 계정** 공통), 현재/새/새 확인, 규칙 안내, 즉시 검증(규칙, "새 비밀번호가 일치하지 않습니다.", 현재와 동일 "현재 비밀번호와 다른 비밀번호를 입력하세요."), 서버 오류 `AUTH_CURRENT_PASSWORD_MISMATCH` → 입력란 아래, 성공 "비밀번호가 변경되었습니다." 후 SCR-003. 헤더는 [로그아웃]만.
- 목 핸들러: API-15~18 시나리오(변경 필요 계정 포함) 보강.

### 테스트
로그인 성공 2분기, 실패 문구, 빈 값, Enter 제출 / SCR-002 검증 문구 각각, 서버 오류 표시, 성공 후 이동, 로그아웃, 변경 필요 상태에서 `/codes` 직접 접근 시 되돌림

---

## TASK-014 공통코드 관리 — 검색·그룹 영역

**설계 단위**: FE-3(그룹) / **REQ**: REQ-001-1, REQ-002-1, REQ-003-1, REQ-004-1, REQ-006, REQ-007, REQ-008 / **화면**: SCR-003, SCR-003-P1 / **API**: API-01~05 / **선행**: TASK-012 / **공수**: 3.0인일

### 읽을 설계
SCREEN_DESIGN **7.1, 7.2, 7.4, 7.5절** / API_SPEC 1.3, **3절**, 10절

### 작업 내용
1. `CodeManagementPage`(마스터-디테일 레이아웃 — 우측 상세 영역은 TASK-015, 이번에는 "그룹코드를 선택하세요." 자리), 상단 [삭제 코드 관리] 버튼 자리(팝업은 TASK-016).
2. **검색**(7.1): 그룹코드(입력 즉시 대문자 표시)·그룹코드명·상세코드명·사용여부(전체/사용/미사용, 기본 전체). [조회]/Enter → 1페이지, [초기화] → 조건 비우고 재조회, 최초 진입 시 조건 없이 조회. **조회 시 그룹 선택 해제**(7.2 "조회 직후 첫 행 자동 선택 안 함"). 마지막으로 조회한 `detailName`을 TASK-015 강조용으로 보관.
3. **그룹 목록**(7.2): 열(순서·그룹코드·그룹코드명·사용·상세수), 미사용 흐린 글씨, "그룹코드 (총 N건)", 서버 페이징(기본 20, 10/20/50), 행 클릭 선택·강조.
4. **SCR-003-P1 모달**(7.4): 등록/수정 모드, 수정 열 때 API-02로 최신 조회, 코드값 읽기 전용(수정), 사용여부 기본 "사용", 정렬순서 기본 0, 감사정보 표시(수정 모드, `#SYSTEM` → "시스템"), 즉시 검증. 저장 결과: 신규 "등록되었습니다." / **재등록 복원 → 서버 `message`를 대화상자로 표시** [확인] 후 재조회 / 409 → 코드 입력란 아래 / `VALIDATION_FAILED` → 필드 아래 / 수정 시 404 → 안내 후 재조회.
5. **그룹 삭제**(7.5): 확인 문구(코드·이름·`detailCount` 포함, SCREEN_DESIGN 문구 그대로), 결과는 **서버 `message`** 표시(ARCHITECTURE 4절 — 서버 문구 그대로), 재조회, 선택 중 그룹이면 상세 영역 비움.
6. 목 핸들러: API-01~05(검색 조건·부분 일치·정렬·페이징·`detailCount`·재등록 복원·연쇄 삭제 결과·오류 코드).

### 테스트
검색 조건 조합 요청 파라미터, 초기화, 페이지 크기 변경, 선택·해제, 모달 검증·대문자 변환, 저장 결과 4분기(신규·복원 대화상자·409·400), 삭제 확인 문구(하위 n건)·결과

---

## TASK-015 공통코드 관리 — 상세 영역

**설계 단위**: FE-3(상세) / **REQ**: REQ-001-2, REQ-002-2, REQ-003-2, REQ-004-2, REQ-006, REQ-007, REQ-008 / **화면**: SCR-003, SCR-003-P2 / **API**: API-06~10 / **선행**: TASK-014 / **공수**: 2.0인일

### 읽을 설계
SCREEN_DESIGN **7.3, 7.4, 7.5절** / API_SPEC **4절**(4.1 강조는 프론트 판정)

### 작업 내용
1. 상세 목록(7.3): 선택 그룹의 전체(페이징 없음), 열(순서·상세코드·상세코드명·사용·수정자·수정일시·[수정][삭제]), 미사용 흐린 글씨, 헤더 "상세코드 - {그룹코드} {그룹명} ({n}건)", **마지막 [조회]의 상세코드명 조건과 부분 일치(대소문자 무시)하는 행 강조**(AQ-21).
2. [등록]은 그룹 선택 시에만 활성.
3. SCR-003-P2 모달: 상단 "그룹코드: {코드} ({이름})" 읽기 전용, 나머지 P1과 같은 규칙. 복원 메시지 대화상자, 404(`GROUP_NOT_FOUND`/`DETAIL_NOT_FOUND`) 처리.
4. 삭제 확인 문구(7.5 상세), 결과 서버 `message`, 재조회(그룹 목록의 상세수 갱신 포함).
5. 목 핸들러: API-06~10.

### 테스트
목록 표시·정렬, 강조 판정(부분 일치·대소문자, 조건 없으면 강조 없음), 등록 버튼 활성 조건, 모달 저장 분기, 삭제 후 재조회

---

## TASK-016 삭제 코드 조회·복원 팝업

**설계 단위**: FE-4 / **REQ**: REQ-013 / **화면**: SCR-004 / **API**: API-11~14 / **선행**: TASK-014 / **공수**: 2.5인일

### 읽을 설계
SCREEN_DESIGN **8절** / API_SPEC **5절**(5.3·5.4 오류·`details`), 10절

### 작업 내용
1. SCR-003 [삭제 코드 관리] → 모달 팝업, 탭 2개(그룹코드/상세코드), 각 조회 조건(8.1), 서버 페이징 **20건 고정**, 삭제일시 최신순(서버 정렬).
2. 그룹 탭 열: 체크박스·그룹코드·그룹코드명·사용·함께 복원될 상세(`cascadedDetailCount`)·삭제일시·삭제자. 상세 탭 열: 체크박스·그룹코드·상세코드·상세코드명·삭제구분(S "개별 삭제" / G "그룹 삭제 시 함께")·삭제일시·삭제자·비고.
3. 상세 탭: `groupDeleted=true` 행은 체크박스 비활성 + 비고 "그룹 삭제 상태 - 그룹코드를 먼저 복원하세요".
4. 선택: 다중 선택, 머리글 체크박스 = 현재 페이지의 선택 가능 행 전체, **페이지 이동 시 선택 해제**, [선택 복원 (n건)].
5. 복원 확인(그룹): "선택한 그룹코드 {n}건을 복원하시겠습니까? 그룹 삭제 시 함께 삭제된 상세코드 {m}건도 복원됩니다."(m = 선택 행 `cascadedDetailCount` 합). **m=0인 경우의 문구와 상세 탭 확인 문구는 설계 미정의 — AA 확인 요청 중(비차단)**. 확정 전 임시: m=0이면 뒷문장 생략, 상세 탭 "선택한 상세코드 {n}건을 복원하시겠습니까?" — 문구 상수 1곳에 모아 확정 시 교체.
6. 결과: 성공 → 서버 `message` 표시 후 팝업 목록 재조회 / 실패(409 `RESTORE_TARGET_INVALID`·`DETAIL_GROUP_DELETED`) → `ErrorDialog`에 `message` + `details` 대상 목록(코드·사유), 확인 후 재조회. 팝업 닫으면 SCR-003 목록 재조회. 영구 삭제 기능 없음.
7. 목 핸들러: API-11~14(전체 성공/전체 취소, 오류 우선순위 5.4 포함).

### 테스트
탭 전환·조회 조건, 비활성 행, 페이지 단위 선택·해제, 확인 문구 건수, 성공·실패(details 표시), 닫을 때 재조회

---

## TASK-017 계정 관리 화면

**설계 단위**: FE-5 / **REQ**: REQ-011 / **화면**: SCR-005, SCR-005-P1, SCR-005-P2 / **API**: API-19~22 / **선행**: TASK-012 / **공수**: 2.0인일

### 읽을 설계
SCREEN_DESIGN **9절** / API_SPEC **7절**

### 작업 내용
1. 목록: "계정 관리 (총 n건)", 열(아이디·등록자·등록일시·수정일시·관리), 아이디순, 본인 행 "(본인)" + [삭제] 비활성, **계정 1개뿐이면 [삭제] 비활성**, 등록자 `#SYSTEM` → "시스템". `passwordChangeRequired`는 표시하지 않음.
2. 삭제: "계정 {아이디}을 삭제하시겠습니까?" → 204 → 고정 문구 "삭제되었습니다." → 재조회. 409(본인·마지막) 메시지 처리.
3. **SCR-005-P1**: 아이디·비밀번호·확인, 안내 문구 **상시 표시** "※ 등록한 계정은 첫 로그인 때 비밀번호를 변경해야 합니다.", 아이디는 화면에서 변환하지 않음(서버가 소문자 저장), 중복 "이미 사용 중인 아이디입니다.", 성공 "계정이 등록되었습니다." → 닫고 재조회.
4. **SCR-005-P2**: 제목 "비밀번호 변경 - {아이디}", **현재 비밀번호 입력란은 본인일 때만**, 타인일 때 안내 상시 표시 "변경하면 해당 계정이 로그인 중인 경우 로그아웃되며, 다음 로그인 때 비밀번호를 변경해야 합니다."(본인일 때 미표시), 검증 문구는 SCR-002와 동일, 성공 "비밀번호가 변경되었습니다." → 닫고 재조회.
5. 목 핸들러: API-19~22(`self`, 본인/타인 분기, 삭제 제한).

### 테스트
본인·1개 계정 삭제 비활성, `#SYSTEM` 표시, 등록 검증·중복·안내 문구, P2 본인/타인 입력란·안내 분기, 오류 문구, 비밀번호가 쿼리 캐시에 남지 않음

---

## TASK-019 실 백엔드 연동 점검

**설계 단위**: API_SPEC 10절(경계 점검표) / **선행**: 백엔드 TASK-005·007·009·010·011·018, 프론트 TASK-013~017 / **공수**: 1.5인일 (개발자1은 백엔드 기동·로그 확인 지원)

### 작업 내용
1. 백엔드를 `local` 프로파일 + 개발 DB로 기동(초기 admin 비밀번호는 **실행 셸에서만** 지정, 기록 금지), 프론트 `npm run dev`(프록시, MSW 비활성).
2. API_SPEC **10절 점검표 전 행**과 API-01~22 각각의 정상 1건 + 대표 오류 1건 이상을 화면으로 수행. CSRF 흐름(1.5), 세션 만료·무효(1.6) 포함.
3. 불일치는 고치지 말고 먼저 분류해 결과 보고에 기록: (a) 프론트가 계약과 다름 → 이 TASK에서 수정 (b) 백엔드가 계약과 다름 → PL에 보고(개발자1 수정 TASK로 지시) (c) 계약 자체 미정의·모순 → AA 확인 필요.
4. 단일 JAR(TASK-018)로 기동해 SPA 새로고침(`/codes`, `/accounts`) 동작 확인.

### 완료 기준
점검 결과표(항목·결과·분류) 기록, (a) 수정 후 프론트 테스트 전체 통과. (b)(c) 잔여 건은 PL 판단으로 후속 TASK.

---

## TASK-021 MSW 로그인 목 빈 값 400 반영 (DEC-045 — REVIEW A-5 해소)

**설계 단위**: FE-1 보완 / **REQ**: REQ-012 / **API**: API-15 / **선행**: TASK-013 / **공수**: 0.25인일

1. `mocks/handlers/auth.ts`: API_SPEC **6.1 빈 값 판정 표**대로 — 아이디(누락·null·앞뒤 공백 제거 후 빈 값) 또는 비밀번호(누락·null·`""`만) 중 하나라도 빈 값이면 400 `VALIDATION_FAILED`, 빈 필드만 `fieldErrors`(사유 "필수 입력 항목입니다."). 공백뿐 비밀번호는 401 `AUTH_LOGIN_FAILED`.
2. `mocks/auth.test.ts`: 한쪽 빈 값(각각)·둘 다 빈 값·누락·null·공백뿐 비밀번호.
3. 화면 동작 변화 없음(SCREEN_DESIGN 5절) — 기존 LoginPage 테스트 통과로 확인.

---

## TASK-022 로그인 상태 화면 이동 규칙 (DEC-046 — REVIEW A-6 해소)

**설계 단위**: FE-1·FE-2 보완 / **REQ**: REQ-012 / **화면**: SCR-001, SCR-002 / **선행**: TASK-013 / **공수**: 0.75인일 / **TASK-019 착수 전 완료**

### 읽을 설계
SCREEN_DESIGN **4절**("주소 직접 접근 시 이동 규칙" 표), 5·6절 진입 조건, DECISION_LOG DEC-046

### 작업 내용
1. 라우트 가드에 신규 규칙: 로그인 상태 `/login` → 변경 필요면 `/password-change`, 아니면 `/codes` / 변경 불필요 상태 `/password-change` → `/codes`. 기존 규칙(비로그인 → `/login`, 변경 필요 → `/password-change` 되돌림)은 유지.
2. API-17 확인이 끝난 뒤 판정(로딩 중 이동 보류), 안내 문구 없음, `replace` 이동.
3. API-18은 변경 불필요 상태에서도 호출 가능(API_SPEC 6.4) — 이 규칙은 화면 이동에만 적용.

### 테스트
4절 표 8행 각각, 로그인 성공 직후 이동(SCR-002/SCR-003)·변경 성공 후 `/codes` 이동과 충돌 없음, 뒤로 가기 시 반복 이동 없음.

---

## 부록. 리뷰 시 PL 확인 항목 (미리 공개)
- 화면 문구가 SCREEN_DESIGN·API 메시지와 글자 단위 일치
- `src/api/` 외 `fetch` 호출 없음, `types.ts`가 API_SPEC과 1:1
- 목 핸들러가 계약(상태·코드·메시지·필드)과 일치
- 비밀번호 값 부재(소스·목·테스트), 비밀번호가 캐시·localStorage에 남지 않음
- `strict` 위반 억제(`any`, `@ts-ignore`) 사용 시 사유
