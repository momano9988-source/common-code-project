# 작업 목록 (TASKS)

| 항목 | 내용 |
|---|---|
| 작성 | PL, 2026-12-10 |
| 기준 | 요구사항 기준선 **v1.1**(DEC-039), 설계서 5종 **승인본**(TECH_STACK·DB_DESIGN·API_SPEC·SCREEN_DESIGN·ARCHITECTURE — DEC-033~DEC-039). 이후 결정 DEC-040~DEC-047 반영본 |
| 입력 | ARCHITECTURE.md 12절(BE-1~9, FE-1~5, OP-1), API_SPEC.md 1.3·1.5·1.6·5.4·10절, TECH_STACK.md 8·9절 |
| 작업 지시서 | 백엔드: `docs/tasks/WORK_ORDER_BE.md` / 프론트엔드: `docs/tasks/WORK_ORDER_FE.md` |
| 코드 리뷰 결과 | `docs/tasks/REVIEW.md` |
| 일정 | **날짜 미기재** — Q16(종료 목표일) 미결(RSK-001). 공수는 인일(1인 1일) 추정치이며 리뷰 수정·QC 결함 조치 공수는 제외 |

- 담당 표기: **dev-backend = 개발자1**, **dev-frontend = 개발자2**.
- 이 문서의 "상태"·"결과 보고" 칸은 개발자가 갱신한다(에이전트 규칙: 착수 시 "진행", 완료 시 "리뷰요청" + 결과 기록). 그 외 칸(범위·선행·완료 기준)은 PL만 수정한다.
- 설계서와 다르게 구현해야 할 이유가 생기면 임의로 바꾸지 말고 결과 보고에 **"PL/AA 확인 필요"** 로 적고 해당 부분을 멈춘다.

---

## 1. 상태 정의
| 상태 | 의미 |
|---|---|
| 대기 | 선행 TASK 미완료 |
| 착수가능 | 선행 TASK 완료(또는 선행 없음) |
| 진행 | 개발자 작업 중 |
| 리뷰요청 | 개발자 완료 보고, PL 리뷰 대기 |
| 수정요청 | PL 리뷰 결과 수정 필요(REVIEW.md 참조) |
| 완료 | PL 리뷰 승인 |
| 보류 | 외부 확인(PM/AA) 대기 |

- 선행 TASK가 "완료"(PL 승인)가 되어야 후속 TASK를 "착수가능"으로 바꾼다. 단, **같은 담당자의 연속 TASK는 선행이 "리뷰요청"이면 착수해도 된다**(리뷰 지적 시 선행 TASK 수정 우선).

---

## 2. TASK 목록

### 2.1 환경구성 (WBS 4단계)
| TASK-ID | 제목 | 담당 | 설계 단위 | 관련 REQ | 관련 API / SCR | 선행 | 공수(인일) | 상태 |
|---|---|---|---|---|---|---|---|---|
| TASK-001 | 백엔드 프로젝트 골격(Gradle·Boot·Flyway V1·Testcontainers·개발 DB) + 버전 확인 보고 | dev-backend | BE-1(일부), BE-2 | REQ-005 | - | - (착수 전제 E-1·E-3 해소) | 1.5 | 완료 |
| TASK-002 | 프론트 프로젝트 골격(Vite·React·TS·MUI·Router·Query·Vitest·MSW·ESLint) + 버전 확인 보고 | dev-frontend | FE-1(일부) | - | - | - (착수 전제 E-2 해소) | 1.0 | 완료 |

### 2.2 백엔드 개발 (개발자1)
| TASK-ID | 제목 | 담당 | 설계 단위 | 관련 REQ | 관련 API / SCR | 선행 | 공수(인일) | 상태 |
|---|---|---|---|---|---|---|---|---|
| TASK-003 | 백엔드 공통 기반: 응답·오류 포맷, ErrorCode, 예외 처리, 페이징 검증, 정규화·LIKE 이스케이프, 로깅·MDC·요청 로그·`[AUDIT]`, SPA 포워드 | dev-backend | BE-1 | REQ-005, REQ-008 | API_SPEC 1.1~1.4, 2 | TASK-001 | 2.0 | 완료 |
| TASK-004 | 계정 공통 부품: `PasswordPolicy`, 아이디 정규화, `Account` 엔티티·리포지토리, PasswordEncoder | dev-backend | BE-3(선행 부품) | REQ-011, REQ-012, REQ-014 | (API-15·18·20·21, 5.3, 5.7 공통) | TASK-001 | 1.0 | 완료 |
| TASK-005 | 인증·보안: SecurityConfig, CSRF 쿠키, 세션 30분, 세션 검증·변경 강제 필터, `CurrentUser`, 로그인·로그아웃·me·본인 비밀번호 변경 | dev-backend | BE-3 | REQ-012, REQ-011, REQ-008 | API-15~18 | TASK-003, TASK-004 | 3.0 | 완료 |
| TASK-006 | 초기 admin 생성(`InitialAdminInitializer`) | dev-backend | BE-4 | REQ-011, REQ-012 | (기동 처리, 5.3) | TASK-004, TASK-003 | 1.0 | 완료 |
| TASK-007 | 계정 관리 API | dev-backend | BE-5 | REQ-011 | API-19~22 | TASK-005 | 2.0 | 착수가능 |
| TASK-008 | 비밀번호 복구 기동 모드(REQ-014, **백엔드 전용**) | dev-backend | BE-6 | REQ-014 | (API 없음, 5.7) | TASK-004, TASK-003 | 1.5 | 착수가능 |
| TASK-009 | 그룹코드 API(검색·페이징·재등록 복원·연쇄 삭제) | dev-backend | BE-7 | REQ-001-1, REQ-002-1, REQ-003-1, REQ-004-1, REQ-006, REQ-007, REQ-008 | API-01~05 | TASK-005 | 3.0 | 완료 |
| TASK-010 | 상세코드 API | dev-backend | BE-8 | REQ-001-2, REQ-002-2, REQ-003-2, REQ-004-2, REQ-006, REQ-008 | API-06~10 | TASK-009 | 2.0 | 착수가능 |
| TASK-011 | 삭제 코드 조회·일괄 복원 API(전체 성공/전체 취소) | dev-backend | BE-9 | REQ-013, REQ-008 | API-11~14 | TASK-010 | 2.5 | 대기 |
| TASK-018 | 단일 배포본(JAR) 빌드: 프론트 빌드 결과 포함, SPA 라우팅 확인, `/assets/**` 캐시 헤더(DEC-047) | dev-backend | BE-1(배포 부분) | REQ-005(AS-05) | - | TASK-002, TASK-003 | 1.25 | 착수가능 |
| TASK-020 | 로그인 빈 값 400 반영(DEC-045): `AuthController` 빈 값 조건, `AuthApiTest`(RV-008-1 흡수) | dev-backend | BE-3(보완) | REQ-012 | API-15 | TASK-005 | 0.5 | 착수가능 |

### 2.3 프론트엔드 개발 (개발자2) — 백엔드 완성 전 **MSW 목(API_SPEC 계약 기준)** 으로 개발
| TASK-ID | 제목 | 담당 | 설계 단위 | 관련 REQ | 관련 API / SCR | 선행 | 공수(인일) | 상태 |
|---|---|---|---|---|---|---|---|---|
| TASK-012 | 프론트 공통 기반: `api/client.ts`(CSRF·오류 공통 처리), `types.ts`(전체 계약), MSW 기반·인증 핸들러, 레이아웃·헤더, AuthContext·라우트 가드, 공통 컴포넌트 | dev-frontend | FE-1 | REQ-012, REQ-008 | API_SPEC 1.1~1.6, API-15~17, SCREEN_DESIGN 3·4 | TASK-002 | 3.0 | 완료 |
| TASK-013 | 로그인·비밀번호 강제 변경 화면 | dev-frontend | FE-2 | REQ-012, REQ-011, REQ-014(화면 영향 없음 확인) | SCR-001, SCR-002 / API-15~18 | TASK-012 | 1.5 | 완료 |
| TASK-014 | 공통코드 관리 — 검색·그룹 목록·그룹 등록/수정 모달·그룹 삭제 | dev-frontend | FE-3(그룹) | REQ-001-1, REQ-002-1, REQ-003-1, REQ-004-1, REQ-006, REQ-007, REQ-008 | SCR-003, SCR-003-P1 / API-01~05 | TASK-012 | 3.0 | 완료 |
| TASK-015 | 공통코드 관리 — 상세 목록(일치 행 강조)·상세 등록/수정 모달·상세 삭제 | dev-frontend | FE-3(상세) | REQ-001-2, REQ-002-2, REQ-003-2, REQ-004-2, REQ-006, REQ-007, REQ-008 | SCR-003, SCR-003-P2 / API-06~10 | TASK-014 | 2.0 | 착수가능 |
| TASK-016 | 삭제 코드 조회·복원 팝업 | dev-frontend | FE-4 | REQ-013 | SCR-004 / API-11~14 | TASK-014 | 2.5 | 착수가능 |
| TASK-017 | 계정 관리 화면 | dev-frontend | FE-5 | REQ-011 | SCR-005, SCR-005-P1·P2 / API-19~22 | TASK-012 | 2.0 | 착수가능 |
| TASK-021 | MSW 로그인 목 빈 값 400 반영(DEC-045): `mocks/handlers/auth.ts`, `mocks/auth.test.ts` | dev-frontend | FE-1(보완) | REQ-012 | API-15 | TASK-013 | 0.25 | 착수가능 |
| TASK-022 | 로그인 상태 화면 이동 규칙(DEC-046): 라우트 가드 — SCREEN_DESIGN 4절 주소 직접 접근 표 | dev-frontend | FE-1·FE-2(보완) | REQ-012 | SCR-001, SCR-002 / API-17 | TASK-013 | 0.75 | 착수가능 |

### 2.4 통합
| TASK-ID | 제목 | 담당 | 설계 단위 | 관련 REQ | 관련 API / SCR | 선행 | 공수(인일) | 상태 |
|---|---|---|---|---|---|---|---|---|
| TASK-019 | 실 백엔드 연동 점검(MSW 해제, Vite 프록시) 및 계약 불일치 보고 | dev-frontend (개발자1 지원) | API_SPEC 10절 | 1차 16건 중 화면 대상 15건 | API-01~22, SCR 전체 | TASK-005·007·009·010·011·020, TASK-013~017·021·022, TASK-018 | 1.5 | 대기 |

### 2.5 미배정
| 단위 | 내용 | 상태 |
|---|---|---|
| OP-1 설치·운영 안내서 | ARCHITECTURE 10절 절차(값 기재 금지) | **PM 확인 필요 — 작성 주체 미정**(TASK 미생성). PL 권고는 PM 보고 참조 |

### 2.6 공수 합계 (참고)
| 구분 | 인일 |
|---|---|
| 개발자1(백엔드) | TASK-001·003~011·018·020 = **21.25** (2026-12-11 DEC-045·047 후속 +0.75) |
| 개발자2(프론트) | TASK-002·012~017·019·021·022 = **17.5** (2026-12-11 DEC-045·046 후속 +1.0) |
| 합계 | 38.75 (리뷰 수정·결함 조치·OP-1 제외) |

---

## 3. 선후 관계

```
[백엔드 — 개발자1]
TASK-001 ─┬─> TASK-003 ─┬─────────────────────────────> TASK-018 (← TASK-002)
          │             │
          └─> TASK-004 ─┼─> TASK-005 ─┬─> TASK-007
                        │             ├─> TASK-009 ─> TASK-010 ─> TASK-011
                        │             └─> TASK-020 (DEC-045)
                        ├─> TASK-006 (← TASK-003)
                        └─> TASK-008 (← TASK-003)

[프론트 — 개발자2]
TASK-002 ─> TASK-012 ─┬─> TASK-013 ─┬─> TASK-021 (DEC-045 목)
                      │             └─> TASK-022 (DEC-046 가드)
                      ├─> TASK-014 ─┬─> TASK-015
                      │             └─> TASK-016
                      └─> TASK-017

[통합]
백엔드 API TASK(005·007·009·010·011·020) + 프론트 화면 TASK(013~017·021·022) + TASK-018 ─> TASK-019 ─> QC
```

- 프론트 화면 TASK는 백엔드 TASK를 선행으로 두지 않는다(MSW 목으로 API_SPEC 계약 기준 개발). 실 백엔드와의 정합은 TASK-019에서 확인한다.
- `PasswordPolicy`·아이디 정규화(TASK-004)는 계정 작업 안에서 **가장 먼저** 만든다. 로그인·본인 변경(TASK-005), 초기 admin(TASK-006), 계정 등록·변경(TASK-007), 복구 기동 모드(TASK-008)가 **같은 부품을 사용**해야 한다(ARCHITECTURE 3.1).
- REQ-014(TASK-008)는 **백엔드 전용**이다. 프론트 작업 없음(SCR-002 재사용, ARCHITECTURE 12.3).

### 3.1 권장 진행 순서 (같은 담당자 내)
| 담당 | 순서 | 이유 |
|---|---|---|
| 개발자1 | 001 → 003 → 004 → 005 → 006 → 018 → 009 → **020**(소규모, 바로) → 010 → 011 → 007 → 008 | 인증이 모든 API의 전제. 초기 admin이 있어야 실제 로그인 가능. 단일 JAR(018)은 배포 위험을 조기 해소. 공통코드(우선순위 상)를 계정 API보다 먼저. REQ-014는 우선순위 미확정(ISS-010, "중(안)") |
| 개발자2 | 002 → 012 → 013 → 014 → **021 → 022**(소규모, 바로) → 015 → 016 → 017 → (백엔드 완료 후) 019 | 백엔드 진행과 무관하게 MSW로 진행. 019는 백엔드 API TASK 완료 후 |

---

## 4. 공통 완료 기준 (모든 TASK에 적용 — Definition of Done)
1. **설계 준수**: ARCHITECTURE·DB_DESIGN·API_SPEC·SCREEN_DESIGN 승인본과 일치. API 요청·응답 필드명·HTTP 상태·오류 코드·메시지 문구는 API_SPEC과 **글자 단위로 일치**.
2. **테스트**: TASK 범위의 단위 테스트(백엔드는 필요 시 Testcontainers 통합 테스트 포함)를 작성하고 실행해 통과. 결과 보고에 **실제 실행 명령과 통과/실패 수**를 적는다. 실행하지 않은 테스트를 통과로 적지 않는다.
   - 백엔드: `./gradlew build`(테스트 포함) 성공. 테스트 `@DisplayName`에 관련 REQ-ID 표기(TECH_STACK 8.2).
     - 실패 예외 없음. DEC-041의 "알려진 실패 1건" 예외는 TASK-001 승인(RV-003)으로 끝났다.
   - 프론트: `npm run typecheck`, `npm run lint`, `npm test -- --run`, `npm run build` 모두 성공.
     - `lint`는 **비타입 규칙만** 적용한다(DEC-042, TECH_STACK 5.1). 타입 기반 검사(처리하지 않은 Promise 등)는 PL이 리뷰에서 직접 확인한다.
3. **코딩 규칙**: TECH_STACK 8절(백엔드 8.2, 프론트 8.3) 준수. 적용된 Flyway 스크립트(`V1__init_schema.sql` 포함)는 수정하지 않는다 — DEC-040의 1회 예외는 종료. 스키마 변경이 필요하면 멈추고 보고한다(PM 승인 사항).
4. **비밀정보 금지**: 비밀번호·해시·DB 비밀번호 값이 소스·설정·테스트 픽스처·로그·문서에 없음(테스트는 실행 시 생성한 임의 값 사용 — TECH_STACK 6절, DEC-028). 결과 보고에 확인 방법(검색 명령)을 적는다.
5. **범위 준수**: 개발자1은 `backend/`만, 개발자2는 `frontend/`만 수정(단, 이 문서의 상태·결과 보고 칸은 갱신).
6. **추적 ID**: 커밋하는 경우 메시지 `[TASK-xxx] 요약`, 한 커밋은 한 TASK(TECH_STACK 8.1).
7. **결과 보고**: 아래 5절 해당 TASK 행에 상태 "리뷰요청", 변경 파일 목록(또는 디렉터리), 테스트 결과, 확인 필요 사항을 기록.

---

## 5. 착수 전제 (환경) — 현재 작업 PC에서 해소 (2026-12-10 PL 확인)

| ID | 항목 | 필요 (TECH_STACK) | 현재 상태 | 영향 TASK |
|---|---|---|---|---|
| E-1 | JDK | Java **25** | **해소** — Temurin 25.0.5.1+2 (PATH·JAVA_HOME) | 백엔드 전체 |
| E-2 | Node.js | **v26 LTS** | **해소** — v26.15.0 (npm 11.21.3) | 프론트 전체 |
| E-3 | Docker | 데몬 사용 가능(AS-08) | **해소** — 서버 29.10.1, 데몬 실행 중 | 개발 DB·Testcontainers |

- 다른 PC에서 작업을 이어 갈 때는 그 PC에서 E-1~E-3을 다시 확인한다. 소프트웨어 설치·기동은 개발 PC 관리 사항이므로 **PM 확인 후** 진행한다.

### 5.1 이전 작업 PC 기록 (참고)
최초 작업 분해 시 확인한 이전 PC는 E-1(java 11.0.13), E-2(Node v22.22.3), E-3(Docker 데몬 미기동)이 미충족이었다. 현재 작업에는 적용하지 않는다.

---

## 6. 결과 보고 (개발자 기록란)

| TASK-ID | 상태 | 담당 | 변경 파일(요약) | 테스트 결과(명령 / 통과·실패 수) | 확인 버전·보고 사항 / PL·AA 확인 필요 |
|---|---|---|---|---|---|
| TASK-001 | 완료 | dev-backend | `backend/`: `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradlew`, `gradlew.bat`, `gradle/wrapper/`, `compose.yaml`, `.env.example`, `.gitignore`, `.gitattributes`, `src/main/java/com/ccm/`(`CommonCodeApplication`, `package-info` 16개), `src/main/resources/`(`application.yml`, `application-local.yml`, `db/migration/V1__init_schema.sql`), `src/test/java/com/ccm/`(`IntegrationTestSupport`, `SchemaMigrationTest`). 미커밋 | 2026-12-10 재실행(DEC-040 반영 후). `./gradlew --no-daemon clean build` **성공**: 11건 중 **11 통과 / 0 실패**(skip 0), `ccm-0.1.0.jar` 생성. V1 ↔ DB_DESIGN 4절 DDL `diff` 차이 없음. 개발 DB: 볼륨 재생성 후 `local` 프로파일 기동 — 1회차 빈 스키마에 V1 적용 성공, 2회차 검증 1건·추가 적용 없음, 이력 1건, 업무 테이블 0행, 카탈로그의 `ck_code_detail_del_info`에 `del_type IS NOT NULL` 확인. 비밀정보: 실제 개발 비밀번호 문자열 검색(`grep -rlF`, `backend/`·`docs/`) `backend/.env` 외 0건. 확인 후 앱 종료, DB 컨테이너 중지(볼륨 유지) | **RV-001 조치(DEC-040)**: RV-001-1 — `V1__init_schema.sql`의 `ck_code_detail_del_info` 삭제 분기에 `del_type IS NOT NULL AND` 추가(V1 직접 수정, **V1 커밋 전 반영**). RV-001-2 — `SchemaMigrationTest`에 삭제 상세 `S`·`G` 저장 성공, `X` 거부 테스트 추가. 볼륨 `ccm_ccm-db-data` 삭제 전 확인: `account`·`code_detail`·`code_group` 각 0행(`flyway_schema_history` 1행), 이 볼륨을 쓰는 컨테이너는 `ccm-db-1`뿐. `ccm-db-1`과 이 볼륨만 삭제 후 `docker compose up -d`로 재생성. 다른 PC에 수정 전 V1을 적용한 DB가 있으면 Flyway 체크섬 불일치가 발생한다. PL/AA 확인 필요 사항 없음. 버전: Temurin 25.0.5.1+2, Gradle 9.9.3, Boot 4.2.0, Hibernate 7.4.15.Final, Flyway 12.11.0, JDBC 42.7.14, Testcontainers 2.0.5, JUnit Jupiter 6.1.3, `postgres:18.7`, Docker 서버 29.10.1(TECH_STACK 값과 차이 없음). 실행(`backend/`, Git Bash): `.env.example`을 `.env`로 복사해 값 입력 → `docker compose up -d` → `./gradlew bootJar` → `set -a; . ./.env; set +a; SPRING_DATASOURCE_PASSWORD="$CCM_DEV_DB_PASSWORD" java -jar build/libs/ccm-0.1.0.jar --spring.profiles.active=local` / 테스트 `./gradlew build`. 커밋 시 `git update-index --add --chmod=+x backend/gradlew` 필요 |
| TASK-002 | 완료 | dev-frontend | `frontend/`: package.json, package-lock.json, index.html, vite.config.ts, tsconfig.json, eslint.config.js, .env.mock, .gitignore, .gitattributes, .nvmrc, .prettierrc, .prettierignore, src/(main·App·router.tsx, App.test.tsx, pages/ 자리표시 4개, mocks/(server·browser·handlers/index.ts, server.test.ts), test/setup.ts) | 2026-12-10, Node v26.15.0. `npm ci` 성공(취약점 0) / `npm run typecheck` 성공 / `npm run lint` 성공(**비타입 규칙만**, 아래 ①) / `npm test -- --run` 7 통과·0 실패(파일 2) / `npm run build` 성공(`dist/index.html` + `dist/assets/index-*.js`, 워커·목 코드 미포함). `dev:mock`·`dev` 콘솔: 설치된 Edge를 headless로 띄워 CDP로 수집(눈 확인 아님) — `dev:mock`은 "[MSW] Mocking enabled.", `/api/auth/me` 401 / `dev`는 MSW 표시·워커 등록 없음, `/api`는 8080 프록시(백엔드 미기동이라 502). 비밀값 확인: `grep -rniE "password\|secret\|passwd\|비밀번호"`(node_modules·dist·lock 제외) → 화면명·경로만 검출. 실행 방법: `npm ci`, `npm run dev`, `npm run dev:mock`, `npm test`, `npm run build`. 백엔드 없이 MSW 목 기준 | **확인 버전**(lock): Node 26.15.0, npm 11.21.3, React·react-dom 19.3.1, TypeScript 7.0.2, Vite 8.4.2, React Router 8.5.4, TanStack Query 5.108.7, MUI 9.6.0, @emotion/react 11.14.0, @emotion/styled 11.14.1, Vitest 5.1.2, @testing-library/react 16.3.3, dom 10.4.2, user-event 14.6.15, MSW 3.0.10, ESLint 10.16.0, Prettier 3.10.2. **추가 개발 의존성**: @vitejs/plugin-react 6.3.1(React 변환), jsdom 31.1.0(테스트 DOM), @eslint/js 10.0.1(기본 규칙), eslint-plugin-react-hooks 7.1.1(Hooks 규칙), @babel/core 8.1.5·@babel/eslint-parser 8.1.5(TS/TSX 파싱, ①), globals 17.15.0(린트 전역), @types/react 19.3.3, @types/react-dom 19.3.0, @types/node 26.6.12(타입). **PL/AA 확인 필요** ① typescript-eslint 8.75.0(최신)은 TS 7.0 비호환: peer `typescript >=4.8.4 <6.1.0`(설치 시 ERESOLVE), 강제 설치 후 실행하면 `Error: typescript-eslint does not support TS 7.0.` → 미설치, TS 7.0 유지, Babel 파서로 비타입 규칙만 적용. 대안: TS 6 API 병행 설치(오류 안내 링크의 방식) 또는 7.1+ 지원 대기(typescript-eslint issue 10940) — AA 결정 요청. ② 지시서의 `onUnhandledRequest: 'error'`는 MSW 3.0에서 `onUnhandledFrame: 'error'`로 이름이 바뀌어 새 이름 사용(지시서 문구 정정 요청) |
| TASK-003 | 완료 | dev-backend | `backend/` 미커밋. 수정: `build.gradle.kts`(+`spring-boot-starter-webmvc-test`, +`spring-security-crypto`는 TASK-004 공용), `src/main/resources/application.yml`(로그 패턴·주석). 신규 main(`com.ccm.common.*`): `api/`(ApiResponse, PageResponse, PageQuery, ValidPageSize, ErrorResponse), `error/`(ErrorCode, BusinessException, GlobalExceptionHandler, ValidationMessages), `logging/`(MdcKeys, TraceIds, RequestLoggingFilter), `audit/`(AuditLogger, SystemUser), `util/`(InputNormalizer, LikeEscaper), `config/`(ClockConfig, SpaWebConfig). 신규 test: `common/support/`(CommonTestController, CommonWebTestSupport, LogCapture), `common/error/`(ErrorCodeTest, GlobalExceptionHandlerTest), `common/api/PagingTest`, `common/util/`(InputNormalizerTest, LikeEscaperTest), `common/audit/AuditLoggerTest`, `common/logging/RequestLoggingFilterTest`, `common/config/JsonTimeAndSpaTest`, `src/test/resources/static/`(index.html, assets/existing.js) | 2026-12-11, JDK Temurin 25.0.5.1. `./gradlew --no-daemon clean build` **성공**: 전체 94건 **94 통과 / 0 실패**(skip 0, 14개 클래스; 기존 SchemaMigrationTest 11 포함, TASK-003분 49건·TASK-004분 34건). 추가 확인: 일회용 postgres:18.7(임의 비밀번호)로 `ccm-0.1.0.jar` 기동 → 로그 `...INFO [traceId] [-] ... GET /api/x 404 4ms` 형식·파일 출력 확인, 로그·출력에 DB 비밀번호 0건. 비밀정보: 개발 DB 비밀번호 값 `grep -rlF`(`backend/src`, `build.gradle.kts`, `compose.yaml`, `.env.example`, `docs/`) 0건, 소스의 `password =` 리터럴 대입 없음 | **지시서와 다른 점**: ① SPA "포워드"는 `/**` 리소스 리졸버로 구현(없는 비-API·무확장자 경로는 index.html 본문을 200으로 응답, `/`만 `forward:/index.html`). 사유: `/**` 컨트롤러 포워드는 정적 리소스를 가리고 다단계 경로를 정규식으로 다룰 수 없음. ② 패키지 `common/util`, `common/config` 추가(ARCHITECTURE 3.1 목록에 없음). **PL/AA 확인 필요**: (a) API_SPEC 2절에 없는 프레임워크 오류(없는 `/api/**` 404, 405, 415, 406)는 오류 코드가 없어 Spring 기본 응답(`application/problem+json`, 상태 유지)으로 둠 — 포맷 통일 원하면 신규 코드 필요(AA). (b) 쿼리 파라미터 타입 불일치·필수 파라미터 누락은 `BAD_REQUEST`로 처리(page=abc 등 `PageQuery` 바인딩 실패는 `VALIDATION_FAILED`+"허용되지 않은 값입니다."). 명세에 명시 없어 임의 판단. (c) 로그 시각은 JVM 기본 시간대 기준(오프셋 포함 ISO-8601), JSON 시각만 Asia/Seoul로 고정 — 로그도 Asia/Seoul 고정이 필요하면 지시 요청. (d) `SERVER_FORWARD_HEADERS_STRATEGY`는 Boot 표준 환경변수로 기본값 없음(OP-1 기재 대상). (e) 테스트용 `src/test/resources/static/index.html` 존재 — TASK-018에서 JAR 검사 시 테스트 클래스패스와 겹쳐도 JAR에는 포함되지 않음. 사용법: 컨트롤러는 `@Valid PageQuery`를 검색 조건 객체와 별도 모델 속성으로 받음. **[2026-12-11 DEC-044·RV-004-2 보완, 미커밋]** (a) 해소: `/api/**`의 404·405·406·415를 공통 `error` 형식(`API_NOT_FOUND`·`METHOD_NOT_ALLOWED`·`NOT_ACCEPTABLE`·`UNSUPPORTED_MEDIA_TYPE`, fieldErrors·details·traceId null, 본문은 Accept와 무관하게 JSON)으로 응답. `/api` 아닌 경로는 기존(SPA) 유지. 일치 API가 없는 `/api` 경로에 POST·PUT·DELETE를 보내면 정적 리소스 핸들러가 405를 내므로 404 `API_NOT_FOUND`로 바꿈. 변경 파일: main `common/error/`(ErrorCode 19→23, GlobalExceptionHandler, ValidationMessages), test `common/error/`(ErrorCodeTest, GlobalExceptionHandlerTest의 옛 404 테스트 제거, FrameworkErrorHandlingTest 신규 11), `common/support/CommonTestController`(검색 조건 샘플 `/api/test/search` 추가). RV-004-2: 기준표(API_SPEC 2절)와 대조해 보완 — 쿼리 타입 변환 실패는 `page`·`size`만 `VALIDATION_FAILED`, 그 외 필드는 `BAD_REQUEST`(GlobalExceptionHandler `hasNonPagingBindingFailure`, 테스트 1건) |
| TASK-004 | 완료 | dev-backend | `backend/` 미커밋. main: `account/service/`(PasswordPolicy, LoginIdPolicy), `account/dto/`(ValidPassword, ValidLoginId), `account/domain/Account`, `account/repository/AccountRepository`, `common/security/PasswordEncoderConfig`(DelegatingPasswordEncoder), `common/audit/SystemUser`(`#SYSTEM` 상수 1곳, TASK-003 파일). test: `account/service/`(PasswordPolicyTest, LoginIdPolicyTest), `account/dto/AccountConstraintTest`, `account/domain/AccountTest`, `account/repository/AccountRepositoryTest`. 의존성 `spring-security-crypto`(Security 스타터 아님) | 위 TASK-003과 같은 빌드(94/94 통과, 0 실패). TASK-004분: PasswordPolicy 14(7·8·64·65자, 영문만·숫자만, null·빈 값, 비ASCII, 코드포인트 길이), LoginIdPolicy 3, 제약 3, Account 엔티티 6(3.3.1 표 4행 대조), 리포지토리(Testcontainers) 8(저장·조회·Y/N 매핑, `{bcrypt}` 접두어, UNIQUE, count, 전체 잠금 PK 순, login_id 잠금·전체 잠금 시 다른 트랜잭션 대기). JPA `validate`로 `Account` 매핑↔V1 스키마 일치 확인됨. 테스트 입력은 코드·UUID로 생성(비밀번호 형태 상수 없음) | **PL/AA 확인 필요(중요)**: PasswordPolicy를 설계 문언(영문·숫자 포함 8~64자, 그 외 문자 무제한)대로 구현했더니 **한글 등 비ASCII 64자 비밀번호도 정책 통과**하는데, `PasswordEncoder`(BCrypt)가 UTF-8 **72바이트 초과**면 `IllegalArgumentException: password cannot be more than 72 bytes`를 던진다(실제 실행으로 확인: `a1`+`가`×62 → 정책 통과, 인코딩 예외). 그대로 두면 API-18·20·21·초기 admin·복구에서 500 또는 기동 실패 가능. AA 결정 필요(예: UTF-8 72바이트 이하 제한 또는 ASCII 인쇄 가능 문자만 허용). 결정 전까지 정책은 문언대로 두었고 `PasswordPolicy` 한 곳만 고치면 됨. 그 외: 검증 제약 `@ValidPassword`·`@ValidLoginId`는 null·빈 값을 통과시키므로 DTO에 `@NotEmpty`/`@NotBlank(message=REQUIRED)`를 함께 지정해야 사유가 중복되지 않음(아이디 정규화는 요청 record compact constructor에서 `LoginIdPolicy.normalize`). 환경: 이 PC에 이전 구현의 `ccm-postgres` 컨테이너(5432 점유)가 남아 있어 compose의 `ccm-db-1`과 포트 충돌 가능 — 이번 작업(Testcontainers)에는 영향 없어 건드리지 않음. **[2026-12-11 DEC-043 보완, 미커밋]** A-1 해소: `PasswordPolicy`에 허용 문자 검사 추가(ASCII 0x21~0x7E만, 공백·탭·제어문자·한글·이모지 불허, 길이 코드 포인트 8~64, 영문·숫자 각 1자 이상, 정규화 없음). 사유 문구 `ValidationMessages.PASSWORD`를 API_SPEC 2절 문구("영문과 숫자를 포함하여 8~64자로 입력하세요. (영문·숫자·특수문자만 사용할 수 있습니다)")로 교체. 변경 파일: main `account/service/PasswordPolicy`, `common/error/ValidationMessages`; test `account/service/PasswordPolicyTest`(14→24: 경계 0x20·0x21·0x7E·0x7F, 탭·줄바꿈·NUL, 94자 전체, 한글·이모지·전각, 공백 비정규화, 64자 최대값 `{bcrypt}` 인코딩·매칭 성공), `account/dto/AccountConstraintTest`(문구) |
| TASK-005 | 완료 | dev-backend | `backend/` 미커밋. 수정: `build.gradle.kts`(+`spring-boot-starter-security`, 명시 `spring-security-crypto` 제거 — 스타터에 포함), `application.yml`(세션 30m·HttpOnly·SameSite=lax·Secure true), `application-local.yml`(Secure false), `common/error/GlobalExceptionHandler`(+`FieldValidationException` 처리). 신규 main: `common/security/`(SecurityConfig, CsrfCookieFilter, AccountSessionValidationFilter, PasswordChangeRequiredFilter, SecurityErrorResponder, SessionUser, CurrentUser), `common/error/FieldValidationException`, `common/util/RequestPaths`, `account/web/AuthController`, `account/service/AuthService`, `account/dto/`(LoginRequest, PasswordChangeRequest, AuthUserResponse). 신규·수정 test: `account/web/AuthApiTest`(33), `common/security/SessionCookieServerTest`(1, 실제 Tomcat), `common/support/`(TestAuth 신규, CommonWebTestSupport·CommonTestController 수정), `common/logging/RequestLoggingFilterTest`(MDC loginId 기대값) | 2026-12-11, JDK Temurin 25.0.5.1, Docker 실행 중. `./gradlew --no-daemon clean build` **성공**: 전체 **148 통과 / 0 실패**(skip 0, 17개 클래스, `ccm-0.1.0.jar` 생성). A 보완 후 114건, TASK-005분 34건(AuthApiTest 33 + SessionCookieServerTest 1). 검증: 5.1 표 3상태(비로그인·변경 필요·정상) × 정적·로그인·me·로그아웃·password·그 외 `/api/**`·없는 경로, CSRF(헤더 누락·불일치 403 `AUTH_CSRF_INVALID` — 로그인·로그아웃·PUT 포함, 비로그인에서도 CSRF 우선, `me` 401·200 모두 `XSRF-TOKEN` 쿠키 발급, 발급값을 가공 없이 헤더에 사용 시 통과), 로그인(대문자·공백 아이디 정규화, 없는 아이디=틀린 비밀번호 동일 본문, 세션 ID 재발급·기존 세션 무효, 재로그인, 세션 속성 4개만), 세션 검증(계정 삭제·`credential_version` 변경 → 401+세션 무효, 속성 없는 세션 비로그인), API-18(오류 3종·처리 순서·규칙 위반 field `newPassword`·필수 누락·성공 후 N/버전+1/`{bcrypt}`·본인 세션 유지·다른 세션 401·64자 최대), 로그아웃 204·쿠키 만료, 감사 로그 5종 레벨·키와 비밀번호·해시 미출력, MDC `loginId`, 실제 서버에서 세션 만료 30분(1800초)·`JSESSIONID` HttpOnly·SameSite=Lax·Secure·`XSRF-TOKEN` HttpOnly 아님·SameSite=Lax. 비밀정보: 개발 DB 비밀번호 값 `grep -rlF`(`backend/src`, `build.gradle.kts`, `compose.yaml`, `.env.example`, `docs/`, `build/test-results`) 0건, `password = "…"` 리터럴 0건, 테스트 계정·비밀번호는 UUID로 실행 시 생성. 버전: Spring Security 7.2.0 | **지시서·설계서와 다른 점**: ① ARCHITECTURE 3.1의 `JsonLoginFilter/Handler` 대신 지시서대로 `AuthController`+`AuthService`로 구현(동작 동일). ② 세션 검증 필터는 `/api/**`에만 적용하고 `POST /api/auth/login`·`logout`은 제외(오래된 세션 쿠키가 있어도 로그인 가능해야 함). ③ API-18 새 비밀번호 규칙은 `@ValidPassword`가 아니라 서비스에서 현재 비밀번호 확인 뒤 `PasswordPolicy`를 호출(ARCHITECTURE 5.4 처리 순서 보장: 현재 불일치가 규칙 위반보다 먼저). 필수 누락은 DTO `@NotEmpty(message=REQUIRED)`. ④ 로그인·로그아웃 때 CSRF 토큰 쿠키도 재발급(API_SPEC 1.5-3 "재발급할 수 있다"). ⑤ 새 `FieldValidationException`(조건·순서 종속 검증용)과 `common/util/RequestPaths` 추가. **PL/AA 확인 필요**: (1) **A-5**: 문서 근거가 갈려(API_SPEC 6.1 "둘 다 빈 값이면 400" ↔ ARCHITECTURE 5.6·지시서 "빈 값 → 400") 계약 문서인 API_SPEC 6.1 문언대로 구현 — 둘 다 빈 값만 400(`fieldErrors` loginId·password 필수 사유), 한쪽만 비면 401 `AUTH_LOGIN_FAILED`(프론트 목 `auth.ts`와 같은 해석). AA 결정이 "한쪽이라도 빈 값이면 400"이면 `AuthController.login`의 조건 1줄과 테스트 2건만 수정. (2) Spring Security 기본 헤더가 정적 리소스 응답에도 `Cache-Control: no-cache, no-store` 등을 붙일 수 있음(RV-004-3 `index.html` 캐시 확인과 `/assets/*` 캐시 정책에 영향) — 코드 변경 없이 두었고 TASK-018에서 실제 JAR 응답 헤더로 확인·보고 예정. (3) 테스트 기반 변경: `CommonWebTestSupport`의 `mockMvc`는 이제 테스트마다 만든 계정으로 로그인된 세션과 CSRF 쿠키·헤더를 기본으로 보냄(비로그인은 `TestAuth.anonymous()`). TASK-006(초기 admin) 이후 `IntegrationTestSupport`의 초기 admin 비밀번호 주입과 별개이며, TASK-007·009~011 테스트는 이 지원 클래스를 쓰면 됨. (4) 보호 API는 `CurrentUser.loginId()`로 감사 컬럼 값을 얻음(비로그인이면 401). (5) 세션 만료 시 서버 로그(감사)는 남기지 않음(컨테이너 만료는 이벤트 없음, 요청 시 401만). 8.2의 "세션 무효화" 로그는 계정 삭제·인증정보 변경 사유(`SESSION_INVALIDATED`)만 구현 |
| TASK-006 | 완료 | dev-backend | `backend/` 미커밋. 신규 main: `account/service/InitialAdminInitializer`. 수정 test: `IntegrationTestSupport`(`@DynamicPropertySource`로 실행 시 생성한 임의 초기 admin 값 주입). 신규 test: `account/service/InitialAdminInitializerTest`, `account/service/InitialAdminStartupTest`. main 외 설정·빌드 파일 변경 없음 | 2026-12-11, JDK Temurin 25.0.5.1, Docker 실행 중. `./gradlew --no-daemon clean build` **성공**: 전체 **174 통과 / 0 실패**(skip 0, 19개 클래스, 기존 148 + TASK-006분 26). TASK-006분: `InitialAdminInitializerTest` 19(유효 값 저장 컬럼, 미지정 null·빈 값, 규칙 위반 12종 — 7자·65자·영문만·숫자만·공백·앞 공백·탭·줄바꿈·한글·이모지·한글 62자+a1, 계정 있음+값 없음 무동작, 계정 있음+값 남음 WARN 1회·값 미출력, 감사 로그 성공·실패 형식, 환경변수 `CCM_INITIAL_ADMIN_PASSWORD`→속성 매핑), `InitialAdminStartupTest` 7(전용 PostgreSQL 컨테이너로 실제 앱 전체 기동: 0건+미지정 기동 실패, 0건+규칙 위반 2종 기동 실패·로그/예외에 값 없음, 0건+유효 → admin 1건(`pw_change_required=Y`, 버전 0, `created_by`·`updated_by`=`#SYSTEM`, `pw_changed_at` 값, `{bcrypt}` 해시와 `matches` 성공), 계정 있음+값 없음, 계정 있음+값 남음 WARN 1회, admin 삭제 후 재기동 시 재생성 안 함, 생성 후 재기동 시 해시 불변). 비밀정보: 테스트 값은 모두 실행 시 UUID로 생성, `grep -rnE "password\s*=\s*\"[^\"]+\"" backend/src` 결과 리터럴 대입 0건(검출 3건은 UUID 조합·명령행 인자 조립 코드), 로그 캡처에서 값 미검출 | (PL) A-1 해소(DEC-043). **구현**: `SmartInitializingSingleton`(모든 빈 생성 후·웹 서버 기동 전)에서 트랜잭션 1개로 `count()` 후 생성. 속성 `ccm.initial-admin.password`(= 환경변수 `CCM_INITIAL_ADMIN_PASSWORD`). 실패는 `InitialAdminInitializer.InitialAdminException`(메시지에 원인만, 값 없음)으로 컨텍스트 기동 중단 + ERROR 로그 + 감사 WARN(`INITIAL_ADMIN_CREATED actor=#SYSTEM result=FAILED reason=NOT_SET\|POLICY_VIOLATION`), 성공은 감사 WARN `result=SUCCESS`. **지시서와 다른 점**: ① 지시서는 "통합 테스트 기반(TASK-001)에서 값 주입"이라 했고 그대로 `IntegrationTestSupport`에 구현. 이 값은 공유 DB 컨테이너의 첫 컨텍스트가 admin 1건을 만들므로 이후 테스트 DB에는 `admin` 행이 남는다(기존 148건은 영향 없음 확인). ② 환경변수가 빈 문자열이면 "미지정"으로 취급. ③ 복구 기동 모드 분기는 TASK-008 범위라 미구현(주석에 연결 지점 기재). **PL 확인 사항**: 기동 실패 시 Spring Boot가 스택 트레이스 전체를 ERROR로 출력함(원인 메시지·값 없음). 간결한 안내만 원하면 `FailureAnalyzer` 추가 가능(지시 요청) / **(PL) RV-011 승인** — FailureAnalyzer 추가 안 함(현행 유지), 빈 문자열 = 미지정 승인 |
| TASK-007 | 착수가능 | dev-backend | | | (PL) API-19 응답은 `{data:{items}}`(A-4 해소, API_SPEC 7.1). API-20·21 비밀번호 규칙은 `PasswordPolicy`(DEC-043), 처리 순서 종속 검증은 `FieldValidationException`, 감사 컬럼은 `CurrentUser.loginId()`(RV-008 판단). RV-008-1은 DEC-045에 따라 **TASK-020으로 이관**. 공유 테스트 DB에 초기 admin 행이 있음(RV-011-3) — 목록·계정 수·마지막 계정 삭제 테스트는 이를 전제로 작성 |
| TASK-008 | 착수가능 | dev-backend | | | (PL) A-1 해소(DEC-043). 복구 재지정 비밀번호도 같은 `PasswordPolicy` 사용 |
| TASK-009 | 완료 | dev-backend | `backend/` 미커밋. 신규 main(`com.ccm.code`): `domain/`(CodeGroup, CodeDetail, DeleteType, DeleteTypeConverter), `repository/`(CodeGroupRepository, CodeGroupSearchRepository, CodeGroupSearchRepositoryImpl, CodeDetailRepository, GroupSearchCondition, GroupWithDetailCount), `dto/`(GroupSearchRequest, GroupCreateRequest, GroupUpdateRequest, GroupResponse, GroupCreateResponse, GroupDeleteResponse, ValidSortOrder), `service/CodeGroupService`, `web/CodeGroupController`. 신규 test: `code/web/CodeGroupApiTest`. 기존 파일 수정 없음 | 2026-12-11, JDK Temurin 25.0.5.1, Docker 실행 중. `./gradlew --no-daemon clean build` **성공**: 전체 **198 통과 / 0 실패**(skip 0, 20개 클래스, `ccm-0.1.0.jar` 생성). TASK-006 반영 후 174건 + TASK-009분 24건(`CodeGroupApiTest`, Testcontainers + MockMvc): 등록(신규 201·정규화·감사 컬럼, 코드 형식·길이·필수 검증, 이름 공백·탭·줄바꿈만 거부(등록·수정, RV-001-4), 100/101자, 설명·비고 500자, useYn 문자열 검증 VALIDATION_FAILED, 정렬순서 경계·소수·문자열, 중복 409, 삭제 그룹 재등록 복원(덮어쓰기·restored·G만 복원·S 유지·등록정보 유지/수정정보 갱신·같은 시각·메시지 n=0 생략), 동시 등록 201+409), 단건(404), 목록(정렬·형식·detailCount, groupCode·groupName·detailName·useYn 각 조건·조합·빈 조건, `%`·`_`·`\` 이스케이프, 삭제 그룹 미표시, 페이징 경계·범위 밖·잘못된 page/size), 수정(덮어쓰기·groupCode 무시·404), 삭제(G/S 구분·삭제정보·updated_* 불변·다른 그룹 불변·불변식·메시지·404), 삭제→재등록 왕복, 비로그인 401·CSRF 403, 본문 오류 BAD_REQUEST/415. 비밀정보: 해당 없음(비밀값 미사용) | **구현**: 목록은 Criteria API 1쿼리(그룹 + `detailCount` 서브쿼리, ILIKE·ESCAPE `\`·EXISTS) + 건수 쿼리, 삭제·복원은 그룹 `FOR UPDATE` 후 벌크 UPDATE(flush·clear), `now`는 트랜잭션당 1회(마이크로초 절삭), 감사 로그 `GROUP_DELETED`·`GROUP_RESTORED`(수행자·대상·건수). 사용자는 컨트롤러가 `CurrentUser.loginId()`로 얻어 서비스에 전달. **지시서·설계서에 없는 판단(PL 확인)**: ① `sortOrder`는 Jackson이 소수(1.5)를 정수로 잘라 저장하므로 요청 필드를 `BigDecimal`로 받아 `@ValidSortOrder`(0~9999 정수)로 검증 — 소수·범위 밖은 VALIDATION_FAILED, `"abc"`·객체는 BAD_REQUEST. ② 검색어(groupName·detailName)는 앞뒤 공백 제거, 공백뿐이면 조건 없음. ③ 코드 필수 오류는 `@NotEmpty`+형식 정규식(빈 값 허용)으로 "필수" 1건만 출력. ④ `@Size`는 UTF-16 길이 기준이라 이모지 등 보조 문자는 DB(문자 수 기준)보다 엄격함(코드 포인트 기준이 필요하면 지시 요청). ⑤ `strip()`은 NBSP(U+00A0) 등은 제거하지 않아 NBSP만 입력한 이름은 통과(RV-001-4 범위 밖, InputNormalizer 정책 결정 필요 시 AA). ⑥ 감사 로그 키 `via=REREGISTER`는 TASK-011(팝업 복원)에서 `POPUP`으로 구분 예정. A-5~A-7 관련 코드 변경 없음 / **(PL) RV-012 승인** — ①②③⑥ 승인, ④⑤는 AA 결정 대기 A-8·A-9(비차단) |
| TASK-010 | 착수가능 | dev-backend | | | 탭·줄바꿈만 입력한 이름의 거부 테스트 포함(REVIEW.md RV-001-4). (PL, RV-012) TASK-009 부품 재사용: `@ValidSortOrder`(BigDecimal), `InputNormalizer`, `useYn` 문자열 검증, 잠금 조회·`now` 1회·23505만 409 변환. 상세 단건 상태 전이 메서드는 `CodeDetail`에 추가. A-8(길이 단위)·A-9(공백 범위) AA 결정 대기 — 결정 전 TASK-009와 같은 방식 |
| TASK-011 | 대기 | dev-backend | | | (PL) 검색 조건에 문자열이 아닌 필드 추가 시 바인딩 실패 사유 문구 확인(RV-004-2). 팝업 복원 감사 로그는 `via=POPUP`(TASK-009 `REREGISTER`와 구분 — RV-012 ⑥), 그룹 복원은 `CodeGroup.restore`·`restoreCascaded` 재사용 |
| TASK-012 | 완료 | dev-frontend | `frontend/`: **신규** `src/api/`(types.ts, client.ts, auth.ts, queryClient.ts, client.test.ts, queryClient.test.ts), `src/auth/`(AuthContext.tsx, RequireAuth.tsx, RequirePasswordChanged.tsx, guards.test.tsx), `src/components/`(AppHeader, ApiErrorBridge, FeedbackProvider, ConfirmDialog, ErrorDialog, MessageSnackbar, PaginationBar .tsx, AppHeader.test.tsx, common.test.tsx, commonErrorFlow.test.tsx), `src/utils/`(format.ts, validation.ts, pagination.ts, format.test.ts, validation.test.ts), `src/mocks/`(db.ts, errors.ts, session.ts, handlers/auth.ts, auth.test.ts), `src/test/renderApp.tsx`, `tsconfig.node.json` / **수정** `App.tsx`, `App.test.tsx`, `router.tsx`, `main.tsx`, `mocks/handlers/index.ts`, `test/setup.ts`, `tsconfig.json`, `eslint.config.js`, `package.json`(typecheck·build 스크립트), `.gitignore`. 의존성 추가 없음. 미커밋 | 2026-12-11, Node v26.15.0, `npm ci` 후 `npm run typecheck` 성공 / `npm run lint` 성공(비타입 규칙만, DEC-042) / `npm test -- --run` 11 파일, **91 통과 / 0 실패** / `npm run build` 성공(`dist/index.html` + `dist/assets/index-*.js`, 목 코드 미포함 확인) / `prettier --check .` 통과. 비밀값: 비밀번호는 테스트에서 `crypto.randomUUID`·반복 문자열로 생성, `grep -rniE "password\s*[:=]\s*['\"]..." src` 결과는 문구 상수뿐 | **RV-002 조치**: ① `eslint.config.js`에 `no-restricted-syntax`(TSAnyKeyword), `no-warning-comments`(@ts-ignore·@ts-nocheck) 추가, 위반 샘플로 두 규칙 동작 확인 ② `tsconfig.json`(src, `types: ["vite/client"]`)과 `tsconfig.node.json`(vite.config.ts, `types: ["node"]`) 분리, `typecheck`·`build`가 둘 다 실행. src에서 `process` 사용 시 TS2591 오류 확인 ③ `.gitignore`에 `*.local`. **목 로그인 규칙**: 비밀번호 미저장. 목 계정(`admin`=변경 필요, `manager`=일반) 아이디 + 비어 있지 않은 비밀번호 → 성공, 그 외 401 `AUTH_LOGIN_FAILED`. API-18 목은 현재 비밀번호를 모르므로 `AUTH_CURRENT_PASSWORD_MISMATCH`를 재현하지 않음(필요 시 TASK-013이 `server.use`로 덮어씀). **PL/AA 확인 필요**: (1) API_SPEC 7.1 API-19 응답이 `{ "items": ... }`로만 적혀 `data` 포장 여부가 불명확 — 다른 API처럼 `{data:{items}}`로 해석함(types.ts `AccountListResult`) (2) 500·네트워크 오류에서 `traceId`가 없을 때 문구 미정 — "처리 중 오류가 발생했습니다."(추적번호 생략)로 처리 (3) 세션 만료 안내를 "대화상자 확인 후 이동"이 아니라 이동과 동시에 대화상자 표시로 구현 / **사후 보완(2026-12-11, DEC-043·044, TASK-013 단계 A)**: `validatePassword`·`MESSAGES.password`·ErrorCode 4종·API-19 주석 확정 — 상세는 TASK-013 행 |
| TASK-013 | 완료 | dev-frontend | `frontend/`: **신규** `src/pages/LoginPage.test.tsx`, `src/pages/PasswordChangePage.test.tsx`, `src/components/frameworkErrors.test.tsx` / **수정** `src/pages/LoginPage.tsx`(SCR-001), `src/pages/PasswordChangePage.tsx`(SCR-002), `src/App.tsx`, `src/components/ApiErrorBridge.tsx`(RV-006-2 `void` 표기). **[A단계: DEC-043·044 반영, 별도 커밋용]** `src/utils/validation.ts`, `src/utils/validation.test.ts`, `src/api/types.ts`(ErrorCode 4종 추가, API-19 주석 확정), `src/mocks/errors.ts`(오류 표 4종), `src/mocks/auth.test.ts`(비밀번호 사유 문구 상수 사용), `src/components/frameworkErrors.test.tsx`. 의존성 추가 없음. 미커밋 | 2026-12-11, Node v26.15.0. `npm run typecheck` 성공 / `npm run lint` 성공 / `npm test -- --run` 14 파일, **127 통과 / 0 실패**(A단계 후 12 파일 104건, B단계에서 +23) / `npm run build` 성공 / `prettier --check .` 통과. 비밀값: 테스트 비밀번호는 `crypto.randomUUID`로 생성, `grep -rniE "password\s*[:=]\s*['\"]..." src` 결과는 문구 상수와 규칙 위반용 반복 문자열(`a1`×3)뿐 | **A단계**: `validatePassword`를 DEC-043대로 변경(코드 포인트 길이, ASCII 0x21~0x7E, 공백 불가, 정규화 없음, RV-006-4 해소), 문구를 API_SPEC 2절과 일치, "앞뒤 공백 통과" 테스트는 위반 기대로 변경. 4종 프레임워크 오류(404·405·406·415)는 공통 처리 대상이 아니라 화면이 `showApiError`로 message 대화상자 표시. **B단계**: SCR-001(빈 값 문구, Enter 제출, 실패 문구는 입력란 아래 Alert·공통 대화상자 없음, 실패 시 비밀번호 입력란만 비움, 성공 시 `passwordChangeRequired`로 SCR-002/003 분기), SCR-002(입력란 이탈 후부터 즉시 검증, 제출 시 전체 검증, `AUTH_CURRENT_PASSWORD_MISMATCH`→현재 비밀번호 아래, `AUTH_PASSWORD_SAME_AS_CURRENT`·`VALIDATION_FAILED`→새 비밀번호 아래, 성공 시 서버 message 스낵바 후 `/codes`). RV-006-2: `void navigate` 2곳(ApiErrorBridge), `await navigate`(handleLogout), `onLogout={() => void handleLogout()}`. **MSW 목 보강 없음**: 기존 핸들러가 API-15~18(변경 필요 admin 포함)을 이미 재현하며, 비밀번호를 저장하지 않으므로 `AUTH_CURRENT_PASSWORD_MISMATCH`는 테스트에서 `server.use`로 재현. **PL/AA 확인 필요**: (1) A-5(API-15 한쪽만 빈 값)는 AA 결정 대기 — 화면은 SCREEN_DESIGN대로 빈 입력을 먼저 막아 서버를 호출하지 않으며 서버가 400 `VALIDATION_FAILED`를 주면 fieldErrors를 입력란에 표시하도록 처리(계약 외 동작 없음) (2) SCR-002 "현재 비밀번호" 빈 값 문구와 "새 비밀번호 확인" 빈 값 문구가 설계서에 없어 "필수 입력 항목입니다."(공통 필수 문구) 사용 (3) 즉시 검증 시점(입력란 이탈 후, 이후 입력마다 갱신)은 설계서에 구체 시점이 없어 정한 값 (4) 로그인 실패 시 비밀번호 입력란을 비우는 동작은 설계서에 없음(아이디는 유지) (5) 변경 필요가 아닌 로그인 상태에서 `/login`·`/password-change` 직접 접근 시의 이동 규칙은 설계서에 없어 구현하지 않음 (6) SCR-002 헤더 [로그아웃]·`/codes` 직접 접근 되돌림은 기존 TASK-012 구현을 테스트로 재확인 |
| TASK-014 | 완료 | dev-frontend | `frontend/`: **신규** `src/api/groups.ts`(API-01~05), `src/features/codes/`(GroupSearchForm, GroupTable, GroupFormDialog .tsx), `src/components/NoticeDialog.tsx`, `src/mocks/handlers/groups.ts`, `src/mocks/groups.test.ts`, `src/pages/CodeManagementPage.test.tsx` / **수정** `src/pages/CodeManagementPage.tsx`(SCR-003 그룹 영역), `src/api/queryClient.ts`·`queryClient.test.ts`(RV-006-1), `src/mocks/db.ts`(그룹·상세 저장 형태에 삭제 정보 추가, 시드 그룹 3·상세 5), `src/mocks/handlers/index.ts`, `src/utils/validation.ts`(MESSAGES에 useYn·page 문구 추가). 의존성 추가 없음. 미커밋 | 2026-12-11, Node v26.15.0. `npm run typecheck` 성공 / `npm run lint` 성공(비타입 규칙만) / `npm test -- --run` 16 파일, **177 통과 / 0 실패**(2회 연속 실행; 직전 127건 대비 +50건 = 목 계약 `groups.test.ts` + 화면 `CodeManagementPage.test.tsx` 28 + queryClient 변경분) / `npm run build` 성공(`dist`에 MSW 코드 없음) / `prettier --check .` 통과. 비밀값: 이 TASK 범위에 비밀번호 사용 없음 | **RV-006-1 조치**: 쿼리 기본 `retry`를 항상 false로 변경(5xx·네트워크 오류도 재시도 안 함) — 공통 처리가 시도마다 호출돼 대화상자가 중복되던 원인 제거. `CodeManagementPage.test.tsx`에 "목록 조회 500 → 대화상자 1건, 1.4초 대기 후에도 요청 1회·대화상자 재오픈 없음" 추가, `queryClient.test.ts` 갱신. **상세 영역은 자리만**: 선택 시 제목 "상세코드 - {코드} {이름}", 미선택 시 "그룹코드를 선택하세요."; [삭제 코드 관리]는 비활성 버튼(TASK-016). 마지막 [조회]한 조건은 페이지 상태 `conditions.detailName`에 보관(TASK-015 강조용). **목**: API-01~05를 API_SPEC 3절대로 재현(검색 AND·부분일치·대소문자·%_ 문자 그대로·상세코드명 검색·정렬·페이징 검증·detailCount·재등록 복원(등록정보 유지, G 하위만 복원, message n=0 생략)·연쇄 삭제·오류 코드). **지시서·설계서에 없어 임의 처리한 부분(PL/AA 확인 필요)**: (1) 삭제 확인에서 하위 상세가 0건이면 "하위 상세코드 n건도 함께 삭제됩니다." 문장만 생략(설계서 문구는 n건 전제). (2) detailCount·상세코드명 검색의 "사용 중"을 **삭제되지 않은 상세 전체(미사용 Y/N 모두)**로 해석(설계서 7.2 예시 USER_STATUS 5건과 7.3 미사용 표시 기준) — API_SPEC 3절 표현 "사용 중(삭제 제외)"이 모호하므로 AA 확인 요청. (3) 페이지·크기 변경 시 선택은 유지(조회·삭제 때만 해제), 마지막 페이지 마지막 행 삭제 시 이전 페이지로 이동. (4) 수정 모달 열기 실패(404)·저장 시 404는 서버 message 대화상자 후 모달 닫고 선택 해제·재조회(5xx는 공통 안내만 하고 모달만 닫음). (5) 복원 안내 대화상자 제목 "복원 안내"와 신규 `NoticeDialog`(확인 버튼만) 추가, 삭제 확인 제목 "그룹코드 삭제". (6) 정렬순서 입력란은 비우면 null 전송(서버가 0 처리, AQ-15). (7) 목 시각은 `+09:00` 오프셋 ISO 문자열. (8) 목 `useYn` 필수 누락은 "필수 입력 항목입니다."로 처리(계약에 누락 문구 없음). 실행 방법 변경 없음(`npm run dev:mock`에서 시드 그룹 3건 확인 가능) / **(PL) RV-013 조건부 승인** — 재시도 없음·(3)~(8) 승인, (1)(2) AA 명확화로 해소. RV-013-1은 TASK-015에서 조치 |
| TASK-015 | 착수가능 | dev-frontend | | | (PL) 즉시 검증 시점 TASK-013과 동일(RV-010). **RV-013-1**(목 재등록 복원 시 복원 상세의 `updatedBy`·`updatedAt` 갱신 + `groups.test.ts` 1건) 조치 포함. 쿼리 재시도 없음(RV-013 판단), 삭제 확인 제목은 "상세코드 삭제" 형식(TASK-014와 같게) |
| TASK-016 | 착수가능 | dev-frontend | | | (PL) 복원 결과 안내는 `NoticeDialog` 재사용 가능(RV-013) |
| TASK-017 | 착수가능 | dev-frontend | | | (PL) API-19 응답은 `{data:{items}}`(A-4 해소 — 현재 `AccountListResult` 그대로). 비밀번호 검증은 DEC-043 반영된 `validatePassword` 사용(A-1 해소, RV-009). 즉시 검증 시점·빈 값 문구는 TASK-013과 동일(RV-010) |
| TASK-018 | 착수가능 | dev-backend | | | (PL) RV-004-1(SPA 리졸버 위치 검사) 조치 포함, RV-004-3(index.html 캐시 헤더) 확인 보고. **DEC-047(A-7 해소) 구현**: `/assets/**`만 `Cache-Control: max-age=31536000, immutable`(Spring Security 기본 캐시 헤더를 이 경로에 한해 덮어씀 — 방식은 개발자 판단, ARCHITECTURE 1절 캐시 정책 표), `index.html`·`/`·SPA 경로·해시 없는 루트 파일·`/api/**`는 기본(no-cache, no-store) 유지. 헤더 자동 테스트(`/assets/x.js` 장기 캐시, `/`·`/codes`·`/index.html`·`/api/auth/me` 캐시 금지, `Pragma`·`Expires`가 `/assets/**`에 남지 않는지) + JAR 기동 실측(`/`·`/codes`·`/index.html`·`/assets/*`·`/api/**`의 `Cache-Control`·`Pragma`·`Expires`)을 결과 보고에 기록 |
| TASK-019 | 대기 | dev-frontend | | | (PL) A-6 해소(DEC-046) — 라우트 가드 반영은 TASK-022(선행). 착수 전 TASK-020~022 완료 확인. 점검표에 API-15 빈 값 판정(DEC-045)·화면 이동 규칙(DEC-046)·`/assets/**` 캐시 헤더(DEC-047) 포함. RV-012-2(숫자 문자열 `sortOrder` 서버 허용·목 거부) 차이는 기록만 |
| TASK-020 | 착수가능 | dev-backend | | | (PL) DEC-045(A-5 해소). API_SPEC 6.1 빈 값 판정 표대로 `AuthController.login` 조건 변경: 아이디(누락·null·정규화 후 빈 값) 또는 비밀번호(누락·null·`""`만) 중 하나라도 빈 값이면 계정 조회 전 400 `VALIDATION_FAILED`, `fieldErrors`는 빈 필드만(사유 "필수 입력 항목입니다."), 둘 다 비면 2건. `AuthApiTest`: 기존 "한쪽만 빈 값 → 401" 테스트를 400 기대로 변경 + **RV-008-1 흡수**(필드 누락·`null` 각각 → 400, 500 아님) + 공백뿐 비밀번호(`" "`) → 401 `AUTH_LOGIN_FAILED` + 공백뿐 아이디 → 400 + 없는 아이디·있는 아이디에서 같은 400 본문 + 타입 불일치(`"loginId": 123`) → 400 `BAD_REQUEST`. 빈 값 400에서 로그인 실패 감사 로그(WARN)를 남길지는 설계에 없으므로 TASK-005의 "둘 다 빈 값 400" 처리와 같게 두고 결과 보고에 어느 쪽인지 명시 |
| TASK-021 | 착수가능 | dev-frontend | | | (PL) DEC-045. `mocks/handlers/auth.ts` 로그인 목을 API_SPEC 6.1 판정 표대로 변경(하나라도 빈 값 → 400 `VALIDATION_FAILED`, 빈 필드만 `fieldErrors`, 비밀번호는 `""`·null·누락만 빈 값 — 공백뿐은 401). `mocks/auth.test.ts`에 한쪽 빈 값·둘 다 빈 값·누락·null·공백뿐 비밀번호 케이스. 화면(SCR-001) 동작 변화 없음 — 기존 LoginPage 테스트 통과 확인(SCREEN_DESIGN 5절: 공백만 입력한 비밀번호는 서버로 보냄과 일치하는지 확인) |
| TASK-022 | 착수가능 | dev-frontend | | | (PL) DEC-046(A-6 해소). SCREEN_DESIGN **4절 "주소 직접 접근 시 이동 규칙" 표 8행 전부** 라우트 가드에 반영 — 신규 2규칙: 로그인 상태 `/login` → 변경 필요면 `/password-change`, 아니면 `/codes` / 변경 불필요 상태 `/password-change` → `/codes`. 안내 문구 없음, `replace` 이동(뒤로 가기 반복 이동 방지), API-17 확인 완료 후 판정(로딩 중 이동 보류). 테스트: 표 8행 각각 + 로그인 성공 직후 이동(SCR-001→002/003)·변경 성공 후 `/codes` 이동이 새 규칙과 충돌하지 않는지 + 뒤로 가기 시 반복 이동 없음. **TASK-019 착수 전 완료** |

---

## 7. 추적표 (REQ → TASK)
| REQ-ID | 백엔드 TASK | 프론트 TASK | 비고 |
|---|---|---|---|
| REQ-001-1 | TASK-009 | TASK-014 | 재등록 복원 |
| REQ-001-2 | TASK-010 | TASK-015 | |
| REQ-002-1 | TASK-009 | TASK-014 | |
| REQ-002-2 | TASK-010 | TASK-015 | |
| REQ-003-1 | TASK-009 | TASK-014 | |
| REQ-003-2 | TASK-010 | TASK-015 | |
| REQ-004-1 | TASK-009 | TASK-014 | 연쇄 삭제 |
| REQ-004-2 | TASK-010 | TASK-015 | |
| REQ-005 | TASK-001, TASK-018 | - | PostgreSQL·Flyway, 단일 배포본, `/assets/**` 캐시 헤더(DEC-047) |
| REQ-006 | TASK-009, TASK-010 | TASK-014, TASK-015 | |
| REQ-007 | TASK-003(페이징·LIKE), TASK-009 | TASK-014, TASK-015(강조) | |
| REQ-008 | TASK-003, TASK-005(`CurrentUser`), TASK-009~011 | TASK-012(표시 유틸), TASK-014~017 | |
| REQ-011 | TASK-004, TASK-006, TASK-007 | TASK-017 | |
| REQ-012 | TASK-004, TASK-005, TASK-006, TASK-020 | TASK-012, TASK-013, TASK-021, TASK-022 | DEC-045(빈 값 400), DEC-046(이동 규칙) |
| REQ-013 | TASK-011 | TASK-016 | |
| REQ-014 | TASK-004, TASK-008 | 없음(백엔드 전용) | |
| (공통) | - | TASK-019 | 계약 정합 |

## 변경 이력
| 일자 | 내용 | 작성 |
|---|---|---|
| 2026-12-10 | 최초 작성: TASK-001~019 정의, 선후 관계, 공통 완료 기준, 착수 전제 E-1~E-3 | PL |
| 2026-12-10 | 리뷰 반영(REVIEW.md RV-001·002): TASK-002 완료, TASK-012 착수가능, TASK-001 보류 유지(DDL 결함 PM 결정 대기). 5.1절 환경 확인 결과 추가 | PL |
| 2026-12-10 | 재리뷰 반영(RV-003): TASK-001 완료, TASK-003·004 착수가능. 4절에 DEC-041 예외 종료·DEC-042 lint 범위·V1 수정 금지 명시, 5절 착수 전제를 현재 PC 기준(해소)으로 정리, TASK-009·010에 RV-001-4 확인 사항 기재 | PL |
| 2026-12-11 | 리뷰 반영(RV-004~006): TASK-003·004·012 **완료(조건부 승인)**. 후속 착수가능: TASK-005·006·008·018(백엔드), TASK-013·014·017(프론트). TASK-005~008 승인 조건(A-1 AA 결정 반영), TASK-013·014·018에 리뷰 지적 조치 사항 기재 | PL |
| 2026-12-11 | 리뷰 반영(RV-007~010): TASK-003·004·012 사후 보완(DEC-043·044, RV-004-2) 승인, TASK-005·013 **완료(조건부 승인)**. 선행 완료로 TASK-007·009 착수가능. A-1~A-4 해소에 따라 TASK-006~008·017 비고 갱신, RV-008-1(TASK-007)·A-7(TASK-018)·A-6(TASK-019)·즉시 검증 시점(TASK-014·015·017) 기재 | PL |
| 2026-12-11 | 리뷰 반영(RV-011~013): TASK-006·009 **완료(승인)**, TASK-014 **완료(조건부 승인)**. 선행 완료로 TASK-010·015·016 착수가능. DEC-045~047(A-5~A-7 해소) 후속 배정: **TASK-020**(dev-backend, API-15 빈 값 400·RV-008-1 흡수), **TASK-021**(dev-frontend, MSW 로그인 목), **TASK-022**(dev-frontend, 라우트 가드 이동 규칙 — TASK-019 선행), TASK-018 범위에 `/assets/**` 캐시 헤더 구현·실측 추가(공수 1.0→1.25). TASK-019 선행에 TASK-020~022 추가. RV-008-1을 TASK-007에서 TASK-020으로 이관, RV-013-1(TASK-015)·RV-011-3(TASK-007)·RV-012 ⑥(TASK-011) 기재. 공수 합계 37.0 → 38.75 | PL |
