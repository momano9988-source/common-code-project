# 코드 리뷰 결과 (REVIEW)

| 항목 | 내용 |
|---|---|
| 작성 | PL |
| 대상 | `docs/tasks/TASKS.md`에서 상태가 "리뷰요청"인 TASK(및 개발자가 확인을 요청한 "보류" TASK) |
| 판정 | **승인** / **수정요청** / **보류**(개발자 수정 사항이 아닌 PM·AA 결정 대기로 승인 불가) |

## 확인 기준
1. 설계서·API 명세 준수(ARCHITECTURE, DB_DESIGN, API_SPEC, SCREEN_DESIGN 승인본)
2. 코딩 규칙(CLAUDE.md 7절, TECH_STACK 8절), 작업 지시서(WORK_ORDER_BE/FE) 부록의 리뷰 확인 항목
3. 테스트 존재 및 통과 — PL이 빌드·테스트를 직접 실행한 결과를 근거로 판정
4. 비밀번호·해시·비밀정보 값 부재(DEC-028)

## 리뷰 이력
| 리뷰 ID | 일자 | TASK-ID | 판정 | 실행 근거(명령 / 결과) | 지적 사항 | 조치 확인 |
|---|---|---|---|---|---|---|
| RV-001 | 2026-12-10 | TASK-001 | **보류** | `./gradlew --no-daemon clean build` 실패 — 8건 중 7 통과 / 1 실패 / skip 0 | RV-001-1(높음, 설계 결함), RV-001-2(낮음), RV-001-3~4(참고) | RV-003에서 확인 |
| RV-002 | 2026-12-10 | TASK-002 | **승인** | typecheck·lint·build 성공, `npm test -- --run` 7 통과 / 0 실패 | RV-002-1~3(낮음, 후속 TASK-012에서 조치) | TASK-012 리뷰 시 확인 |
| RV-003 | 2026-12-10 | TASK-001 (재리뷰) | **승인** | `./gradlew --no-daemon clean build` 성공 — 11 통과 / 0 실패 / skip 0 | 신규 지적 없음 | RV-001-1·2 해소. RV-001-3은 커밋 시, RV-001-4는 TASK-009·010 리뷰 시 확인 |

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
