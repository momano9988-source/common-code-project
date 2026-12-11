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
| RV-003 | 2026-12-10 | TASK-001 (재리뷰) | **승인** | `./gradlew --no-daemon clean build` 성공 — 11 통과 / 0 실패 / skip 0 | 신규 지적 없음 | RV-001-1·2 해소. RV-001-3 해소(2026-12-11, `backend/gradlew` 100755 커밋 확인), RV-001-4는 TASK-009분 확인(RV-012 — 이름 공백·탭·줄바꿈만 거부 테스트), 상세분은 TASK-010 리뷰 시 확인 |
| RV-004 | 2026-12-11 | TASK-003 | **조건부 승인** | `./gradlew --no-daemon clean build` 성공 — 전체 94 통과 / 0 실패 / skip 0(14개 클래스) | RV-004-1(낮음), RV-004-2~3(참고), AA 결정 대기 1건(A-2) | RV-004-1은 TASK-018 리뷰 시 확인. RV-004-2 보완 확인(RV-007). A-2 해소(DEC-044, RV-007) |
| RV-005 | 2026-12-11 | TASK-004 | **조건부 승인** | RV-004와 같은 빌드 | 개발자 귀책 지적 없음. AA 결정 대기 1건(A-1, 높음 — 설계 결함) | A-1 해소(DEC-043) — `PasswordPolicy` 반영 확인(RV-007). TASK-006~008은 같은 부품 사용 여부만 각 리뷰에서 확인 |
| RV-006 | 2026-12-11 | TASK-012 | **조건부 승인** | typecheck·lint·build 성공, `npm test -- --run` 11 파일 **91 통과 / 0 실패**, `prettier --check` 통과 | RV-006-1~2(낮음), RV-006-3~4(참고), AA 결정 대기 3건(A-2~A-4) + 확인 1건(A-5) | RV-006-1 해소(RV-013). RV-006-2 해소(RV-010), RV-006-4 해소(RV-009). A-2~A-4 해소. RV-006-3(A-5)은 DEC-045로 해소 — 목 반영은 TASK-021 |
| RV-007 | 2026-12-11 | TASK-003·004 사후 보완(DEC-043·044, RV-004-2) | **승인** | 아래 RV-007~010 공통 — 백엔드 전체 148 통과 / 0 실패. 커밋 분리 상태 단독 빌드: DEC-043분까지 104/0, DEC-044·RV-004-2분까지 114/0 | 신규 지적 없음 | A-1·A-2 해소 확인 |
| RV-008 | 2026-12-11 | TASK-005 | **조건부 승인** | `./gradlew --no-daemon clean build` 성공 — **148 통과 / 0 실패 / skip 0**(17개 클래스), `ccm-0.1.0.jar` 생성 | RV-008-1(낮음), RV-008-2~4(참고), AA 결정 대기 A-5·A-7 | A-5 해소(DEC-045), A-7 해소(DEC-047). RV-008-1은 DEC-045 기대값으로 바꿔 **TASK-020**에서 조치(TASK-020 리뷰 시 확인). A-7 구현·실측은 TASK-018 |
| RV-009 | 2026-12-11 | TASK-012 사후 보완(DEC-043·044, A-4 주석) | **승인** | 아래 공통 — 프론트 14 파일 127 통과. 커밋 분리 상태 단독 실행: 12 파일 **103** 통과 / 0 실패, typecheck·lint·build 성공 | 신규 지적 없음(보고 건수 오기 1건 — 참고) | RV-006-4 해소 |
| RV-010 | 2026-12-11 | TASK-013 | **조건부 승인** | typecheck·lint·build 성공, `npm test -- --run` **14 파일 127 통과 / 0 실패** | RV-010-1(참고), AA 결정 대기 A-6 + AA 통보 | RV-006-2 해소. A-6 해소(DEC-046) — 라우트 가드 반영은 **TASK-022**(TASK-019 착수 전, TASK-022 리뷰 시 확인) |
| RV-011 | 2026-12-11 | TASK-006 | **승인** | `./gradlew --no-daemon clean build` 성공 — **198 통과 / 0 실패 / skip 0**(20개 클래스), TASK-006분 26(InitialAdminInitializer 19 + InitialAdminStartup 7). 커밋 분리 단독 빌드는 RV-011~013 공통 표 | RV-011-1~3(참고) | - |
| RV-012 | 2026-12-11 | TASK-009 | **승인** | RV-011과 같은 빌드 — TASK-009분 **CodeGroupApi 24 통과 / 0 실패** | RV-012-1~2(참고), AA 결정 대기 A-8·A-9(비차단) | A-8·A-9 결정 시 반영 |
| RV-013 | 2026-12-11 | TASK-014 | **조건부 승인** | typecheck·lint·build 성공, `npm test -- --run` **16 파일 177 통과 / 0 실패** | RV-013-1(낮음), RV-013-2~3(참고) | RV-006-1 해소. RV-013-1 해소(RV-019) |
| RV-014 | 2026-12-11 | TASK-020 | **승인** | 아래 RV-014~019 공통 — 백엔드 전체 **238 통과 / 0 실패**(22개 클래스, AuthApiTest 37). 단독 빌드(HEAD + TASK-020) **202 / 0** | RV-014-1(참고), AA 결정 요청 A-10(비차단) | RV-008-1 해소 |
| RV-015 | 2026-12-11 | TASK-010 | **승인** | 같은 빌드 — CodeDetailApiTest **21 / 0**. 단독 빌드(HEAD + TASK-010) **219 / 0** | 신규 지적 없음. AA 결정 요청 A-11(비차단), A-8·A-9 계속 | RV-001-4 상세분 해소(RV-001-4 전체 해소) |
| RV-016 | 2026-12-11 | TASK-007 | **조건부 승인** | 같은 빌드 — AccountApiTest **15 / 0**. 단독 빌드(HEAD + TASK-007) 공통 표 참조 | RV-016-1(낮음), RV-016-2~3(참고) | RV-011-3 판단(RV-016 ③). RV-016-1은 TASK-007 커밋 전 확인(늦어도 TASK-008 리뷰 시) |
| RV-017 | 2026-12-11 | TASK-021 | **승인** | 프론트 전체 **19 파일 247 / 0**(무부하 3회). 단계 실행(HEAD + TASK-021) typecheck·lint·build 성공, 테스트 181건 — 간헐 실패는 TASK-022 이전부터 있던 테스트 격리 문제(RV-018 ④) | 신규 지적 없음 | RV-006-3(A-5) 목 반영 완료 |
| RV-018 | 2026-12-11 | TASK-022 | **승인** | 단계 실행(HEAD + TASK-021·022) **17 파일 200 / 0**, typecheck·lint·build 성공. 전체는 RV-017과 같음 | RV-018-1(참고) | A-6(DEC-046) 라우트 가드 반영 확인 — TASK-019 착수 조건 충족 |
| RV-019 | 2026-12-11 | TASK-015 | **승인** | 전체 **19 파일 247 / 0**(무부하 3회), `prettier --check` 통과, `dist`에 MSW 없음 | RV-019-1(참고). 실서버 정합 차이 A-10·A-11 | RV-013-1 해소 |

---

## RV-014~019 공통: PL 재실행·확인 결과 (2026-12-11)

| 확인 | 결과 |
|---|---|
| 범위 | `git status`·`git diff` — 개발자1은 `backend/`만(수정 6, 신규 17 = main 15·test 2), 개발자2는 `frontend/`만(수정 13, 신규 10) + TASKS.md 6절 결과 보고 6행. `backend/build.gradle.kts`, `frontend/package.json`·`package-lock.json` 변경 없음(의존성 추가 없음). `docs/` 그 외 변경 없음 |
| 백엔드 `./gradlew --no-daemon clean build` (JDK Temurin 25.0.5, Docker 실행 중) | **성공**(1분 13초), `ccm-0.1.0.jar` 생성. 테스트 XML 기준 **238 통과 / 0 실패 / skip 0**(22개 클래스) — 기존 198 + AuthApiTest +4(33→37) + CodeDetailApiTest 21 + AccountApiTest 15. 개발자 보고와 일치. `@DisplayName` REQ-ID 누락: **AccountApiTest 15건 전부**(RV-016-1), AuthApiTest·CodeDetailApiTest 0건 |
| 백엔드 커밋 분리 단독 빌드 | 임시 worktree 3개(스크래치, 확인 후 삭제)에 HEAD + 해당 TASK 파일만 복사해 `clean build`: TASK-020 **202 / 0**(20개 클래스), TASK-010 **219 / 0**(21개 클래스), TASK-007 **213 / 0**(21개 클래스). 세 TASK의 파일은 겹치지 않는다(**TASK-020과 TASK-010이 함께 건드린 파일 없음** — TASK-020은 `account/`, TASK-010은 `code/`만). 각 TASK가 HEAD 위에서 단독으로 빌드되므로 커밋 순서와 무관하게 중간 상태가 깨지지 않으며, 셋을 합친 상태가 위 전체 빌드(238)다 |
| 프론트 (Node v26.15.0) | `npm run typecheck` 성공 / `npm run lint` 성공(비타입 규칙, DEC-042) / `npx prettier --check .` 통과 / `npm test -- --run` **19 파일 247 통과 / 0 실패를 무부하 3회 연속**(stderr 경고 0) / `npm run build` 성공(청크 크기 경고만 — 기존과 같음, `dist`에 MSW·워커 없음) |
| 프론트 커밋 단계 실행 | 임시 worktree(`node_modules`는 원본 연결): HEAD + TASK-021 — typecheck·lint·build 성공, 테스트 181건 4회 중 2회 통과·1회 1건 실패(세션 만료 "안내" 대화상자가 로그인 화면을 가림 — 개발자2가 보고한 누수 증상, 조치 전 `setup.ts`)·1회 12건 시간 초과(백엔드 빌드 동시 실행 부하). HEAD + TASK-021·022 — typecheck·lint·build 성공, **17 파일 200 / 0** |
| 부하 조건 비교(간헐 실패 판단 근거) | 백엔드 단독 빌드(Testcontainers)와 동시에 현재 트리 테스트 2회: 1회 247 통과, 1회 3건 `TestTimeoutError`(5초). 무부하 3회는 모두 통과 → RV-018 ④·RV-018-1 |
| 중단 사고 재점검(파일 손상) | 변경·신규 소스 46개: NUL 0, 병합 충돌 표식 0, UTF-8 디코딩 실패 0, U+FFFD 0, 파일 끝 줄바꿈 누락 0, CR 0, `XX` 0(`XSRF` 제외) |
| 비밀정보 | `backend/.env`의 개발 DB 비밀번호 값: 변경·신규 파일·`docs/tasks`·`backend/build/test-results` 0건. BCrypt 해시 형태 0건. 테스트 비밀번호는 실행 시 UUID·`crypto.randomUUID()`로 생성(고정 문자열은 공백뿐 비밀번호 401 확인용 `'   '` 1건뿐 — 비밀 값 아님) |
| `.gitignore` | `backend/.env`·`backend/build`·`frontend/dist`·`frontend/node_modules` 무시 확인. 미추적 파일은 전부 `backend/src`·`frontend/src` 소스 |
| 참고 | 코드값 정렬 확인(A-11)은 작업 PC에 남은 기존 `ccm-postgres` 컨테이너(`postgres:18.7`, `en_US.utf8`)에서 테이블을 쓰지 않는 조회 전용 쿼리 1회로 했다 |

---

## RV-014 TASK-020 로그인 빈 값 400 반영 (개발자1) — 승인

### 확인 결과
| 항목 | 결과 |
|---|---|
| 빈 값 판정(API_SPEC 6.1 표, DEC-045) | 조건 `&&` → `\|\|`, 빈 필드만 `fieldErrors`("필수 입력 항목입니다."), 둘 다 비면 2건. 아이디 = 누락·null·정규화 후 빈 값(공백뿐 포함), 비밀번호 = 누락·null·`""`만. 계정 조회 전 판정 — 없는 아이디·있는 아이디의 400 본문 동일(테스트) |
| 공백뿐 비밀번호 | 빈 값 아님 → 해시 비교 → 401 `AUTH_LOGIN_FAILED`(테스트) |
| RV-008-1 | `loginId` 누락·null, `password` 누락·null 4가지 → 400(500 없음). **해소** |
| 타입 불일치 | `"loginId": 123` → 400 `BAD_REQUEST`. `LoginRequest` 두 필드에만 문자열 토큰만 받는 `StrictStringDeserializer` 적용 |
| 변경 범위(지시서 3항) | 세션 재발급·CSRF·감사 로그·72바이트 처리 코드 변경 없음(diff 확인) |

### 개발자 판단 사항 — PL 판단
| 내용 | 판단 |
|---|---|
| ① 숫자→문자열 강제 변환을 로그인 DTO에서만 막음 | **승인.** 지시서 테스트 항목(`"loginId": 123` → `BAD_REQUEST`, API_SPEC 6.1)을 충족하는 최소 변경이고 다른 API 동작을 바꾸지 않는다. 다른 DTO까지 같은 규칙을 적용할지는 API_SPEC 2절 "JSON 타입 불일치"의 범위 해석이라 **AA 결정 요청(A-10)** — PL은 판단하지 않는다 |
| ② 빈 값 400에서 로그인 실패 감사 로그(WARN)를 남기지 않음 | **승인.** 계정 조회 전의 요청 검증 오류이며 TASK-005의 "둘 다 빈 값 400"과 같은 처리다. 8.2 "로그인 실패"는 인증 시도 실패로 본다. 설계서 명시는 AA 통보 |

### 지적 사항
| 번호 | 심각도 | 내용 | 조치 |
|---|---|---|---|
| RV-014-1 | 참고 | 타입 불일치 테스트가 `loginId` 숫자 1가지만 다룬다(`password` 숫자·배열·객체 미검증). 두 필드가 같은 역직렬화기를 쓰므로 동작은 같다 | 조치 불필요 |

---

## RV-015 TASK-010 상세코드 API (개발자1) — 승인

### 확인 결과
| 항목 | 결과 |
|---|---|
| API-06(4.1) | 그룹 단위 전체(페이징·쿼리 없음), 삭제(S·G) 제외, 사용·미사용 모두, 정렬 `sortOrder → detailCode`, `{data:{items}}`, 빈 배열, 그룹 없음·삭제 404 `GROUP_NOT_FOUND`. 조회 `readOnly` |
| API-07(4.2) | 코드 대소문자 무관, 404 `GROUP_NOT_FOUND`/`DETAIL_NOT_FOUND` 구분(삭제 상세 포함) |
| API-08(4.3, 6.3) | 정규화·검증 → 그룹 잠금(없음·삭제 404 — 삭제 그룹 하위 재등록 복원 불가, DEC-025) → (그룹, 코드) 행 잠금 → 신규 201 / 사용 중(미사용 포함) 409 `DETAIL_CODE_DUPLICATE` / 삭제(S) → 입력값 덮어쓰기 복원 200, 등록 정보 유지·수정 정보 갱신·삭제 정보 초기화. 메시지 2종 API_SPEC 글자 단위 일치. 동시 신규 등록 201 + 409(23505만 변환), 그룹 간 같은 상세코드 허용 |
| API-09(4.4, 6.6) | 잠금 후 삭제 확인, 전체 덮어쓰기(설명·비고 비움 포함), 본문 `detailCode` 무시, `updated_*`만 갱신, "수정되었습니다." |
| API-10(4.5, 6.4) | `del_type='S'`, 삭제자·삭제일시, `updated_*` 불변, 응답 `{groupCode, detailCode}`, "삭제되었습니다.", 이미 삭제 404(삭제 정보 덮어쓰지 않음). 삭제 → 재등록 → 그룹 삭제 왕복에서 복원 상세가 `G`로 연동(불변식 6.2) |
| 트랜잭션·시각 | Service 메서드 = 트랜잭션, `now` 트랜잭션당 1회(마이크로초 절삭). 상태 전이는 `CodeDetail` 도메인 메서드(overwrite·delete·restoreByReregistration) |
| 감사 | 컬럼은 `CurrentUser.loginId()`(RV-008 판단 준수). 로그 `DETAIL_RESTORED`(via=REREGISTER)·`DETAIL_DELETED` INFO |
| DTO·검증 | `record` DTO, 엔티티 직접 반환 없음. TASK-009 부품 재사용(`@ValidSortOrder`·`InputNormalizer`·`useYn` 문자열 검증). 코드 필수 1건, 이름 공백·탭·줄바꿈만 거부(등록·수정) — **RV-001-4 상세분 해소**. 100/101자, 500/501자, 정렬순서 경계·소수 `VALIDATION_FAILED`, 문자열 `BAD_REQUEST` |
| 보안 | 비로그인 401, CSRF 누락 403. 해석 불가 본문 `BAD_REQUEST`, Content-Type 없음 415 |

### 개발자 판단 사항 — PL 판단
| 내용 | 판단 |
|---|---|
| ① 등록·수정·삭제에서 소속 그룹 행을 `FOR UPDATE`로 먼저 잠금(6.3은 "그룹 조회"만 명시) | **승인.** 6.1 원칙("대상 행을 잠근 뒤 상태 확인", 잠금 순서로 교착 회피)에 맞고 응답 계약은 바뀌지 않는다. 잠금이 없으면 그룹 삭제(그룹 잠금 → 연쇄 UPDATE)와 상세 등록이 겹칠 때 등록 쪽이 "그룹 사용 중"으로 읽고 INSERT해, 커밋 후 **삭제된 그룹 아래 사용 중 상세**가 남는다(관리 화면·팝업 어디에도 나타나지 않고 그룹 복원 대상(`G`)도 아님). 잠금 순서 그룹 → 상세는 6.4 그룹 삭제와 같아 교착이 없고, 같은 그룹 안의 상세 변경이 직렬화되는 부수 효과는 AS-07 규모에서 문제 없다. 6.3 문언 보완은 AA 통보. **TASK-011 지시**: API-14 상세 복원에서 그룹을 잠가야 하면 반드시 그룹을 먼저 잠근다(상세 잠금 후 그룹 `FOR UPDATE`는 이 경로와 교착 가능 — 6.4 표의 "상세 잠금 → 그룹 확인"은 그룹을 잠그지 않는 조회로 읽는다) |
| ② 감사 로그 `DETAIL_RESTORED`·`DETAIL_DELETED` 추가(지시서에 없음) | **승인.** ARCHITECTURE 8.2 "코드 삭제·복원(팝업·재등록), 연쇄 삭제 — INFO, 수행자·대상 코드·건수"에 해당하는 필수 이벤트이며, 지시서에 적지 않은 것은 PL 기재 누락이다. 단건이라 건수 키는 생략(대상 1건)해도 된다. 키 형식은 `GROUP_*`와 같다. TASK-011 팝업 상세 복원은 `DETAIL_RESTORED via=POPUP` + 건수 |
| ③ 응답 `groupCode`는 경로 값이 아니라 DB 값 | **승인.** 경로 값도 대문자 정규화되므로 결과가 같고, 저장된 값을 돌려주는 편이 정확하다 |

### 지적 사항
- 신규 지적 없음. 정렬 기준(DB 로캘)에 따른 목과의 차이는 AA 결정 요청(A-11), 길이 단위·공백 범위는 A-8·A-9(TASK-009와 같은 방식 — 결정 시 상세 DTO도 같은 부품이라 함께 반영됨).

---

## RV-016 TASK-007 계정 관리 API (개발자1) — 조건부 승인

### 확인 결과
| 항목 | 결과 |
|---|---|
| API-19(7.1) | `loginId` 오름차순, 페이징 없음, `self`(로그인 본인만 true), `passwordChangeRequired`, 감사 필드, 응답 `{data:{items}}`. 응답 JSON에 `password`·`hash` 키 없음(테스트). 비로그인 401, 변경 필요 상태 403 |
| API-20(7.2) | 아이디 정규화(대문자·앞뒤 공백 → 소문자 저장) 후 `@ValidLoginId`, 비밀번호 `@ValidPassword`(`PasswordPolicy`, DEC-043 — 인코딩 전 검증), 중복 409 `ACCOUNT_ID_DUPLICATE`(대소문자 달라도), 동시 등록 UNIQUE(23505) → 409, `pw_change_required=Y`(DEC-037), 등록자·수정자 = `CurrentUser`, 201 + "계정이 등록되었습니다." |
| API-21(7.3, 5.4·5.5) | 경로 아이디 정규화 → 잠금 조회(없음 404) → [본인] `currentPassword` 필수·일치 → 규칙 → 현재와 동일 불허(본인·타인 모두 대상 계정 기준). 타인: `currentPassword` 무시, Y·버전+1·수정자 = 관리자, 대상 기존 세션 401, 다음 로그인 `passwordChangeRequired=true`. 본인: N·버전+1, 현재 세션 유지(세션 버전 갱신). "비밀번호가 변경되었습니다." |
| API-22(7.4, 6.7) | 계정 행 전체 잠금(`findAllForUpdate`, PK 순) → 404 → `ACCOUNT_DELETE_SELF` → `ACCOUNT_DELETE_LAST`, 물리 삭제 204, 대문자 경로 허용, 삭제 계정 세션 401, 같은 아이디 재등록 가능. 2개 계정 상호 동시 삭제 3회 반복 — 매회 정확히 1건 삭제·계정 0건 없음 |
| 감사(8.2) | `ACCOUNT_CREATED`·`ACCOUNT_DELETED`(수행자·대상), `PASSWORD_CHANGED`(수행자·대상·`scope=SELF\|OTHER`), 본인 강제 변경 해제 시 `PASSWORD_FORCED_CHANGE_COMPLETED`. 비밀번호·해시 미출력 |
| 구조 | Service 메서드 = 트랜잭션, 목록 `readOnly`. `record` DTO, 엔티티 직접 반환 없음. 처리 순서 종속 검증은 `FieldValidationException`(RV-008 ⑤) |

### 개발자 확인 요청 — PL 판단
| 내용 | 판단 |
|---|---|
| ① 경로 아이디 형식 오류는 404 `ACCOUNT_NOT_FOUND` | **승인.** 형식에 맞지 않는 아이디는 저장될 수 없으므로 "대상 계정 없음"(API_SPEC 7.3·7.4의 404)과 같다. 경로 변수는 입력란이 없어 `VALIDATION_FAILED`+`fieldErrors`로 표시할 곳이 없고, 2절의 경로 변수 `BAD_REQUEST`는 타입 변환 실패(문자열 경로에는 해당 없음)다. 그룹·상세 경로 코드도 형식 검증 없이 404다(TASK-009·010). 명세 명시는 AA 통보 |
| ② `ACCOUNT_DELETE_LAST`는 경합에서만 도달 | **승인(설계 순서의 결과).** 6.7 순서상 요청자 계정이 남아 있으면 남은 1개는 요청자 본인뿐이라 `ACCOUNT_DELETE_SELF`가 먼저 걸린다. 따라서 `LAST`는 요청자 계정이 세션 검증 통과 뒤 삭제된 경합에서만 나오며, 상호 동시 삭제의 패자가 401(세션 검증 단계) 또는 409(잠금 후)인 것도 정확하다. 서비스 직접 호출로 검증한 방식 수용. TASK-017 화면은 계정 1개일 때 [삭제]를 막으므로 영향 없다 |
| ③ 공유 테스트 DB의 다른 계정을 JDBC로 임시 삭제 후 같은 PK로 복원 | **허용.** RV-011-3의 취지는 "빈 DB를 가정하지 말고 admin 행이 있다는 전제로 작성"이며, 목록·건수 테스트는 상대값·포함 여부로 그 취지대로 작성되었다. 지시서 테스트 항목인 "계정 2개에서 서로 동시 삭제"와 "마지막 1개"는 전체 계정 수가 2·1이어야만 검증할 수 있어 공유 DB에서는 다른 계정을 잠시 치우는 것 외에 방법이 없다. 복원은 `finally`에서 같은 PK·전체 컬럼으로 하고, JUnit 병렬 실행 설정이 없어(`junit-platform.properties` 없음) 다른 테스트 클래스와 겹치지 않는다. 주의 사항은 RV-016-2 |
| ④ 본인 `currentPassword` 누락 → `VALIDATION_FAILED` + `fieldErrors[currentPassword]`("필수 입력 항목입니다.") | **승인.** 지시서 3항·API_SPEC 7.3(400 `VALIDATION_FAILED`)·2절 필수 문구와 일치하고 API-18(TASK-005)과 같은 방식이다. TASK-017 계약과도 맞다(`types.ts` `AccountPasswordChangeRequest.currentPassword?`, 화면은 빈 값을 먼저 막음 — SCREEN_DESIGN 9.2·6절). **TASK-017 지시**: 목 API-21은 서버와 같은 순서로 응답(본문 `newPassword` 빈 값 → `newPassword` 필수 / 본인 `currentPassword` 누락 → `currentPassword` 필수 / 불일치 → `AUTH_CURRENT_PASSWORD_MISMATCH` / 규칙 위반 → `newPassword` 비밀번호 사유 / 현재와 동일 → `AUTH_PASSWORD_SAME_AS_CURRENT`), P2는 `fieldErrors.currentPassword`를 현재 비밀번호 입력란 아래 표시 |
| ⑤ BCrypt 72바이트 비교 헬퍼 중복 | RV-016-3 |

### 지적 사항
| 번호 | 심각도 | 내용 | 조치 (담당 / 확인 시점) |
|---|---|---|---|
| RV-016-1 | 낮음 (완료 기준 위반) | `AccountApiTest`의 `@DisplayName` **15건 모두 REQ-ID가 없다**(TECH_STACK 8.2, TASKS.md 4절 2항). 다른 테스트 클래스는 모두 표기 | dev-backend / **TASK-007 커밋 전**. 각 `@DisplayName`에 `REQ-011`(비로그인·CSRF 행은 `REQ-012` 병기 가능) 추가, `./gradlew --no-daemon clean build` 결과(238건 유지)를 TASKS.md 결과 보고에 기록. 커밋이 먼저 되면 별도 `[TASK-007]` 커밋으로 조치하고 **TASK-008 리뷰 시** 확인 |
| RV-016-2 | 참고 | `withOnlyAccounts`의 복원 SQL이 `account` 컬럼 10개를 직접 나열한다. 이후 `account`에 컬럼이 추가되면(스키마 변경 — PM 승인 사항) 이 SQL도 함께 고쳐야 하며, JUnit 병렬 실행을 켜면 다른 테스트와 충돌한다 | 조치 불필요(현행 유지). 해당 변경 시 재검토 |
| RV-016-3 | 참고 | 72바이트 초과 입력을 불일치로 처리하는 비교(`matches`)가 `AuthService`·`AccountService`에 같은 코드로 중복된다. 동작은 같다 | dev-backend / 다음에 계정 코드를 고칠 때(TASK-008 또는 결함 조치) `account/service` 한 곳으로 공통화 권고 — 필수 아님 |

---

## RV-017 TASK-021 MSW 로그인 목 빈 값 400 (개발자2) — 승인

| 항목 | 결과 |
|---|---|
| 목 판정(API_SPEC 6.1 표) | 누락·null → 빈 값, 아이디 정규화(`toLoginId`) 후 빈 값, 비밀번호 `""`만 빈 값 → 400 `VALIDATION_FAILED`, 빈 필드만 `fieldErrors`, 계정 존재 여부 무관. 공백뿐 비밀번호 401 `AUTH_LOGIN_FAILED` |
| 타입 불일치 | 문자열이 아닌 `loginId`·`password` → 400 `BAD_REQUEST` — 서버(TASK-020 `StrictStringDeserializer`)와 같은 결과 |
| 테스트 | `mocks/auth.test.ts` 기존 2건 수정·신규 4건(한쪽 빈 값 각각·둘 다·누락·null·공백뿐 비밀번호·타입 불일치). LoginPage 기존 테스트 통과 — 화면 변화 없음(SCREEN_DESIGN 5절) |
| 목 한계(개발자 보고) | 비밀번호를 저장하지 않아 공백뿐 비밀번호를 무조건 401로 둠 — **승인.** DEC-043상 유효한 비밀번호에 공백이 없으므로 서버 결과와 같다 |

- 지적 없음. RV-006-3(A-5) 목 반영 완료. 단계 실행의 간헐 실패는 이 TASK와 무관(RV-018 ④).

---

## RV-018 TASK-022 로그인 상태 화면 이동 규칙 (개발자2) — 승인

### 확인 결과
| 항목 | 결과 |
|---|---|
| 4절 표 8행 | `/login` → `RedirectIfAuthenticated`(로그인 상태면 변경 필요 `/password-change`, 아니면 `/codes`), `/password-change` → `RequireAuth` 안 `RequirePasswordChangePending`(변경 불필요면 `/codes`), 그 외 → 기존 `RequireAuth`·`RequirePasswordChanged` 유지. 8행 각각 테스트 |
| 판정 시점·방식 | API-17 확인 중에는 `AuthLoading`만 표시(이동·화면 표시 보류), 이동은 모두 `<Navigate replace>`, 안내 문구 없음. 뒤로 가기 반복 이동 없음(테스트 4건) |
| 기존 흐름과의 충돌 | 세션 만료 401은 `ApiErrorBridge`가 `markUnauthenticated()` 후 `/login`으로 이동하므로 새 가드가 되돌리지 않는다. 로그아웃도 상태를 먼저 비운다. API-18 호출 경로는 변경 없음(6.4) |
| 타입 기반 검사 대체(DEC-042) | 성공 후 `await navigate(...)` 2곳 제거, 신규 Promise 없음. 미처리 거부 없음 |

### 개발자 판단 사항 — PL 판단
| 내용 | 판단 |
|---|---|
| ① 로그인·변경 성공 후 이동을 페이지 `navigate`가 아니라 가드가 맡음 | **승인.** 같은 이동을 두 곳에서 하면 이동·기록이 중복된다. 상태 변경 → 가드 replace 한 경로로 모아 "스낵바 1회·이동 1회·뒤로 가기 반복 없음"을 테스트로 확인했다. 변경 성공 시 스낵바를 먼저 띄우고 상태를 바꾸는 순서도 맞다 |
| ② `App.test.tsx`의 "로그인 상태에서 `/login`·`/password-change` 표시" 기대 수정 | **승인.** DEC-046과 모순되는 기대였다. 비로그인 `/login` 표시 테스트로 대체 |
| ③ 비로그인 `/login`도 확인 중에는 로딩 먼저 | **승인.** 4절 "API-17 결과 확인 뒤 적용"과 지시서 2항 |
| ④ `test/setup.ts`: 진행 중 요청 추적 → 화면 해제 후 종료 대기 → 목 초기화, 비동기 대기 1초 → 4초 | **타당(승인).** 원인은 공통 오류 처리 연결(`setCommonErrorHandlers`)이 모듈 전역이라, 앞 테스트에서 응답 전이던 요청이 목 DB 초기화 뒤 401로 돌아오면 **다음 테스트**의 `ApiErrorBridge`가 세션 만료 대화상자를 띄우는 것이다. PL이 조치 전 상태(HEAD + TASK-021)에서 같은 증상("안내" 대화상자가 로그인 화면을 가림)을 재현했다 — TASK-022 이전부터 있던 테스트 격리 결함이며 가드 테스트 추가로 빈도가 올랐다. 조치는 "화면 해제(연결 해제) → 진행 중 요청 종료 대기 → 초기화" 순서로 원인을 직접 끊으며 제품 코드를 바꾸지 않는다. 대기 4초는 별개의 부하 완화책이다 — 한계는 RV-018-1. `src/api/client.ts`만 `fetch`를 쓰므로(부록 확인 항목) `fetch` 래핑으로 모든 요청이 추적된다 |

### 지적 사항
| 번호 | 심각도 | 내용 | 조치 |
|---|---|---|---|
| RV-018-1 | 참고 | 비동기 대기(4초)가 테스트 제한(5초)에 가까워, CPU 부하가 크면 요소 미발견 대신 `TestTimeoutError`로 실패한다. 백엔드 빌드와 동시에 돌린 조건에서 조치 후 트리도 2회 중 1회 3건 시간 초과가 났다(조치 전 트리는 같은 조건 4회 중 1회 12건). 무부하 3회는 모두 통과. 또 끝나지 않는 요청이 있으면 `afterEach`가 훅 제한 시간까지 기다린다(현재 그런 테스트 없음) | 조치 불필요. 결과 보고 수치는 다른 무거운 작업과 동시에 돌리지 않은 실행으로 기록한다. 무부하에서 간헐 실패가 다시 보이면 dev-frontend가 `testTimeout`을 `asyncUtilTimeout`보다 충분히 크게(2배 이상) 두는 안을 보고 |

---

## RV-019 TASK-015 공통코드 관리 — 상세 영역 (개발자2) — 승인

### 확인 결과
| 항목 | 결과 |
|---|---|
| 상세 목록(7.3) | 그룹 단위 전체, 열 7개(순서·상세코드·상세코드명·사용·수정자·수정일시·[수정][삭제]), 정렬 `sortOrder → detailCode`, 미사용 흐린 글씨, 헤더 "상세코드 - {코드} {이름} ({n}건)", 수정자 `#SYSTEM` → "시스템" |
| 강조(AQ-21) | 마지막 [조회]의 `detailName` 조건(`conditions`) 기준, 앞뒤 공백 제거·대소문자 무시 부분 일치, 조건 없으면 강조 없음, 조회하지 않은 입력값은 무시 |
| [등록] | 그룹 선택 시에만 활성 |
| SCR-003-P2(7.4) | 상단 "그룹코드: {코드} ({이름})" 읽기 전용, 수정 시 API-07 최신 조회(`gcTime: 0`)·코드 읽기 전용, 기본값 사용·0, 즉시 검증 시점 RV-010 규칙, 저장 4분기(신규 스낵바 / 복원 서버 `message` 대화상자 → [확인] 후 재조회 / 409 코드 입력란 아래 / `VALIDATION_FAILED` 입력란별), 404 2종 처리 |
| 삭제(7.5) | 확인 문구 "상세코드 {코드}({이름})를 삭제하시겠습니까? 삭제된 코드는 [삭제 코드 관리]에서 복원할 수 있습니다." 글자 단위 일치, 결과는 서버 `message`, 상세·그룹(상세수) 재조회 |
| RV-013-1 | 목 API-03 재등록 복원 시 복원 상세(`G`)의 `updatedBy`·`updatedAt`을 복원 계정·시각으로 갱신, `S`는 그대로 + `groups.test.ts` 1건. **해소** |
| 오류 처리 규칙 | catch한 오류는 `showApiError`, `error.message` 직접 표시는 409 코드 입력란(7.4)뿐. 쿼리 재시도 없음(RV-013) |
| 타입 기반 검사 대체(DEC-042) | `onConfirm={() => void confirmDeleteDetail()}`, `void submit()`, `void queryClient.invalidateQueries(...)`. `confirmDeleteDetail`·`submit`은 `try/catch/finally`, 목록 `queryFn`은 잡은 뒤 다시 던짐. 미처리 거부 없음 |
| `api/details.ts` | API-06~10 경로·메서드·본문이 API_SPEC 4절과 일치, 경로 코드 `encodeURIComponent`, `fetch` 직접 호출 없음 |

### 실서버(TASK-010)와 목의 정합 대조 — 코드·테스트 대조(실연동은 TASK-019)
| 항목 | 결과 |
|---|---|
| 응답 형식 | API-06 `{items}`, API-07 `CodeDetail`, API-08 `{detail, restored}`(201/200), API-09 `CodeDetail`, API-10 `{groupCode, detailCode}` — **일치** |
| message | "등록되었습니다." / "삭제되었던 상세코드 {코드}를 입력한 내용으로 복원했습니다." / "수정되었습니다." / "삭제되었습니다." — **글자 단위 일치** |
| 오류 코드 | `GROUP_NOT_FOUND`(목록·단건·등록·수정·삭제, 삭제 그룹 포함), `DETAIL_NOT_FOUND`(단건·수정·삭제, 삭제 상세 포함), `DETAIL_CODE_DUPLICATE`(미사용 포함), `VALIDATION_FAILED` 필드 키(`detailCode`·`detailName`·`description`·`useYn`·`sortOrder`·`remark`)·사유 문구 — **일치** |
| 판정 순서 | 본문 검증(400) → 그룹(404) → 상세(404/409) — 서버는 `@Valid`가 서비스보다 먼저라 **일치**. 경로 코드 대문자 변환, 응답 `groupCode` 대문자 — 일치 |
| 차이(화면 영향 없음 — 화면은 올바른 타입·코드만 보냄) | (a) 문자열 필드에 숫자(`detailName: 123`) — 서버는 "123"으로 저장, 목은 `BAD_REQUEST`. 숫자 문자열 `sortOrder: "5"` — 서버 수용, 목 `BAD_REQUEST`(RV-012-2) → **A-10**. (b) 정렬 — 서버는 DB 로캘(`en_US.utf8`) 비교, 목은 `localeCompare`라 밑줄 포함 코드 순서가 다르다(DB `A1 A9 AA A_B AB`, 목 `A_B A1 A9 AA AB`) → **A-11**(그룹 목록도 같음). (c) 길이 단위·공백 범위 → A-8·A-9(그룹과 같음) |

### 개발자가 임의로 정한 부분 — PL 판단
| 내용 | 판단 |
|---|---|
| (1) 상세 [등록]의 접근 가능한 이름 "상세코드 등록", 행 버튼 "{코드} 수정/삭제" | **승인.** 화면 표시는 설계대로 "등록"·"수정"·"삭제"이고 보조 기술 이름만 구분한다 |
| (2) 헤더 건수는 목록 로드 후 표시, 그룹 미선택 시 [등록] 비활성 표시 | **승인.** 7.3 "그룹 선택 시에만 활성"과 맞다 |
| (3) 상세 목록 조회 실패 문구 "상세코드 목록을 불러오지 못했습니다. 그룹코드를 다시 선택하세요."(설계 없음). 수정 모달 조회 실패 "상세코드를 불러오지 못했습니다."도 같은 종류 | **승인(현행 유지).** RV-013-2와 같은 종류의 상태 문구이며 오류 안내 자체는 공통 처리가 한다. 화면 문구 목록 반영은 AA 통보 |
| (4) 목록 조회 `GROUP_NOT_FOUND` → 서버 message 대화상자·선택 해제·그룹 재조회. 모달 열기·저장의 `DETAIL_NOT_FOUND` → 안내 후 모달 닫고 상세 재조회, `GROUP_NOT_FOUND` → 선택 해제·그룹 재조회. 삭제도 같은 분기 | **승인.** 7.4 "404 안내 후 목록 재조회"와 7.5 "삭제 그룹이 선택 중이었으면 상세 영역 비움"을 상세에 적용한 결과다. 그룹이 없으면 상세 재조회도 404가 되므로 선택 해제가 맞다 |
| (5) 상세 변경(등록·수정·삭제·복원) 후 상세 목록과 그룹 목록을 함께 재조회 | **승인.** 그룹 목록 상세수(7.2)는 상세 헤더 건수와 같은 값이어야 하므로 등록·복원·삭제 후 그룹 재조회가 필요하고(지시서 4항), 수정은 상세수가 바뀌지 않지만 상세코드명 검색 조건에 따라 그룹 목록 구성이 바뀔 수 있어 함께 재조회하는 편이 일관된다 |
| (6) 상세 쿼리 `gcTime: 0` / (7) 대화상자 제목 "상세코드 삭제"·"복원 안내" | **승인.** (7)은 RV-013 (5)와 같은 형식 |

### 지적 사항
| 번호 | 심각도 | 내용 | 조치 |
|---|---|---|---|
| RV-019-1 | 참고 | 상세 목록 `queryFn` 안에서 대화상자 표시·선택 해제(부수 효과)를 한다. 재시도 없음(RV-013)이라 요청 1회당 한 번만 실행되어 현재 문제는 없다 | 조치 불필요. 이후 쿼리 옵션(재시도 등)을 바꿀 때는 부수 효과를 오류 감시 `useEffect`로 옮긴다 |

---

## RV-014~019 AA·PM 결정 대기 항목 (PL은 판단하지 않음)
| ID | 항목 | 영향 | 제기 |
|---|---|---|---|
| A-10 | (비차단) **본문 필드 "JSON 타입 불일치"(API_SPEC 2절 → `BAD_REQUEST`)의 범위.** 서버는 Jackson 기본 설정으로 숫자를 문자열 필드에(`groupName: 123` → "123"), 숫자 문자열을 숫자 필드에(`sortOrder: "5"` → 5) 변환해 받아들인다. 로그인(API-15)만 TASK-020에서 엄격하게 막았다. MSW 목은 모두 `BAD_REQUEST`. 화면은 올바른 타입만 보내므로 사용자 영향 없음 | 엄격 적용이면 서버 전역 Jackson 설정 1곳 + 테스트(TASK-020 역직렬화기는 정리 대상), 현행 허용이면 목·명세 문언 조정. TASK-019 점검표 기록 대상 | 개발자1(TASK-020), PL(RV-012-2, RV-019) |
| A-11 | (비차단) **코드값 정렬의 문자열 비교 기준.** 서버 정렬(`groupCode`·`detailCode` 오름차순)은 DB 로캘을 따른다. 개발·테스트 DB(`postgres:18.7` 기본 `en_US.utf8`)는 밑줄을 낮은 비중으로 비교해 `A1 A9 AA A_B AB` 순이고, 목(`localeCompare`)은 `A_B A1 A9 AA AB`, 바이트 순(`C`)이면 `A1 A9 AA AB A_B`다. 설치 DB 로캘이 다르면 운영 정렬도 달라질 수 있다. DB_DESIGN·API_SPEC에 기준 없음 | QC 기대 결과(정렬 테스트), 목. 기준을 정하면 쿼리 `COLLATE` 지정 또는 컬럼 정의 변경(**스키마 변경은 PM 승인 사항**), 목 비교 함수 | PL(RV-019) |
| A-8·A-9 | (계속, 비차단) 길이 단위·공백 범위 — TASK-010 상세 DTO도 같은 부품이라 결정 시 함께 반영 | RV-012 표 참조 | - |

### AA 통보 사항 (결정 아님, 설계서 반영 검토)
- ARCHITECTURE 6.3 상세코드 등록 1단계를 "소속 그룹 **잠금** 조회"로, 상세 수정·삭제도 그룹 → 상세 잠금 순서로 명시(RV-015 ①). 6.4 "상세 복원(팝업)"의 그룹 확인이 잠금 없는 조회인지 명시(교착 방지 — TASK-011).
- API_SPEC 7.3·7.4: 경로 `{loginId}` 형식 위반 = 404 `ACCOUNT_NOT_FOUND`(RV-016 ①), `ACCOUNT_DELETE_LAST`는 요청자 계정이 동시에 삭제된 경합에서만 발생(RV-016 ②).
- ARCHITECTURE 8.2: 감사 이벤트 이름(`GROUP_DELETED`·`GROUP_RESTORED`·`DETAIL_DELETED`·`DETAIL_RESTORED`·`ACCOUNT_CREATED`·`ACCOUNT_DELETED`·`PASSWORD_CHANGED` 등) 목록화 검토, 로그인 빈 값 400은 로그인 실패 감사 대상 아님(RV-014 ②).
- ARCHITECTURE 3.1: `account/dto/StrictStringDeserializer` 추가(A-10 결정에 따라 위치·존속 변경 가능).
- SCREEN_DESIGN 7.3·7.4: 상세 목록·수정 모달 조회 실패 문구, 404 후속 처리(그룹 없음 → 선택 해제, 상세 없음 → 상세 재조회), 상세 변경 후 그룹 목록 재조회, 삭제 확인 제목 "상세코드 삭제"(RV-019 (3)~(5)·(7)).

### 커밋 계획 (PL 권고 — 한 커밋 한 TASK, TECH_STACK 8.1)
소스 파일은 TASK 사이에 겹치지 않는다(같은 파일을 두 TASK가 고친 경우 없음 — hunk 분할 불필요). 여러 TASK에 걸친 것은 `docs/tasks/TASKS.md`(개발자 6행 + PL 갱신)뿐이며 리뷰 커밋에 통째로 넣는다. 아래 경로의 접두어 `B` = `backend/src/main/java/com/ccm`, `BT` = `backend/src/test/java/com/ccm`, `F` = `frontend/src`.

| 순서 | 메시지(안) | 포함 |
|---|---|---|
| 1 | `[TASK-020] 로그인 빈 값 400(DEC-045), 타입 불일치 BAD_REQUEST, RV-008-1 흡수` | `B/account/dto/LoginRequest.java`, `B/account/dto/StrictStringDeserializer.java`(신규), `B/account/web/AuthController.java`, `BT/account/web/AuthApiTest.java` |
| 2 | `[TASK-010] 상세코드 API(API-06~10): 그룹 잠금·재등록 복원·개별 삭제` | `B/code/domain/CodeDetail.java`, `B/code/repository/CodeDetailRepository.java`, `B/code/dto/`(DetailCreateRequest·DetailCreateResponse·DetailDeleteResponse·DetailListResponse·DetailResponse·DetailUpdateRequest — 신규 6), `B/code/service/CodeDetailService.java`(신규), `B/code/web/CodeDetailController.java`(신규), `BT/code/web/CodeDetailApiTest.java`(신규) |
| 3 | `[TASK-007] 계정 관리 API(API-19~22): 목록·등록·비밀번호 변경·삭제 제한` | `B/account/repository/AccountRepository.java`, `B/account/dto/`(AccountCreateRequest·AccountListResponse·AccountPasswordChangeRequest·AccountResponse — 신규 4), `B/account/service/AccountService.java`(신규), `B/account/web/AccountController.java`(신규), `BT/account/web/AccountApiTest.java`(신규 — **RV-016-1 조치 후**) |
| 4 | `[TASK-021] MSW 로그인 목 빈 값 400(DEC-045)` | `F/mocks/handlers/auth.ts`, `F/mocks/auth.test.ts` |
| 5 | `[TASK-022] 로그인 상태 화면 이동 규칙(DEC-046) 라우트 가드, 테스트 간 요청 누수 조치` | `F/auth/`(AuthLoading.tsx·RedirectIfAuthenticated.tsx·RequirePasswordChangePending.tsx·redirectRules.test.tsx — 신규 4, RequireAuth.tsx), `F/router.tsx`, `F/pages/LoginPage.tsx`, `F/pages/PasswordChangePage.tsx`, `F/App.test.tsx`, `F/test/setup.ts` |
| 6 | `[TASK-015] SCR-003 상세 목록·강조·상세 등록/수정·삭제, MSW 상세 목, RV-013-1 조치` | `F/api/details.ts`(신규), `F/features/codes/`(DetailTable.tsx·DetailFormDialog.tsx — 신규), `F/mocks/handlers/details.ts`(신규), `F/mocks/details.test.ts`(신규), `F/pages/DetailArea.test.tsx`(신규), `F/pages/CodeManagementPage.tsx`, `F/pages/CodeManagementPage.test.tsx`, `F/mocks/handlers/index.ts`, `F/mocks/handlers/groups.ts`, `F/mocks/groups.test.ts` |
| 7 | `[RV-014~019] TASK-020·010·007·021·022·015 리뷰 결과, TASKS 상태 갱신` | `docs/tasks/REVIEW.md`, `docs/tasks/TASKS.md`(통째로) |

- 백엔드 1~3은 각각 HEAD 위 단독 빌드 성공(202·219·213)이라 순서를 바꿔도 된다. 권고 순서는 TASKS.md 3.1(020 → 010 → 007).
- 프론트는 4 → 5 → 6 순서를 지킨다. 4만 적용한 중간 상태는 TASK-022 이전부터 있던 테스트 격리 결함(RV-018 ④)으로 간헐 실패할 수 있고 5에서 해소된다. 6의 상세 영역 테스트도 5의 `setup.ts` 위에서 검증했다.
- `RV-016-1`을 커밋 전에 조치하지 못하면 3을 그대로 넣고 조치를 별도 `[TASK-007]` 커밋으로 한다.

---

## RV-011~013 공통: PL 재실행·확인 결과 (2026-12-11)

| 확인 | 결과 |
|---|---|
| 범위 | `git status`·`git diff` — 개발자1은 `backend/`만(수정 1: `IntegrationTestSupport`, 신규 main 21·test 3), 개발자2는 `frontend/`만(수정 6, 신규 9) + TASKS.md 6절 결과 보고 칸. `frontend/package.json`·`package-lock.json`, `backend/build.gradle.kts` 변경 없음(의존성 추가 없음). `docs/management`·`requirements`·`architecture` 변경은 사업관리·AA 작성분(DEC-045~047 반영·명확화)으로 리뷰 대상 아님 |
| 백엔드 `./gradlew --no-daemon clean build` (JDK Temurin 25.0.5, Docker 실행 중) | **성공**(1분 57초). 테스트 XML 기준 **198 통과 / 0 실패 / skip 0**(20개 클래스) — 기존 148 + InitialAdminInitializer 19 + InitialAdminStartup 7 + CodeGroupApi 24. 개발자 보고와 일치. 신규 테스트 `@DisplayName` REQ-ID 누락 0건 |
| 커밋 분리 단독 빌드 | 임시 worktree(스크래치, 확인 후 삭제)에 HEAD + TASK-006분(4파일)만 적용해 백엔드 `clean build` — **성공, 174 통과 / 0 실패**(개발자 보고 174와 일치). TASK-009는 TASK-006 위에 쌓으면 위 전체 빌드와 같은 상태. 프론트는 TASK-014 단독이라 위 실행이 곧 단독 결과 |
| 프론트 (Node v26.15.0) | `npm run typecheck` 성공 / `npm run lint` 성공(비타입 규칙, DEC-042) / `npm test -- --run` **16 파일 177 통과 / 0 실패**(stderr 경고 없음) / `npm run build` 성공(청크 크기 경고만 — 기존과 같음). 개발자 보고와 일치 |
| 중단 사고 재점검(파일 손상) | 변경·신규 소스 38개 전체: NUL 바이트 0, 병합 충돌 표식 0, UTF-8 디코딩 실패 0, 대체 문자(U+FFFD) 0, 파일 끝 줄바꿈 누락 0 |
| "XX" 치환 사고 재확인(개발자2) | 변경·신규 파일에서 `XX` 문자열 0건(`XSRF` 제외). 화면 문구는 SCREEN_DESIGN·API_SPEC과 대조(RV-013) — 이상 없음 |
| 비밀정보 | `backend/.env`의 개발 DB 비밀번호 값: 변경·신규 파일·`docs/`·`backend/build/test-results` 0건. BCrypt 해시 형태 0건. `password = "..."` 형태는 프론트 검증 문구 상수 1건뿐(StartupTest의 검출 1건은 실행 시 UUID 값을 명령행 인자로 조립하는 코드). 초기 admin 값은 `IntegrationTestSupport`·테스트 모두 실행 시 UUID로 생성 |
| `.gitignore` | `backend/.env`, `backend/build`, `backend/logs`, `frontend/dist`, `frontend/node_modules` 무시 확인(`git check-ignore`). 미추적 파일은 전부 `backend/src`·`frontend/src` 소스 — 커밋하면 안 되는 파일 없음 |

---

## RV-011 TASK-006 초기 admin 생성 (개발자1) — 승인

### 확인 결과
| 항목 | 결과 |
|---|---|
| 동작 조건(ARCHITECTURE 5.3) | 계정 0건일 때만 생성, 있으면 무동작(admin 삭제 후 재기동해도 재생성 없음 — 실제 기동 테스트). 0건 + 미지정·규칙 위반 → `InitialAdminException`으로 컨텍스트 기동 중단, 계정 0건 유지 |
| 규칙 | 같은 `PasswordPolicy`(DEC-043) 사용 — 공백·탭·줄바꿈·한글·이모지·72바이트 초과 사례 모두 인코딩 전에 거부(RV-005 승인 조건 충족) |
| 컬럼 값(DB_DESIGN 3.3.1) | `admin`, `pw_change_required=Y`, 버전 0, `created_by`·`updated_by`=`#SYSTEM`(`SystemUser.ID`), `pw_changed_at` 값, `{bcrypt}` 해시와 `matches` 성공 |
| 실행 시점 | `SmartInitializingSingleton` — Flyway·JPA 준비 후, 웹 서버 시작(`finishRefresh`) 전. 계정 없이 요청을 받는 구간 없음 |
| 로그 | 값·해시 미출력(로그 메시지와 예외 연쇄 전체를 캡처해 확인), 계정 있음 + 값 남음 → WARN 문구 1회(5.3 문구 일치), 감사 WARN `INITIAL_ADMIN_CREATED actor=#SYSTEM result=SUCCESS\|FAILED reason=…`(8.2 "초기 admin 생성 WARN, #SYSTEM, 결과") |
| 환경변수 | `CCM_INITIAL_ADMIN_PASSWORD` ↔ `ccm.initial-admin.password` 매핑 테스트. 테스트는 명령행 인자로 값을 넣어 작업 PC 환경변수와 무관 |
| 테스트 기반(지시서 6항) | `IntegrationTestSupport`의 `@DynamicPropertySource`가 실행 시 UUID로 만든 값 주입(파일 기재 없음). 기존 148건 영향 없음 |

### 개발자가 지시서와 다르게 한 점·확인 요청 — PL 판단
| 내용 | 판단 |
|---|---|
| ② 환경변수가 빈 문자열이면 "미지정" | **승인.** 어느 쪽이든 기동 중단이며 감사 사유 코드만 `NOT_SET`으로 달라진다. 빈 값을 "규칙 위반"으로 안내하는 것보다 설치 담당자가 원인을 알기 쉽다 |
| ③ 복구 기동 모드 분기 미구현 | **승인.** TASK-008 범위. TASK-008 리뷰 시 복구 모드에서 이 초기화가 실행되지 않는지 확인 |
| 기동 실패 시 Spring Boot가 스택 트레이스 전체를 ERROR로 출력 — `FailureAnalyzer` 추가 여부 | **추가하지 않는다(현행 유지).** 설계 요구는 "오류 로그에 원인만 남기고 값은 출력하지 않음"(5.3)이며, 스택 트레이스에도 원인 메시지만 있고 값이 없음을 테스트로 확인했다. 간결한 안내는 사용성 개선일 뿐 설계 위반이 아니다. 설치 담당자가 볼 메시지(`InitialAdminException`의 "지정되지 않았습니다"/"규칙을 만족하지 않습니다")는 OP-1(운영 안내서) 기재 대상으로 둔다 |

### 지적 사항
| 번호 | 심각도 | 내용 | 조치 |
|---|---|---|---|
| RV-011-1 | 참고 | `InitialAdminInitializerTest.violations()`의 주석 "한글 62자 + a1"과 실제 값(`"가".repeat(30) + "a1"`, 32자·92바이트)이 다르다. 72바이트 초과 사례라는 목적은 충족 | 다음에 이 파일을 고칠 때 주석 정정. 별도 조치 불필요 |
| RV-011-2 | 참고 | 빈 DB에 인스턴스 2개를 동시에 처음 기동하면 둘 다 0건으로 보고 INSERT해 한쪽이 UNIQUE 위반으로 기동 실패한다. 단일 인스턴스 운영 전제(1절 구성)이고 재기동하면 "계정 있음" 분기라 데이터 문제는 없다 | 조치 불필요 |
| RV-011-3 | 참고 | 공유 테스트 DB에 첫 컨텍스트가 만든 `admin` 행이 남는다(개발자 보고 ①) | **TASK-007** 테스트(목록·마지막 계정 삭제·계정 수)는 `admin` 행 존재를 전제로 작성한다(TASKS.md TASK-007 비고) |

---

## RV-012 TASK-009 그룹코드 API (개발자1) — 승인

### 확인 결과
| 항목 | 결과 |
|---|---|
| API-01(3.1) | 조건 `groupCode`(대문자 변환 후 LIKE), `groupName`·`detailName`(ILIKE, `%`·`_`·`\` 이스케이프 + ESCAPE), `detailName`은 **삭제되지 않은 상세 전체(사용여부 Y·N)** EXISTS — AA 명확화(API_SPEC 1.1 "사용 중" 정의, DB_DESIGN 3.2)와 일치. `useYn` 문자열 검증(위반 `VALIDATION_FAILED`+"Y 또는 N을 입력하세요."), 삭제 그룹 제외, 정렬 `sortOrder → groupCode`, `detailCount`는 같은 쿼리의 서브쿼리(N+1 없음) + 건수 쿼리 1개. 페이징 1.3(범위 밖 빈 `items`, 0건 `totalPages=0`) |
| API-02 | 경로 코드 대문자 변환, 없음·삭제 → 404 `GROUP_NOT_FOUND` |
| API-03(6.3) | 정규화 → 코드값 행 `FOR UPDATE` → 신규 201 / 사용 중 409 / 삭제 → 입력값 덮어쓰기 복원 + `G`만 벌크 복원(같은 시각, 수정자·수정일시 갱신, 등록 정보 유지), 200·`restored`·`restoredDetailCount`·메시지(n=0 뒷문장 생략) — API_SPEC 문구 글자 단위 일치. 동시 INSERT의 UNIQUE 위반(SQLState 23505)만 409로 변환, 그 외 무결성 오류는 그대로 500 |
| API-04 | 잠금 후 삭제 여부 확인(6.6), 전체 덮어쓰기, 본문 `groupCode` 무시, "수정되었습니다." |
| API-05(6.4) | 그룹 잠금 → 삭제 정보 기록 → 사용 중 상세만 `G`(같은 삭제일시·삭제자), `S` 불변, `updated_*` 불변, 벌크 `flushAutomatically`·`clearAutomatically`, 메시지 n=0 규칙. 불변식(6.2) 테스트 |
| 트랜잭션·시각 | Service 메서드 = 트랜잭션, 조회 `readOnly`. `now`는 트랜잭션당 1회(마이크로초 절삭 — DB 정밀도와 일치) |
| 감사 | 컬럼은 `CurrentUser.loginId()`(RV-008 판단 준수), 로그 `GROUP_DELETED`·`GROUP_RESTORED` INFO(수행자·대상·건수 — 8.2) |
| DTO·검증 | 엔티티 직접 반환 없음, `record` DTO. 이름 공백·탭·줄바꿈만 거부(등록·수정) — **RV-001-4 TASK-009분 해소**. 검색 조건이 전부 문자열 필드라 바인딩 실패 사유 문제 없음(RV-004-2 — 해당 없음) |
| 보안 | 비로그인 401, CSRF 누락 403 테스트 |

### 개발자 판단 사항 — PL 판단
| 내용 | 판단 |
|---|---|
| ① `sortOrder`를 `BigDecimal` + `@ValidSortOrder`(0~9999 정수) | **승인.** `int`로 받으면 Jackson이 1.5를 1로 잘라 저장해 "0~9999 정수" 규칙(3.3, AQ-15)을 어긴다. 소수·범위 밖 → `VALIDATION_FAILED`, `"abc"` → `BAD_REQUEST`로 API_SPEC 2절 적용 기준 표와 맞다. TASK-010도 같은 부품을 쓴다 |
| ② 검색어 앞뒤 공백 제거, 공백뿐이면 조건 없음 | **승인.** API_SPEC 1.1(코드명 앞뒤 공백 제거)·3.1(빈 문자열 = 조건 없음)을 함께 적용한 결과이며 화면도 `trim()` 후 보낸다(TASK-014) |
| ③ 코드 필수 오류 1건만(`@NotEmpty` + 빈 값 허용 정규식) | **승인.** 2절 "빈 값은 필수 문구" 원칙과 일치 |
| ④ `@Size`가 UTF-16 길이 기준(보조 평면 문자는 DB보다 엄격) | **AA 결정 대기(A-8).** 화면 `validation.ts`도 `length`(UTF-16)라 현재 화면·서버 판정은 같고 500은 생기지 않는다. 결정 전 현행 유지 |
| ⑤ `strip()`이 NBSP(U+00A0) 등을 제거하지 않음 | **AA 결정 대기(A-9).** 화면 `trim()`은 NBSP를 제거하므로 화면·서버 판정이 다르다(화면이 더 엄격, 서버 단독 호출 시 NBSP만인 이름 저장 가능. DB `btrim`은 0x20만 제거). 결정 전 현행 유지 |
| ⑥ 감사 로그 `via=REREGISTER`, TASK-011에서 `POPUP` | **승인.** 8.2 "삭제·복원(팝업·재등록)"을 로그에서 구분할 수 있다. TASK-011 리뷰 시 확인 |

### 지적 사항
| 번호 | 심각도 | 내용 | 조치 |
|---|---|---|---|
| RV-012-1 | 참고 | 코드값 대문자 변환이 `toUpperCase(Locale.ROOT)`라 `ß`→`SS`, `ı`→`I`, 합자(`ﬀ`→`FF`) 같은 비ASCII 입력이 변환 후 형식 검사를 통과한다. "대문자 변환 후 검증"(API_SPEC 1.1, ARCHITECTURE 9절) 문언대로이며 화면(`toUpperCase`)도 같다 | 조치 불필요. AA 통보(설계 의도와 다르면 AA 판단) |
| RV-012-2 | 참고 | 숫자 문자열 `"sortOrder": "5"`는 Jackson 변환으로 서버가 받아들이고, 목은 `BAD_REQUEST`로 거부한다. 화면은 숫자로 보내므로 영향 없다 | TASK-019 점검 시 계약 해석 차이로 기록만(조치 불필요) |

---

## RV-013 TASK-014 공통코드 관리 — 검색·그룹 영역 (개발자2) — 조건부 승인

### 확인 결과
| 항목 | 결과 |
|---|---|
| 검색(7.1) | 그룹코드 입력 즉시 대문자, [조회]·Enter → 1페이지·선택 해제, [초기화] → 조건 비우고 재조회, 최초 진입 조건 없이 조회, 사용여부 전체 = 파라미터 생략. 마지막 [조회] 조건 보관(TASK-015 강조용) |
| 목록(7.2) | 열 5개, 미사용 흐린 글씨, "그룹코드 (총 N건)", 서버 페이징(크기 변경 시 1페이지), 행 클릭 선택·강조, 조회 직후 자동 선택 없음 |
| 모달(7.4) | 등록·수정 모드, 수정 시 API-02 최신 조회(`gcTime: 0`), 코드 읽기 전용, 기본값 사용·0, 감사정보(`#SYSTEM` → "시스템" 유틸), 즉시 검증 시점 RV-010 규칙(이탈 후·제출 시 전체), 저장 4분기(신규 스낵바 / 복원 서버 `message` 대화상자 → [확인] 후 재조회 / 409 코드 입력란 아래 / `VALIDATION_FAILED` 입력란별), 수정 404 안내 후 재조회 |
| 삭제(7.5) | 확인 문구 SCREEN_DESIGN과 글자 단위 일치(n=0 문장 생략 — AA 명확화 7.5 반영과 일치), 결과는 서버 `message`, 재조회, 선택 중이면 상세 영역 비움, 404는 서버 message 대화상자 + 재조회 |
| RV-006-1 | 쿼리 `retry` 항상 false — 조회 500에서 대화상자 1회·요청 1회(1.4초 대기 후에도) 테스트. **해소** |
| 오류 처리 규칙(RV-006 판단) | catch한 오류는 `showApiError`, `error.message` 직접 표시는 409 코드 입력란(7.4 화면 별도 정의)뿐 |
| 타입 기반 검사 대체(DEC-042) | 신규 Promise: `void refresh()`(4곳), `onConfirm={() => void confirmDelete()}`, `void submit()`. `confirmDelete`·`submit`은 `try/catch/finally`. 미처리 거부 없음 |
| `api/groups.ts`·`types.ts` | API-01~05 경로·메서드·본문이 API_SPEC 3절과 일치, `fetch` 직접 호출 없음, 경로 코드 `encodeURIComponent` |
| 목(API-01~05) | 상태·코드·메시지·필드가 계약과 일치(검색 AND, 대소문자, `%`·`_` 문자 그대로, `detailCount`·`detailName` = 삭제되지 않은 상세 Y·N 모두, 페이징 검증, 복원·연쇄 삭제 메시지) |

### 개발자 확인 요청 — PL 판단
| 내용 | 판단 |
|---|---|
| RV-006-1 조치: 쿼리는 일시적 네트워크 오류도 재시도하지 않음 | **승인.** RV-006-1이 제시한 두 방안 중 하나이고, 재시도 시 공통 안내가 반복되는 문제를 가장 단순하게 없앤다. 설계서에 자동 재시도 요구가 없고 사용자는 [조회]로 다시 시도할 수 있다. 변경 요청(mutation)은 원래 재시도하지 않는다. 이후 화면(TASK-015~017)도 같은 기본값을 쓴다 |
| (1) 하위 0건이면 삭제 확인의 하위 안내 문장 생략 / (2) "사용 중" = 삭제되지 않은 상세 전체 | **해소.** AA 명확화(SCREEN_DESIGN 7.5, API_SPEC 1.1·3절, 계약 변경 없음)로 설계서에 반영되었고 구현이 일치한다 |
| (3) 페이지·크기 변경 시 선택 유지, 조회·삭제 시 해제, 마지막 페이지 마지막 행 삭제 시 이전 페이지 | **승인.** 7.2는 "조회 직후 자동 선택 안 함"만 정한다. 페이지 이동은 조회 조건 변경이 아니므로 상세 영역(마스터-디테일)을 유지하는 편이 작업 흐름을 끊지 않는다. 빈 페이지가 남지 않도록 이전 페이지로 가는 것도 합리적. QC 기대 결과에 포함 |
| (4) 수정 모달 열기·저장 404 → 서버 message 대화상자 후 모달 닫기·선택 해제·재조회, 5xx → 공통 안내 후 모달만 닫음 | **승인.** 7.4 "404 안내 후 목록 재조회"와 1.6 공통 처리에 맞다 |
| (5) 복원 안내 제목 "복원 안내", 확인 버튼만 있는 `NoticeDialog`, 삭제 확인 제목 "그룹코드 삭제" | **승인.** 설계서는 대화상자 본문 문구만 정하고 제목은 정하지 않았다. 제목 명시는 AA 통보 |
| (6) 정렬순서 비우면 `null` 전송 | **승인.** API_SPEC 3.3 "생략·null이면 0"(AQ-15) |
| (7) 목 시각 `+09:00` 오프셋 | **승인.** 1.1 시각 형식 |
| (8) 목 `useYn` 누락은 "필수 입력 항목입니다." | **승인.** 서버 구현(`@NotEmpty(REQUIRED)`)과 같고 2절 "필수" 표준 문구다 |

### 지적 사항
| 번호 | 심각도 | 내용 | 조치 (담당 / 확인 시점) |
|---|---|---|---|
| RV-013-1 | 낮음 (목 계약 불일치) | 목 API-03 재등록 복원이 복원한 상세(`G`)의 `updatedBy`·`updatedAt`을 갱신하지 않는다. 서버·설계(ARCHITECTURE 6.4 ③, DB_DESIGN 5절)는 수정자·수정일시를 복원 계정·시각으로 갱신한다. TASK-014 화면에는 드러나지 않지만 TASK-015 상세 목록이 수정자·수정일시를 표시한다 | dev-frontend / **TASK-015 리뷰 시 확인**. `mocks/handlers/groups.ts` 복원 루프에서 상세 `updatedBy`·`updatedAt` 갱신 + `groups.test.ts` 1건 |
| RV-013-2 | 참고 | 설계서에 없는 상태 문구 2개: 목록 조회 실패 시 "그룹코드 목록을 불러오지 못했습니다. [조회]로 다시 시도하세요."(공통 오류 대화상자와 별도, 목록 자리), 수정 모달 조회 실패 시 "그룹코드를 불러오지 못했습니다."(모달이 곧 닫혀 잠깐만 보임) | 조치 불필요(현행 유지). 화면 문구 목록 반영은 AA 통보 |
| RV-013-3 | 참고 | 다른 페이지로 이동해 선택 그룹이 목록에 없으면 삭제 확인의 `detailCount`가 선택 당시 값이다(그 사이 다른 사용자가 상세를 바꾼 경우만 차이). 삭제 결과는 서버 `message`(실제 건수)로 안내된다 | 조치 불필요 |

---

## RV-011~013 AA·PM 결정 대기 항목 (PL은 판단하지 않음)
| ID | 항목 | 영향 | 제기 |
|---|---|---|---|
| A-8 | (비차단) **코드명·설명·비고 "n자"의 길이 단위.** 서버 `@Size`·화면 `value.length`는 UTF-16 단위, DB `VARCHAR(n)`은 문자(코드 포인트) 수. 이모지 등 보조 평면 문자가 섞이면 DB가 허용하는 길이를 화면·서버가 거부한다(500은 없음). 비밀번호는 DEC-043·RV-006-4로 코드 포인트 기준이 정해졌으나 코드명 등은 미정 | 결정 시 서버 길이 검증 부품 1곳(+TASK-010 공용)과 화면 `validation.ts` 수정 | 개발자1(TASK-009) |
| A-9 | (비차단) **문자열 정규화의 "공백" 범위.** 서버 `strip()`(Java 공백 — NBSP U+00A0 등 미포함), 화면 `trim()`(NBSP·U+FEFF 포함), DB CHECK `btrim`(0x20만). NBSP만 입력한 이름이 화면은 "필수", 서버 직접 호출은 저장 성공 | 결정 시 `InputNormalizer` 1곳·화면 정규화. RV-001-4(탭·줄바꿈)는 해소 상태 | 개발자1(TASK-009) |

### AA 통보 사항 (결정 아님, 설계서 반영 검토)
- SCREEN_DESIGN 7.4·7.5: 대화상자 제목("복원 안내", "그룹코드 삭제" — 상세는 TASK-015에서 같은 형식 예정), 목록·모달 조회 실패 시 상태 문구(RV-013-2) 명시 검토.
- SCREEN_DESIGN 7.2: 페이지·크기 변경 시 선택 유지, 조회·삭제 시 해제, 마지막 페이지 마지막 행 삭제 시 이전 페이지(RV-013 판단 (3)) 명시 검토.
- 코드값 대문자 변환의 비ASCII 결과(RV-012-1) — 설계 의도 확인.
- OP-1: 초기 admin 기동 실패 시 로그에서 확인할 메시지(RV-011 판단).

### 커밋 계획 (PL 권고 — 한 커밋 한 TASK, TECH_STACK 8.1)
섞인 파일 없음(소스는 TASK별로 파일이 갈린다). 설계 문서의 명확화를 개발 커밋보다 먼저 넣는다(TASK-014가 그 명확화를 근거로 함).

| 순서 | 메시지(안) | 포함 |
|---|---|---|
| 1 | `[DEC-045~047] 로그인 빈 값 400·로그인 상태 화면 이동·정적 파일 캐시 결정 반영 및 AA 명확화` | `docs/management/`(DECISION_LOG, ISSUES, WBS), `docs/requirements/REQUIREMENTS.md`, `docs/architecture/`(API_SPEC, ARCHITECTURE, SCREEN_DESIGN, TECH_STACK). 아래 "결정 문서 커밋의 섞인 내용" 참조 |
| 2 | `[TASK-006] 초기 admin 생성(InitialAdminInitializer), 통합 테스트 임의 값 주입` | `backend/src/main/java/com/ccm/account/service/InitialAdminInitializer.java`, `backend/src/test/java/com/ccm/IntegrationTestSupport.java`, `backend/src/test/java/com/ccm/account/service/InitialAdminInitializerTest.java`, `InitialAdminStartupTest.java` |
| 3 | `[TASK-009] 그룹코드 API(API-01~05): 검색·페이징·재등록 복원·연쇄 삭제` | `backend/src/main/java/com/ccm/code/`(domain 4, dto 7, repository 6, service 1, web 1 — 신규만), `backend/src/test/java/com/ccm/code/` |
| 4 | `[TASK-014] SCR-003 검색·그룹 목록·그룹 등록/수정·삭제, MSW 그룹 목, RV-006-1 조치` | `frontend/src/`: `api/groups.ts`, `api/queryClient.ts`, `api/queryClient.test.ts`, `components/NoticeDialog.tsx`, `features/codes/`(3), `mocks/db.ts`, `mocks/handlers/index.ts`, `mocks/handlers/groups.ts`, `mocks/groups.test.ts`, `pages/CodeManagementPage.tsx`, `pages/CodeManagementPage.test.tsx`, `utils/validation.ts` |
| 5 | `[RV-011~013] TASK-006·009·014 리뷰 결과, DEC-045~047 후속 TASK-020~022 배정` | `docs/tasks/REVIEW.md`, `docs/tasks/TASKS.md`(개발자 6절 기록 포함 통째로), `docs/tasks/WORK_ORDER_BE.md`, `docs/tasks/WORK_ORDER_FE.md` |

- **결정 문서 커밋의 섞인 내용**: `API_SPEC.md`·`SCREEN_DESIGN.md`·`ARCHITECTURE.md`에는 DEC-045~047 반영 외에 AA 명확화(계약 변경 없음 — TASK-014 질의의 "사용 중" 정의·n=0 문장 생략, RV-008·RV-010 통보의 3.1 패키지 목록·10.4·6절 공통 문구, 5.7.4 로그 레벨)가 같은 절·같은 변경 이력 표에 섞여 있다. 기본안은 **한 커밋으로 넣고 메시지 본문에 명확화 항목을 나열**하는 것이다. 굳이 나누려면 각 파일의 변경 이력 행을 기준으로 hunk를 골라 패치 파일을 만들어 `git apply --cached`로 단계 스테이징한다(같은 hunk에 두 내용이 섞인 곳 — SCREEN_DESIGN 6절·변경 이력 표 — 은 수작업 분할 필요). 분리 여부는 AA·사업관리 판단.
- `docs/tasks/TASKS.md`는 개발자 6절 기록과 PL 갱신이 섞여 있으나 지시대로 리뷰 문서 커밋에 통째로 넣는다.

---

## RV-007~010 공통: PL 재실행·확인 결과 (2026-12-11)

| 확인 | 결과 |
|---|---|
| 범위 | `git status`·`git diff` — 개발자1은 `backend/`만, 개발자2는 `frontend/`만(+ TASKS.md 결과 보고 칸). 백엔드 수정 14·신규 18, 프론트 수정 10·신규 3. `frontend/package-lock.json` 변경 없음(의존성 추가 없음). 백엔드 의존성은 `spring-boot-starter-security` 추가, 명시 `spring-security-crypto` 제거(스타터에 포함 — 빌드로 확인) |
| 백엔드 `./gradlew --no-daemon clean build` (JDK Temurin 25.0.5, Docker 실행 중) | **성공**(1분 1초). 테스트 XML 기준 **148 통과 / 0 실패 / skip 0** — SchemaMigration 11, Account 6, AccountConstraint 3, AccountRepository 8, LoginIdPolicy 3, PasswordPolicy 24, **AuthApi 33**, Paging 16, AuditLogger 4, JsonTimeAndSpa 4, ErrorCode 2, **FrameworkErrorHandling 11**, GlobalExceptionHandler 11, RequestLoggingFilter 5, **SessionCookieServer 1**, InputNormalizer 3, LikeEscaper 3. 개발자 보고와 일치 |
| 빌드 로그 | "generated security password"·`UserDetailsServiceAutoConfiguration` 출력 0건(임시 사용자 미생성). 신규 테스트 `@DisplayName` REQ-ID 누락 0건 |
| 프론트 (Node v26.15.0) | `npm run typecheck` 성공 / `npm run lint` 성공(비타입 규칙, DEC-042) / `npm test -- --run` **14 파일 127 통과 / 0 실패** / `npm run build` 성공(청크 크기 경고만 — 기존과 같음). 개발자 보고와 일치 |
| 커밋 분리 검증 | 임시 worktree(스크래치, 확인 후 삭제)에서 HEAD + 분리 패치를 차례로 적용해 단독 빌드: 백엔드 DEC-043분 **104/0**, + DEC-044·RV-004-2분 **114/0**(개발자 보고 114와 일치), 프론트 DEC분 **12 파일 103/0**·typecheck·lint·build 성공. 커밋 계획은 아래 "커밋 계획" |
| 경로 우회 확인(PL 탐색, 임시 worktree) | `RequestPaths`가 디코딩 전 URI로 비교하므로 인코딩 경로를 확인: 비로그인 `/%61pi/test/plain`·`/api/t%65st/plain` → 401, 변경 필요 세션의 같은 경로 → 401/403, `/api/auth/m%65` → 403. **우회 없음(더 엄격하게 거부)**. `//api/...`는 SPA index.html(API 미도달) |
| 비밀정보 | 변경·신규 파일 전체에서 `backend/.env`의 개발 DB 비밀번호 값 0건(`build/test-results` 포함), BCrypt 해시 형태(`$2a$` 등) 0건, `password = "..."` 리터럴은 프론트 검증 문구 상수뿐. 테스트 계정·비밀번호는 UUID로 실행 시 생성 |
| `.gitignore` | `backend/.env`, `backend/logs/`, `backend/build/`, `backend/.gradle/`, `frontend/dist/`, `frontend/node_modules/` 무시 확인(`git check-ignore`, `git status --ignored`). 미추적 파일 중 커밋하면 안 되는 파일 없음 |

---

## RV-007 TASK-003·004 사후 보완 (DEC-043·DEC-044·RV-004-2, 개발자1) — 승인

| 항목 | 결과 |
|---|---|
| DEC-043 `PasswordPolicy` | 0x21~0x7E 외 문자(공백·탭·제어·한글·이모지·전각) 거부, 길이는 코드 포인트 8~64, 영문·숫자 각 1자, 정규화 없음 — ARCHITECTURE 5.6 표와 일치. 사유 문구가 API_SPEC 2절과 글자 단위 일치. 64자 최대값 `{bcrypt}` 인코딩·매칭 테스트로 72바이트 예외 미발생 확인 |
| DEC-044 오류 코드 4종 | 코드·상태·메시지가 API_SPEC 2절과 일치(ErrorCodeTest 23개). `/api/**`만 공통 `error` 형식, `fieldErrors`·`details`·`traceId` null, Accept와 무관하게 JSON 본문, 405 `Allow` 헤더 유지, `/api` 외 경로는 SPA 처리 유지 |
| 없는 `/api` 경로의 POST 등 | 정적 리소스 핸들러의 405를 404 `API_NOT_FOUND`로 바꿈 — API_SPEC 2절 `API_NOT_FOUND` 발생 조건("일치하는 API가 없음")과 `METHOD_NOT_ALLOWED` 발생 조건("경로는 있으나")에 맞는 판단. **승인** |
| RV-004-2 | 쿼리 타입 변환 실패는 `page`·`size`만 `VALIDATION_FAILED`, 그 외 필드는 `BAD_REQUEST` — API_SPEC 2절 적용 기준 표와 일치(테스트 1건) |
| 필터 순서와의 관계 | 비로그인의 없는 `/api` 경로 → 401(TASK-005 테스트) — API_SPEC 2절 "인증·CSRF·변경 필요 검사가 먼저"와 일치 |

- 지적 없음. A-1·A-2 해소.

---

## RV-008 TASK-005 인증·보안 (개발자1) — 조건부 승인

### 확인 결과
| 항목 | 결과 |
|---|---|
| 접근 규칙(ARCHITECTURE 5.1) | 3상태 × 경로(정적·login·me·logout·password·그 외 `/api/**`·없는 경로) 전 칸 테스트. 미인증 401 JSON, 리다이렉트·폼·Basic 비활성, 임시 사용자 미생성(`AuthenticationManager` 대체 빈) |
| CSRF(API_SPEC 1.5) | `CookieCsrfTokenRepository.withHttpOnlyFalse()` + 평문 핸들러(`CsrfTokenRequestAttributeHandler`) — 쿠키 값을 그대로 헤더에 넣는 SPA 방식과 맞음. 로그인·로그아웃 포함 모든 변경 요청 검증, 비로그인에서도 CSRF 우선, `me` 401·200 모두 쿠키 발급, 기존 쿠키는 다시 쓰지 않음 |
| 세션(5.2) | 30분(`server.servlet.session.timeout`), `JSESSIONID` HttpOnly·SameSite=Lax·Secure(기본 true, `local`만 false) — 실제 Tomcat 테스트로 확인. 로그인 시 기존 세션 무효 후 새 세션(ID 재발급), 세션 속성 4개 |
| 세션 검증·변경 강제(5.4·5.5) | 필터 순서 CSRF → 세션 검증 → 변경 강제. 계정 삭제·`credential_version` 불일치 → 세션 무효 + 401 + `[AUDIT] SESSION_INVALIDATED`(사유). 변경 필요 시 허용 4개(login·me·password·logout) 외 403 |
| API-15~18(API_SPEC 6절) | 응답 형식·message·오류 코드 일치. 로그인 실패는 아이디 존재와 무관하게 같은 본문, 없는 아이디도 더미 해시 비교(응답 시간 차이 완화), 72바이트 초과 입력은 비교 전에 불일치 처리(500 없음). API-18 처리 순서(현재 확인 → 규칙 → 동일 불허), 성공 시 N·버전+1·`{bcrypt}`, 본인 세션 유지·다른 세션 401 |
| `CurrentUser`·MDC | 세션 사용자에서 `loginId` 제공(비로그인 401), 요청 로그 MDC `loginId` 설정 |
| 감사 로그(8.2) | 로그인 성공 INFO·실패 WARN(정규화 아이디·IP), 로그아웃·세션 무효화(사유) INFO, 본인 변경·강제 변경 완료 INFO. 비밀번호·해시·세션 ID·토큰 미출력(테스트) |
| DEC-043 적용 | API-18이 `PasswordPolicy`를 인코딩 전에 호출 — RV-005 승인 조건 충족 |

### 개발자가 지시서·설계서와 다르게 한 점 — PL 판단
| 내용 | 판단 |
|---|---|
| ① `JsonLoginFilter/Handler` 대신 `AuthController`+`AuthService` | **승인.** 지시서는 구현 방식을 정하지 않았고 ARCHITECTURE 3.1도 `account/web/AuthController`·`AuthService`를 함께 둔다. 동작(5.1·5.2·6절)이 같고 테스트로 확인됨. 3.1 목록 정정은 AA 통보 |
| ② 세션 검증 필터에서 `POST login`·`logout` 제외 | **승인.** 5.1 표에서 두 API는 모든 상태에서 "허용"이며, 오래된 세션 쿠키로 로그인이 막히거나 로그아웃이 401이 되면 6.1("이미 로그인 상태면 기존 세션을 버리고 새로 로그인")·6.2("항상 204")를 어긴다 |
| ③ API-18 새 비밀번호 규칙을 서비스에서 현재 비밀번호 확인 뒤 호출 | **승인.** `@ValidPassword`는 컨트롤러 진입 전에 실행되어 5.4·API_SPEC 6.4 처리 순서(현재 확인 → 규칙)를 지킬 수 없다. 빈 값은 DTO `@NotEmpty`로 "필수" 사유(2절 "빈 값은 필수 문구"와 일치). 같은 `PasswordPolicy`를 쓰므로 규칙 중복 없음 |
| ④ 로그인·로그아웃 시 CSRF 토큰 재발급 | **승인.** API_SPEC 1.5-3이 허용하며 프론트 `client.ts`는 요청마다 쿠키를 읽는다. 로그인 전후 토큰 고정 방지 효과도 있다 |
| ⑤ `FieldValidationException`, `common/util/RequestPaths` 추가 | **승인.** 처리 순서 종속 검증을 `VALIDATION_FAILED`+`fieldErrors`로 내는 공통 수단이며 2.1 의존 방향을 어기지 않는다. TASK-007(API-20·21)도 같은 방식을 쓴다. 3.1 목록 반영은 AA 통보 |
| ⑥ 명시 `spring-security-crypto` 제거 | **승인.** Security 스타터가 포함하며 `PasswordEncoderConfig`·테스트가 빌드로 확인됨 |
| 확인 요청 (3) 테스트 지원 클래스: 기본 요청이 로그인 세션 + CSRF | **승인.** TASK-007·009~011 테스트는 `CommonWebTestSupport`를 쓰고, 비로그인·CSRF 검증은 `TestAuth.anonymous()`·`noCsrf*()`를 쓴다. TASK-006 이후 초기 admin 주입은 `IntegrationTestSupport`에서 별도 처리 |
| 확인 요청 (4) 감사 컬럼은 `CurrentUser.loginId()` | **승인.** TASK-007·009~011의 등록자·수정자·삭제자 값은 반드시 이것으로 얻는다(요청 본문 값 사용 금지) |
| 확인 요청 (5) 세션 만료(무활동)는 감사 로그 없음 | **승인.** ARCHITECTURE 8.2의 "세션 무효화"는 "(계정 삭제·인증정보 변경)"으로 사유가 한정되어 있다. 만료는 다음 요청의 401로만 드러나며 설계 위반이 아니다 |
| 확인 요청 (1) A-5, (2) 정적 리소스 Cache-Control | **AA 결정 대기**(A-5, A-7). PL은 판단하지 않는다 |

### 지적 사항
| 번호 | 심각도 | 내용 | 조치 (담당 / 확인 시점) |
|---|---|---|---|
| RV-008-1 | 낮음 (테스트 누락) | 로그인 "한쪽만 빈 값" 테스트가 빈 문자열(`""`)만 다룬다. 필드 **누락·null**(`{"password":"…"}` → `loginId` null로 `findByLoginId(null)` 호출, `{"loginId":"…"}` → password null)인 경우 401 `AUTH_LOGIN_FAILED`(500 아님)인지 확인하는 테스트가 없다 | dev-backend / **TASK-007 리뷰 시 확인**. `AuthApiTest`에 두 경우 추가. A-5 결정이 "한쪽이라도 빈 값이면 400"이면 기대값을 그 결정에 맞춘다 |
| RV-008-2 | 참고 | `XSRF-TOKEN` 쿠키의 `Secure`는 요청이 HTTPS인지(`request.isSecure()`)를 따른다. TLS를 끝내는 리버스 프록시 뒤에서 `server.forward-headers-strategy`를 설정하지 않으면 운영에서도 `Secure`가 붙지 않는다. API_SPEC 1.5는 세션 쿠키만 `Secure`를 요구하므로 계약 위반은 아님 | OP-1(운영 안내서) 기재 대상 — 프록시 사용 시 forward 헤더 설정(RV-004 (d)와 같은 항목). 코드 변경 없음 |
| RV-008-3 | 참고 | API-18에서 잠금 조회한 계정의 버전이 세션과 다르면(요청 처리 중 다른 관리자가 변경한 경합) 401을 내지만 세션을 무효화하지 않는다. 다음 요청에서 세션 검증 필터가 무효화하므로 결과는 같다 | 조치 불필요 |
| RV-008-4 | 참고 | `RequestPaths`는 디코딩 전 URI로 정확히 비교한다. 인코딩 경로는 허용 목록과 일치하지 않아 더 엄격하게 거부됨을 PL이 확인(공통 결과 표) | 이후 허용 경로를 늘릴 때도 "정확 일치 허용 목록 + 기본 거부" 원칙 유지 |

---

## RV-009 TASK-012 사후 보완 (DEC-043·DEC-044·A-4, 개발자2) — 승인

| 항목 | 결과 |
|---|---|
| `validatePassword` | 길이 `Array.from(value).length`(코드 포인트), `/^[\x21-\x7E]+$/`, 영문·숫자 각 1자, 정규화 없음, 빈 값 "필수 입력 항목입니다." — SCREEN_DESIGN 6절 표와 서버 `PasswordPolicy`와 같은 판정. 문구가 API_SPEC 2절과 일치. 경계(0x20·0x21·0x7E·0x7F, 한글·전각·이모지, 64·65자) 테스트 |
| ErrorCode 4종 | `types.ts`·목 오류 표가 API_SPEC 2절과 일치. 화면은 `showApiError`로 오류 `message` 대화상자(1.6절 DEC-044 행) — 테스트 확인 |
| API-19 주석 | API_SPEC 7.1 확정(`{data:{items}}`)과 일치 — A-4 해소 |

- 지적 없음. **참고**: TASKS.md 보고의 "A단계 후 12 파일 104건"은 실제 **103건**이다(B단계 추가 24건 = LoginPage 11 + PasswordChangePage 13). 결과에는 영향 없다.

---

## RV-010 TASK-013 로그인·비밀번호 강제 변경 화면 (개발자2) — 조건부 승인

### 확인 결과
| 항목 | 결과 |
|---|---|
| SCR-001(SCREEN_DESIGN 5절) | 입력란 2개·로그인 버튼, 회원가입·비밀번호 찾기 링크 없음, Enter 제출, 빈 값 문구 2종, 실패 문구는 서버 `message`를 입력란 아래 Alert로(공통 대화상자 없음 — 1.6), 성공 시 `passwordChangeRequired`로 `/password-change`·`/codes` 분기 |
| SCR-002(6절) | 안내 문구(대상 무관 1개), 규칙 힌트 문구 SCREEN_DESIGN과 일치, 즉시 검증(규칙·불일치·현재와 동일), 서버 `AUTH_CURRENT_PASSWORD_MISMATCH` → 현재 비밀번호 아래, `AUTH_PASSWORD_SAME_AS_CURRENT`·`VALIDATION_FAILED(newPassword)` → 새 비밀번호 아래, 성공 시 서버 message 스낵바 후 `/codes`, 헤더 [로그아웃]만, `/codes` 직접 접근 되돌림 |
| 오류 처리 규칙(RV-006 판단) | catch한 오류는 `showApiError`, `error.message` 직접 표시는 `AUTH_LOGIN_FAILED`(1.6 "SCR-001 오류 문구")와 입력란 표시 코드뿐 |
| 비밀번호 보관 | 상태(`useState`)에만 보관, `useMutation`·저장소 사용 없음 |
| 타입 기반 검사 대체 확인(DEC-042) | 신규·수정 코드의 Promise: `void submit()`(폼 제출 2곳), `await navigate(...)`(성공 이동 2곳, `handleLogout`), `void navigate(...)`(ApiErrorBridge 2곳), `onLogout={() => void handleLogout()}`. 미처리 거부 없음 — **RV-006-2 해소** |

### 개발자가 임의로 정한 동작 — PL 판단
| 내용 | 판단 |
|---|---|
| (3) 즉시 검증 시점: 입력란을 벗어난 뒤부터(이후 입력마다 갱신), 제출 시 전체 검증 | **승인.** SCREEN_DESIGN은 "즉시 검증"의 시점을 정하지 않았고, 첫 입력 글자부터 오류를 띄우지 않는 일반적인 방식이다. **이후 화면(SCR-003-P1·P2, SCR-005-P1·P2)도 같은 시점 규칙을 쓴다**(TASK-014·015·017). 설계서 명시는 AA 통보 |
| (4) 로그인 실패 시 비밀번호 입력란만 비움(아이디 유지) | **승인.** 계약·문구 변경이 없고 비밀번호를 화면에 남기지 않는 보수적 동작이다. QC 기대 결과에 "실패 후 비밀번호 입력란 빈 값"을 포함한다 |
| 공백뿐인 아이디는 빈 값("아이디를 입력하세요.") | **승인.** API_SPEC 1.1(아이디 앞뒤 공백 제거)과 같은 정규화(`toLoginId`)를 쓴 결과이며 서버 정규화와 일치한다 |
| (2) 설계에 없는 빈 값 문구(현재 비밀번호·새 비밀번호 확인)는 "필수 입력 항목입니다." | **승인.** API_SPEC 2절 표준 "필수" 문구이고 서버 `currentPassword` 필수 사유와 같다. SCREEN_DESIGN 6절 명시는 AA 통보 |
| (5) 로그인 상태에서 `/login`·(변경 불필요 상태에서) `/password-change` 직접 접근 시 이동 규칙 미구현 | **AA 결정 대기(A-6).** PL은 판단하지 않는다. 현재 동작: `/login`은 로그인 화면 표시(다시 로그인하면 6.1대로 기존 세션 교체), `/password-change`는 화면 표시(API-18은 6.4 "변경 필요 상태가 아니어도 호출 가능") — 계약 위반은 없다 |
| (1) A-5 | 화면은 빈 입력을 먼저 막아 서버를 호출하지 않으므로 A-5 결정과 무관. 서버 `VALIDATION_FAILED` 수신 시 입력란 표시 처리도 있음 |

### 지적 사항
| 번호 | 심각도 | 내용 | 조치 |
|---|---|---|---|
| RV-010-1 | 참고 | 로그인 실패가 아닌 오류(500·CSRF 403 등)에서도 비밀번호 입력란을 비운다 | 위 (4) 판단 범위로 인정. 조치 불필요 |

- 조건: **A-6 결정이 "이동 규칙 필요"이면 개발자2가 라우트 가드에 반영**(TASK-019 착수 전, 해당 리뷰에서 확인). 결정 전에는 현행 유지.

---

## RV-007~010 AA·PM 결정 대기 항목 (PL은 판단하지 않음)
> 2026-12-11 상태: **A-5·A-6·A-7 모두 해소**(PM 결정, AA 설계서 반영 — 미커밋 작업 트리에서 PL 대조). 후속 작업은 TASKS.md에 배정했다.
> | ID | 결정 | 설계서 반영(대조 결과) | 후속 TASK |
> |---|---|---|---|
> | A-5 | **DEC-045**: 아이디·비밀번호 중 하나라도 빈 값이면 400 `VALIDATION_FAILED`(빈 필드만 `fieldErrors`, "필수 입력 항목입니다."). 아이디 = 누락·null·정규화 후 빈 값, 비밀번호 = 누락·null·`""`만(공백뿐 → 401). 판정은 계정 조회 전 | API_SPEC 6.1 빈 값 판정 표, ARCHITECTURE 5.2·5.6 문언 일치, SCREEN_DESIGN 5절(화면 동작 변화 없음). 현재 서버(`AuthController`)·목(`handlers/auth.ts`)은 "둘 다 빈 경우만 400"이라 **불일치 — 수정 필요** | 서버 **TASK-020**(dev-backend, RV-008-1 흡수), 목 **TASK-021**(dev-frontend) |
> | A-6 | **DEC-046**: 로그인 상태 `/login` → 변경 필요면 `/password-change`, 아니면 `/codes`. 변경 불필요 상태 `/password-change` → `/codes`. 안내 문구 없음, 방문 기록 대체(replace) 이동 | SCREEN_DESIGN 4절 "주소 직접 접근 시 이동 규칙" 표(8행), 5·6절 진입 조건. 현재 라우트 가드에 두 규칙 **없음 — 추가 필요** | **TASK-022**(dev-frontend, TASK-019 착수 전) |
> | A-7 | **DEC-047**: `/assets/**`만 `Cache-Control: max-age=31536000, immutable`. `index.html`·`/`·SPA 경로·해시 없는 루트 파일·`/api/**`는 Spring Security 기본(no-cache, no-store) 유지 | ARCHITECTURE 1절 캐시 정책 표, TECH_STACK 7절 주석(AQ-04 변경 아님) | **TASK-018**(dev-backend)에 구현·헤더 테스트·JAR 실측 추가 |

| ID | 항목 | 영향 | 제기 |
|---|---|---|---|
| A-5 | (계속) **API-15 "둘 다 빈 값이면 400"의 해석** — 둘 다 빈 경우만(현재 서버·목 구현, API_SPEC 6.1 문언) 인지, 어느 하나라도(ARCHITECTURE 5.6 "빈 값만 400", WORK_ORDER_BE TASK-005 4항) 인지 | 서버 `AuthController.login` 조건 1줄·테스트 2건, 목 핸들러. 화면 영향 없음(빈 입력 선차단) | PL(RV-006), 개발자1(TASK-005) |
| A-6 | **로그인 상태에서 `/login` 직접 접근, 변경 불필요 상태에서 `/password-change` 직접 접근 시 화면 이동 규칙** — SCREEN_DESIGN 4절 흐름에 없음 | 프론트 라우트 가드(TASK-013 범위). 계약 영향 없음 | 개발자2(TASK-013) |
| A-7 | **Spring Security 기본 응답 헤더의 캐시 제어가 정적 리소스에도 붙는 문제** — 보안 필터가 모든 응답에 `Cache-Control: no-cache, no-store, …`(및 `Pragma`·`Expires`)를 붙일 수 있어 `/assets/*`(해시 파일명 번들)도 캐시되지 않는다. `index.html` 캐시 방지(RV-004-3)와 `/assets/*` 장기 캐시를 어떻게 둘지 정책 미정 | 성능(재방문 시 번들 재다운로드), 재배포 시 화면 갱신. 실제 헤더는 TASK-018에서 JAR 기동으로 측정·보고 | 개발자1(TASK-005) |

### AA 통보 사항 (결정 아님, 설계서 반영 검토)
- ARCHITECTURE 3.1 `common/security`: `JsonLoginFilter/Handler` 삭제(로그인은 `AuthController`+`AuthService`), `SecurityErrorResponder`·`SessionUser` 추가. `common/error`에 `FieldValidationException`, `common/util`에 `RequestPaths` 추가(RV-008 ①⑤).
- SCREEN_DESIGN 6절: 현재 비밀번호·새 비밀번호 확인의 빈 값 문구("필수 입력 항목입니다."), 즉시 검증 시점(입력란 이탈 후, 제출 시 전체)을 명시 검토(RV-010 판단).
- OP-1: 리버스 프록시 사용 시 `server.forward-headers-strategy` 설정이 클라이언트 IP(8.2)와 `XSRF-TOKEN` 쿠키 `Secure`(RV-008-2)에 함께 영향.

### 커밋 계획 (PL 권고 — 한 커밋 한 TASK, TECH_STACK 8.1)
백엔드 `GlobalExceptionHandler.java`·`CommonTestController.java`·`ErrorCodeTest.java`는 DEC 보완과 TASK-005 변경이 한 파일에 섞여 있다. **파일이 아니라 hunk 단위로 나눈다**(대화형 `git add -p` 대신 패치 파일을 `git apply --cached`로 스테이징). 각 단계의 단독 빌드는 PL이 확인했다(RV-007~010 공통 표).

| 순서 | 메시지(안) | 포함 |
|---|---|---|
| 1 | `[TASK-004] DEC-043 비밀번호 허용 문자(ASCII 0x21~0x7E, 공백 불허) 반영` | `PasswordPolicy.java`, `ValidationMessages.java`, `PasswordPolicyTest.java`, `AccountConstraintTest.java`, `ErrorCodeTest.java`의 비밀번호 문구 hunk만 |
| 2 | `[TASK-003] DEC-044 /api 프레임워크 오류 공통 형식, RV-004-2 쿼리 타입 오류 구분` | `ErrorCode.java`, `GlobalExceptionHandler.java`(`FieldValidationException` 처리 hunk 제외), `ErrorCodeTest.java` 나머지 hunk, `GlobalExceptionHandlerTest.java`, `FrameworkErrorHandlingTest.java`(신규), `CommonTestController.java`의 `SearchCond`·`/api/test/search` hunk만 |
| 3 | `[TASK-005] 인증·보안 (SecurityConfig, CSRF 쿠키, 세션 30분, 세션 검증·변경 강제 필터, CurrentUser, API-15~18)` | 남은 `backend/` 변경 전부 |
| 4 | `[TASK-012] DEC-043 비밀번호 즉시 검증, DEC-044 오류 코드 4종, API-19 주석 확정` | `frontend/src/`: `utils/validation.ts`, `utils/validation.test.ts`, `api/types.ts`, `mocks/errors.ts`, `mocks/auth.test.ts`, `components/frameworkErrors.test.tsx`(신규) |
| 5 | `[TASK-013] SCR-001 로그인·SCR-002 비밀번호 강제 변경 화면, RV-006-2 조치` | 남은 `frontend/` 변경 전부 |
| 6 | `[RV-007~010] TASK-003·004·005·012·013 리뷰 결과와 TASK 상태 반영` | `docs/tasks/REVIEW.md`, `docs/tasks/TASKS.md` |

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
> 2026-12-11 상태: **A-1 해소**(DEC-043, RV-007·009), **A-2 해소**(DEC-044, RV-007·009), **A-3·A-4 해소**(API_SPEC 1.6·7.1 명확화 커밋 `ab6d638`에 포함, 구현 일치), **A-5 미결** → RV-007~010 결정 대기 표로 이관.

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
| 2026-12-11 | RV-007(TASK-003·004 사후 보완 승인), RV-008(TASK-005 조건부 승인), RV-009(TASK-012 사후 보완 승인), RV-010(TASK-013 조건부 승인) 기록. A-1~A-4 해소, RV-004-2·RV-006-2·RV-006-4 해소 확인. AA 결정 대기 A-6·A-7 추가, 커밋 계획 기재 | PL |
| 2026-12-11 | RV-011(TASK-006 승인), RV-012(TASK-009 승인), RV-013(TASK-014 조건부 승인) 기록, AA 결정 대기 A-8·A-9 추가, 커밋 계획 기재(이 이력 행은 RV-014~019 작성 시 보완) | PL |
| 2026-12-11 | RV-014(TASK-020 승인), RV-015(TASK-010 승인), RV-016(TASK-007 조건부 승인), RV-017(TASK-021 승인), RV-018(TASK-022 승인), RV-019(TASK-015 승인) 기록. RV-008-1·RV-001-4·RV-013-1 해소 확인, RV-011-3 판단. AA 결정 대기 A-10·A-11 추가, TASK별 단독 빌드·커밋 계획 기재 | PL |
