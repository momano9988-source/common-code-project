# 인수인계·현황 공유 (HANDOVER)

| 항목 | 내용 |
|---|---|
| 작성 | 사업관리, 2026-12-11 (PM 지시: 다른 PC에서 내려받아 이어서 작업할 수 있도록 현황 공유) |
| 저장소 | https://github.com/momano9988-source/common-code-project (브랜치 `master`) |
| 기준 | `docs/tasks/TASKS.md`·`docs/tasks/REVIEW.md`(RV-001~019), `docs/management/ISSUES.md`·`WBS.md`·`DECISION_LOG.md`(DEC-001~047), `docs/architecture/TECH_STACK.md` |
| 읽는 순서(권장) | `CLAUDE.md` → 이 문서 → `docs/tasks/TASKS.md` → `docs/management/ISSUES.md` → 필요 시 `docs/tasks/REVIEW.md`·설계서 |

- 이 문서는 현황 요약이다. 상태의 단일 기준은 각 원본 문서(TASK 상태 = TASKS.md, 이슈 = ISSUES.md, 결정 = DECISION_LOG.md)이며, 이 문서와 다르면 원본을 따른다.
- 비밀 값(비밀번호 등)은 이 문서에 적지 않는다. 환경변수 **이름**과 채우는 방법만 적는다(DEC-028, TECH_STACK 8.1).

---

## 1. 현재 단계와 진척

| WBS 단계 | 상태 |
|---|---|
| 1. 착수 | 진행(PM) |
| 2. 분석 | 완료 — 기준선 v1.0 승인(DEC-032), 현재 기준선 **v1.1**(CR-001·CR-002, DEC-039) |
| 3. 설계 | 완료 — 설계서 5종 승인본(DEC-033~039), 이후 DEC-043~047 반영 |
| 4. 환경구성 | 완료 — TASK-001·002 |
| **5. 개발** | **진행** — 아래 표 |
| 6. 테스트(QC) | 대기 — TASK-019 이후. 테스트 계획 전 Q17(인수 기준 관리 방식) PM 결정 필요 |
| 7. 완료 | 대기 |

### 1.1 TASK 현황 (TASKS.md 기준, 2026-12-11)

| 구분 | 건수 | TASK (담당) |
|---|---|---|
| 완료 | 16 | 개발자1: TASK-001·003·004·005·006·007·009·010·020 / 개발자2: TASK-002·012·013·014·015·021·022 |
| 리뷰요청·수정요청 | 0 | - |
| 착수가능 | 5 | 개발자1: TASK-008·011·018 / 개발자2: TASK-016·017 |
| 대기 | 1 | TASK-019(통합, 개발자2 + 개발자1 지원) — 선행 TASK-011·016·017·018 미완료 |
| 합계 | 22 | |

- 최근 완료분(이번 차수, RV-011~019): TASK-006·009·014(RV-011~013), TASK-020·010·007·021·022·015(RV-014~019). 모두 커밋됨(`[TASK-xxx]` 커밋 + `[RV-014~019]` 리뷰 반영 커밋).
- 조건부 승인 후속: RV-016-1(TASK-007 `@DisplayName` REQ-ID 누락)은 커밋 `[TASK-007] ... RV-016-1 조치`에 포함되었다고 커밋 메시지에 표기됨. REVIEW.md 기준 PL 확인 시점은 "TASK-007 커밋 전, 늦어도 TASK-008 리뷰 시"이다.
- 공수(TASKS.md 2.6절, 인일 추정치. 리뷰 수정·결함 조치·OP-1 제외): 합계 38.75 중 완료 TASK 공수 27.5(약 71%). 개발자1 21.25 중 16.0 완료(잔여 5.25), 개발자2 17.5 중 11.5 완료(잔여 6.0). 일정(종료 목표일, Q16)이 없어 일정 대비 진척률·지연은 산정하지 않는다(RSK-001).

### 1.2 최근 테스트 기준 (REVIEW.md RV-014~019 PL 재실행)
| 구분 | 결과 |
|---|---|
| 백엔드 `./gradlew --no-daemon clean build` | **238 통과 / 0 실패 / skip 0**(22개 클래스), `ccm-0.1.0.jar` 생성 |
| 프론트 `npm test -- --run` 등 | **19 파일 247 통과 / 0 실패**(무부하 3회), typecheck·lint·build 성공 |
| 주의 | 백엔드 빌드 등 다른 무거운 작업과 동시에 돌리면 프론트 테스트에 간헐적 `TestTimeoutError`(5초)가 난다(RV-018-1, 조치 불필요 판정). 결과 보고 수치는 무부하 실행으로 기록한다 |

---

## 2. 다음에 할 일 (PM 중단으로 아직 시작하지 않음)

| 순서 | 담당 | TASK | 내용 | 비고 |
|---|---|---|---|---|
| 1 | 개발자1 | **TASK-011** | 삭제 코드 조회·일괄 복원 API(API-11~14, 전체 성공/전체 취소) | REQ-013. AA 통보: ARCHITECTURE 6.4 상세 복원 시 그룹 확인 잠금 여부(교착 방지) |
| 2 | 개발자1 | **TASK-018** | 단일 배포본(JAR) 빌드(프론트 빌드 결과 포함, SPA 라우팅 확인) + **DEC-047 `/assets/**` 캐시 헤더** + JAR 기동 실측 | 리뷰 시 함께 확인: **RV-004-1**(SPA 리졸버 위치 검사 이중 방어), **RV-004-3**(index.html·`/assets/*` 응답 헤더 실측 보고) |
| 3 | 개발자1 | **TASK-008** | 비밀번호 복구 기동 모드(REQ-014, 백엔드 전용) | REQ-014 우선순위 미확정(ISS-010). 리뷰 시 RV-016-1 확인, RV-016-3(72바이트 비교 공통화) 권고 |
| 1 | 개발자2 | **TASK-016** | 삭제 코드 조회·복원 팝업(SCR-004, API-11~14 — MSW 목 기준) | |
| 2 | 개발자2 | **TASK-017** | 계정 관리 화면(SCR-005, P1·P2, API-19~22) | |
| 이후 | 개발자2(개발자1 지원) | **TASK-019** | 실 백엔드 연동 점검(MSW 해제, Vite 프록시), 계약 불일치 보고 | 선행: TASK-011·016·017·018 완료. 점검표에 A-10·A-11 차이 기록 대상 |
| 이후 | QC | - | 테스트 계획·케이스 작성·수행, 결함 등록(`docs/qa/`) | 테스트 계획 전 Q17 PM 결정 필요(ISS-002) |

- 개발자1의 권장 순서(TASKS.md 3.1): 011 → 007(완료) → 008. TASK-018은 착수가능 상태로 남아 있다. 위 표 순서는 PM 지시 순서이며, 실제 착수 순서는 PM/PL 지시에 따른다.

---

## 3. PM 결정 대기 (ISSUES.md 기준)

| 이슈 | 결정 필요 내용 | 차단 여부 |
|---|---|---|
| ISS-014 ⑤ | DEC-046(로그인 상태 화면 이동 규칙)을 CR로 관리할지(사업관리 판단: 구체화, CR 아님), DEC-047이 AQ-04(캐시 미적용) 변경이 아니라는 해석에 이의 여부 | 비차단 |
| ISS-013 ⑤ | DEC-043(비밀번호 허용 문자 ASCII 0x21~0x7E)을 CR로 관리할지(사업관리 판단: 구체화, CR 아님) | 비차단 |
| ISS-010 | REQ-014 **우선순위**(PMO 권고 "중"(안)), DEC-023 "비밀번호 초기화 미채택"과 복구 기동 옵션을 별개로 본 해석 이의 여부 | 비차단(TASK-008 배정 순서에 영향) |
| ISS-011 | **Q56** 운영 로그 보존 기간(결정 전 기본값 1년), **Q57~Q59** AA 해석 확인(REQ-014 범위, 코드명 검색 대소문자, 아이디 소문자 저장) | 비차단 |
| ISS-002 | **Q16** 종료 목표일·단계별 일정(RSK-001), **Q17** 인수 기준 관리 방식 | Q17은 QC 테스트 계획 전 필요 |
| ISS-016 | **OP-1 설치·운영 안내서 작성 주체**(TASK 미생성) | 비차단(릴리스 전 필요) |
| ISS-015 중 A-11 | 코드값 정렬 기준을 컬럼 `COLLATE` 변경으로 정할 경우 **스키마 변경 → PM 승인** | AA 결정 후 해당 시 |

## 4. AA 결정 대기 (비차단, REVIEW.md — ISS-015)

| ID | 내용 | 출처 RV |
|---|---|---|
| A-8 | 코드명·설명·비고 "n자"의 **길이 단위**(서버 `@Size`·화면 `length` = UTF-16, DB `VARCHAR(n)` = 코드 포인트) | RV-012(TASK-009), RV-015(TASK-010 계속) |
| A-9 | 문자열 정규화의 **공백 범위**(서버 `strip()`은 NBSP 미제거, 화면 `trim()`은 제거, DB `btrim`은 0x20만) | RV-012(TASK-009), RV-015(TASK-010 계속) |
| A-10 | 본문 필드 **JSON 타입 불일치 → `BAD_REQUEST` 적용 범위**(서버는 숫자↔문자열 자동 변환 허용, 로그인 API-15만 엄격, MSW 목은 모두 `BAD_REQUEST`) | RV-014(TASK-020), RV-019(TASK-015) |
| A-11 | **코드값 정렬 기준**(DB 로캘 `en_US.utf8` / 목 `localeCompare` / 바이트 순 결과가 서로 다름). 쿼리 `COLLATE` 지정 또는 컬럼 정의 변경 — **컬럼 변경은 스키마 변경이라 PM 승인 필요** | RV-015(TASK-010), RV-019(TASK-015) |

---

## 5. 작업 방식 요약 (CLAUDE.md)

- **역할**: PM(사람, 최종 결정) / 메인 세션(Claude)은 오케스트레이터만 — 직접 설계·코딩하지 않음 / 사업관리·AA·PL·개발자1(백엔드)·개발자2(프론트)·QC는 `.claude/agents/`의 에이전트.
- **개발자 에이전트 모델**: `claude-sonnet-5-5`(커밋 `[CONFIG] 개발자 에이전트 모델을 Sonnet 5.5로 변경`).
- **흐름**: PM 지시 → 사업관리 REQ 등록 → PM 승인 → AA 설계 → PM 승인 → PL TASK 분해 → 개발자 구현·단위테스트 → **PL 리뷰** → **PM 커밋 승인** → **PM 푸시 승인** → QC → 사업관리 진척·이슈 갱신·PM 보고.
- **PM 승인 필수**: 요구사항 등록·변경·삭제, 기술 스택·아키텍처, DB 스키마 확정·변경, 단계 게이트·릴리스. 에이전트가 판단이 필요하면 임의 결정하지 않고 "PM 확인 필요"로 보고.
- **인수인계는 `docs/` 산출물로만** 한다(에이전트는 서로의 대화를 보지 못함). 자기 소유 경로만 수정(아래 7절).
- **커밋**: 메시지 `[TASK-xxx] 요약`, **한 커밋 = 한 TASK**(TECH_STACK 8.1). 리뷰 결과·문서 반영은 `[RV-xxx~yyy]`, 결정 반영은 `[DEC-xxx]` 형식으로 커밋해 왔다. PL이 REVIEW.md에 커밋 계획(파일 목록·순서)을 적는다.
- **추적 ID**: `REQ-xxx`, `TASK-xxx`, `TC-xxx`, `DEF-xxx`, `DEC-xxx`, 리뷰 `RV-xxx`, 이슈 `ISS-xxx`/`RSK-xxx`.
- **완료 기준**: TASKS.md 4절(설계 준수, 테스트 실행 결과 기록, 비밀정보 금지, 범위 준수). 테스트 없이 완료 보고하지 않는다. 적용된 Flyway 스크립트는 수정하지 않는다(새 버전 추가, 스키마 변경은 PM 승인).

---

## 6. 다른 PC 개발 환경 준비

버전 기준은 `docs/architecture/TECH_STACK.md`(2·5·6절, 9.1절 확인 결과). TASKS.md 5절 E-1~E-3을 새 PC에서 다시 확인한다. 소프트웨어 설치·기동은 개발 PC 관리 사항이므로 PM 확인 후 진행한다(TASKS.md 5절).

### 6.1 필요 소프트웨어
| 항목 | 기준 | 주의 |
|---|---|---|
| JDK | **Eclipse Temurin 25**(이 PC 확인 값 25.0.5.1+2). 설치 경로 예: `C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot` | 셸 PATH에 구버전(Java 11)이 남아 있을 수 있다. **`JAVA_HOME`을 JDK 25 경로로 명시**하고 `java -version`으로 확인 |
| Node.js | **Node.js 26 LTS**(26.15.0, npm 11.21.3). 경로 `C:\Program Files\nodejs` | 구버전 Node 22가 PATH 앞쪽에 남을 수 있다. `node -v`로 v26 확인(`package.json` engines `>=26`) |
| Docker | **Docker Desktop**(데몬 실행 상태) | 개발 DB(`backend/compose.yaml`, `postgres:18.7`)와 백엔드 통합 테스트(Testcontainers)가 모두 Docker를 사용한다. **Docker가 꺼져 있으면 백엔드 빌드(테스트) 실패** |
| Git | - | 줄바꿈은 `.gitattributes`로 LF 고정(TECH_STACK 8.1) |

### 6.2 내려받은 뒤 1회 준비
1. `git clone https://github.com/momano9988-source/common-code-project` (브랜치 `master`).
2. **`backend/.env`는 git에 포함되지 않는다**(`.gitignore`). `backend/.env.example`을 `backend/.env`로 복사한 뒤 값을 직접 채운다.
   - `CCM_DEV_DB_PASSWORD` — 개발 DB 비밀번호. 새 PC에서 임의로 정해 넣는다(개발 DB를 새로 만들므로 이전 PC 값과 같을 필요 없음). 값은 문서·커밋에 남기지 않는다.
3. 개발 DB 기동(`backend/`에서): `docker compose up -d` → 볼륨 `ccm-db-data`에 영구 저장. 첫 기동 때 정한 비밀번호가 볼륨에 고정되므로, 나중에 `.env` 값을 바꾸면 볼륨을 다시 만들어야 한다.
4. 프론트 의존성(`frontend/`에서): `npm ci`.

### 6.3 백엔드 실행 시 환경변수 (이름만, 값은 기재 금지 — ARCHITECTURE 10.1)
| 이름 | 용도 | 비고 |
|---|---|---|
| `SPRING_DATASOURCE_PASSWORD` | 앱의 DB 비밀번호 | 개발 PC에서는 `CCM_DEV_DB_PASSWORD`와 같은 값. URL·사용자명은 `local` 프로파일(`application-local.yml`)에 있음 |
| `CCM_INITIAL_ADMIN_PASSWORD` | 초기 admin 비밀번호(계정이 0개일 때 최초 기동 1회) | 새 개발 DB는 계정이 없으므로 처음 앱을 띄울 때 필요. 규칙: 영문·숫자 포함 8~64자, ASCII 0x21~0x7E만, 공백 불가(DEC-022·043). 기동 후 제거. 값은 셸 세션에서만 지정하고 문서·이력에 남기지 않는다 |
| `CCM_RECOVERY_PASSWORD` | 복구 기동 모드(REQ-014, TASK-008 구현 대상) | 복구 실행 1회에만 |

- 실행 예(TASK-001 결과 보고, `backend/`, Git Bash): `./gradlew bootJar` → `.env`를 셸에 읽어 들인 뒤 `SPRING_DATASOURCE_PASSWORD`에 `CCM_DEV_DB_PASSWORD` 값을 넘겨 `java -jar build/libs/ccm-0.1.0.jar --spring.profiles.active=local`.
- 테스트(Testcontainers)는 실행 시 임의 비밀번호를 생성하므로 위 환경변수가 필요 없다(Docker만 필요).

### 6.4 빌드·테스트 명령
| 구분 | 위치 | 명령 |
|---|---|---|
| 백엔드 빌드+테스트 | `backend/` | `./gradlew --no-daemon clean build` (PowerShell은 `.\gradlew.bat --no-daemon clean build`) — Docker 실행 필요, 기준 238건 통과 |
| 프론트 의존성 | `frontend/` | `npm ci` |
| 프론트 타입 검사 | `frontend/` | `npm run typecheck` |
| 프론트 lint | `frontend/` | `npm run lint` (비타입 규칙만 — DEC-042) |
| 프론트 테스트 | `frontend/` | `npm test -- --run` — 기준 19 파일 247건 통과. 다른 무거운 작업과 동시 실행 시 간헐 시간 초과(RV-018-1) |
| 프론트 빌드 | `frontend/` | `npm run build` (typecheck 포함, 출력 `frontend/dist`) |
| 프론트 개발 서버 | `frontend/` | `npm run dev`(`/api` → `http://localhost:8080` 프록시, 실 백엔드 필요) / `npm run dev:mock`(MSW 목, 백엔드 불필요) |
| 프론트 서식 | `frontend/` | `npm run format`(Prettier 쓰기). 리뷰에서는 `prettier --check`로 확인 |

`package.json` 실제 스크립트: `dev`, `dev:mock`, `build`, `typecheck`, `lint`, `format`, `test`.

### 6.5 참고
- 이 PC에는 **푸시하지 않은 로컬 백업 브랜치 `backup/local-task-001-002`**(TASK-001·002 원격 반영 전 미커밋 작업 보관)가 있다. PM이 그대로 두기로 했으며 **다른 PC에는 없다**. 작업에 필요하지 않다.
- 수정 전 V1 스크립트를 적용한 개발 DB 볼륨이 남아 있는 PC에서는 Flyway 체크섬 불일치가 난다(ISS-012). 새 PC는 해당 없음. 발생 시 개발 DB 볼륨을 삭제 후 재생성한다(업무 데이터 없음 전제, PM 확인).
- Claude Code 개인 설정 `.claude/settings.local.json`은 공유하지 않는다(`.gitignore`). 새 PC에서 권한 설정을 다시 해야 할 수 있다.

---

## 7. 주요 문서 위치 (CLAUDE.md 6절 소유권)

| 경로 | 소유(작성) | 내용 |
|---|---|---|
| `CLAUDE.md` | PM | 프로젝트 규칙·역할·흐름 |
| `.claude/agents/` | PM | 에이전트 정의(pmo·aa·pl·dev-backend·dev-frontend·qc) |
| `docs/requirements/` | 사업관리 | `REQUIREMENTS.md`(요구사항 관리대장, 기준선 v1.1, 확인 필요 질문 Q), `REQUIREMENTS_REVIEW.md`(초기 검토) |
| `docs/management/` | 사업관리 | `WBS.md`(단계·진척), `ISSUES.md`(이슈·리스크), `DECISION_LOG.md`(PM 결정 DEC-001~047, AA 반영 요청), `HANDOVER.md`(이 문서) |
| `docs/architecture/` | AA | `TECH_STACK.md`(버전·코딩 규칙 단일 기준), `ARCHITECTURE.md`(구조·보안·운영 절차), `DB_DESIGN.md`(ERD·DDL), `API_SPEC.md`(API 계약), `SCREEN_DESIGN.md`(화면) |
| `docs/tasks/` | PL | `TASKS.md`(TASK 목록·상태·결과 보고), `WORK_ORDER_BE.md`·`WORK_ORDER_FE.md`(작업 지시서), `REVIEW.md`(코드 리뷰 RV-xxx, AA 결정 대기 A-x, 커밋 계획) |
| `docs/qa/` | QC | 테스트 계획·케이스·결과, 결함 목록(아직 없음) |
| `backend/` | 개발자1 | Spring Boot 4.2 / Java 25 / Gradle Kotlin DSL / Flyway / PostgreSQL 18 |
| `frontend/` | 개발자2 | React 19.3 / Vite 8 / TypeScript 7.0 / MUI v9 / TanStack Query / Vitest·MSW |

---

## 변경 이력
| 일자 | 내용 | 작성 |
|---|---|---|
| 2026-12-11 | 신규 작성(PM 지시: 다른 PC 이어서 작업용 현황 공유) | 사업관리 |
