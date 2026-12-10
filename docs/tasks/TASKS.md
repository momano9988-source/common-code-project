# 작업 목록 (TASKS)

| 항목 | 내용 |
|---|---|
| 작성 | PL, 2026-12-10 |
| 기준 | 요구사항 기준선 **v1.1**(DEC-039), 설계서 5종 **승인본**(TECH_STACK·DB_DESIGN·API_SPEC·SCREEN_DESIGN·ARCHITECTURE — DEC-033~DEC-039) |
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
| TASK-001 | 백엔드 프로젝트 골격(Gradle·Boot·Flyway V1·Testcontainers·개발 DB) + 버전 확인 보고 | dev-backend | BE-1(일부), BE-2 | REQ-005 | - | - (착수 전제 E-1·E-3) | 1.5 | 착수가능 |
| TASK-002 | 프론트 프로젝트 골격(Vite·React·TS·MUI·Router·Query·Vitest·MSW·ESLint) + 버전 확인 보고 | dev-frontend | FE-1(일부) | - | - | - (착수 전제 E-2) | 1.0 | 착수가능 |

### 2.2 백엔드 개발 (개발자1)
| TASK-ID | 제목 | 담당 | 설계 단위 | 관련 REQ | 관련 API / SCR | 선행 | 공수(인일) | 상태 |
|---|---|---|---|---|---|---|---|---|
| TASK-003 | 백엔드 공통 기반: 응답·오류 포맷, ErrorCode, 예외 처리, 페이징 검증, 정규화·LIKE 이스케이프, 로깅·MDC·요청 로그·`[AUDIT]`, SPA 포워드 | dev-backend | BE-1 | REQ-005, REQ-008 | API_SPEC 1.1~1.4, 2 | TASK-001 | 2.0 | 대기 |
| TASK-004 | 계정 공통 부품: `PasswordPolicy`, 아이디 정규화, `Account` 엔티티·리포지토리, PasswordEncoder | dev-backend | BE-3(선행 부품) | REQ-011, REQ-012, REQ-014 | (API-15·18·20·21, 5.3, 5.7 공통) | TASK-001 | 1.0 | 대기 |
| TASK-005 | 인증·보안: SecurityConfig, CSRF 쿠키, 세션 30분, 세션 검증·변경 강제 필터, `CurrentUser`, 로그인·로그아웃·me·본인 비밀번호 변경 | dev-backend | BE-3 | REQ-012, REQ-011, REQ-008 | API-15~18 | TASK-003, TASK-004 | 3.0 | 대기 |
| TASK-006 | 초기 admin 생성(`InitialAdminInitializer`) | dev-backend | BE-4 | REQ-011, REQ-012 | (기동 처리, 5.3) | TASK-004, TASK-003 | 1.0 | 대기 |
| TASK-007 | 계정 관리 API | dev-backend | BE-5 | REQ-011 | API-19~22 | TASK-005 | 2.0 | 대기 |
| TASK-008 | 비밀번호 복구 기동 모드(REQ-014, **백엔드 전용**) | dev-backend | BE-6 | REQ-014 | (API 없음, 5.7) | TASK-004, TASK-003 | 1.5 | 대기 |
| TASK-009 | 그룹코드 API(검색·페이징·재등록 복원·연쇄 삭제) | dev-backend | BE-7 | REQ-001-1, REQ-002-1, REQ-003-1, REQ-004-1, REQ-006, REQ-007, REQ-008 | API-01~05 | TASK-005 | 3.0 | 대기 |
| TASK-010 | 상세코드 API | dev-backend | BE-8 | REQ-001-2, REQ-002-2, REQ-003-2, REQ-004-2, REQ-006, REQ-008 | API-06~10 | TASK-009 | 2.0 | 대기 |
| TASK-011 | 삭제 코드 조회·일괄 복원 API(전체 성공/전체 취소) | dev-backend | BE-9 | REQ-013, REQ-008 | API-11~14 | TASK-010 | 2.5 | 대기 |
| TASK-018 | 단일 배포본(JAR) 빌드: 프론트 빌드 결과 포함, SPA 라우팅 확인 | dev-backend | BE-1(배포 부분) | REQ-005(AS-05) | - | TASK-002, TASK-003 | 1.0 | 대기 |

### 2.3 프론트엔드 개발 (개발자2) — 백엔드 완성 전 **MSW 목(API_SPEC 계약 기준)** 으로 개발
| TASK-ID | 제목 | 담당 | 설계 단위 | 관련 REQ | 관련 API / SCR | 선행 | 공수(인일) | 상태 |
|---|---|---|---|---|---|---|---|---|
| TASK-012 | 프론트 공통 기반: `api/client.ts`(CSRF·오류 공통 처리), `types.ts`(전체 계약), MSW 기반·인증 핸들러, 레이아웃·헤더, AuthContext·라우트 가드, 공통 컴포넌트 | dev-frontend | FE-1 | REQ-012, REQ-008 | API_SPEC 1.1~1.6, API-15~17, SCREEN_DESIGN 3·4 | TASK-002 | 3.0 | 대기 |
| TASK-013 | 로그인·비밀번호 강제 변경 화면 | dev-frontend | FE-2 | REQ-012, REQ-011, REQ-014(화면 영향 없음 확인) | SCR-001, SCR-002 / API-15~18 | TASK-012 | 1.5 | 대기 |
| TASK-014 | 공통코드 관리 — 검색·그룹 목록·그룹 등록/수정 모달·그룹 삭제 | dev-frontend | FE-3(그룹) | REQ-001-1, REQ-002-1, REQ-003-1, REQ-004-1, REQ-006, REQ-007, REQ-008 | SCR-003, SCR-003-P1 / API-01~05 | TASK-012 | 3.0 | 대기 |
| TASK-015 | 공통코드 관리 — 상세 목록(일치 행 강조)·상세 등록/수정 모달·상세 삭제 | dev-frontend | FE-3(상세) | REQ-001-2, REQ-002-2, REQ-003-2, REQ-004-2, REQ-006, REQ-007, REQ-008 | SCR-003, SCR-003-P2 / API-06~10 | TASK-014 | 2.0 | 대기 |
| TASK-016 | 삭제 코드 조회·복원 팝업 | dev-frontend | FE-4 | REQ-013 | SCR-004 / API-11~14 | TASK-014 | 2.5 | 대기 |
| TASK-017 | 계정 관리 화면 | dev-frontend | FE-5 | REQ-011 | SCR-005, SCR-005-P1·P2 / API-19~22 | TASK-012 | 2.0 | 대기 |

### 2.4 통합
| TASK-ID | 제목 | 담당 | 설계 단위 | 관련 REQ | 관련 API / SCR | 선행 | 공수(인일) | 상태 |
|---|---|---|---|---|---|---|---|---|
| TASK-019 | 실 백엔드 연동 점검(MSW 해제, Vite 프록시) 및 계약 불일치 보고 | dev-frontend (개발자1 지원) | API_SPEC 10절 | 1차 16건 중 화면 대상 15건 | API-01~22, SCR 전체 | TASK-005·007·009·010·011, TASK-013~017, TASK-018 | 1.5 | 대기 |

### 2.5 미배정
| 단위 | 내용 | 상태 |
|---|---|---|
| OP-1 설치·운영 안내서 | ARCHITECTURE 10절 절차(값 기재 금지) | **PM 확인 필요 — 작성 주체 미정**(TASK 미생성). PL 권고는 PM 보고 참조 |

### 2.6 공수 합계 (참고)
| 구분 | 인일 |
|---|---|
| 개발자1(백엔드) | TASK-001·003~011·018 = **20.5** |
| 개발자2(프론트) | TASK-002·012~017·019 = **16.5** |
| 합계 | 37.0 (리뷰 수정·결함 조치·OP-1 제외) |

---

## 3. 선후 관계

```
[백엔드 — 개발자1]
TASK-001 ─┬─> TASK-003 ─┬─────────────────────────────> TASK-018 (← TASK-002)
          │             │
          └─> TASK-004 ─┼─> TASK-005 ─┬─> TASK-007
                        │             └─> TASK-009 ─> TASK-010 ─> TASK-011
                        ├─> TASK-006 (← TASK-003)
                        └─> TASK-008 (← TASK-003)

[프론트 — 개발자2]
TASK-002 ─> TASK-012 ─┬─> TASK-013
                      ├─> TASK-014 ─┬─> TASK-015
                      │             └─> TASK-016
                      └─> TASK-017

[통합]
백엔드 API TASK(005·007·009·010·011) + 프론트 화면 TASK(013~017) + TASK-018 ─> TASK-019 ─> QC
```

- 프론트 화면 TASK는 백엔드 TASK를 선행으로 두지 않는다(MSW 목으로 API_SPEC 계약 기준 개발). 실 백엔드와의 정합은 TASK-019에서 확인한다.
- `PasswordPolicy`·아이디 정규화(TASK-004)는 계정 작업 안에서 **가장 먼저** 만든다. 로그인·본인 변경(TASK-005), 초기 admin(TASK-006), 계정 등록·변경(TASK-007), 복구 기동 모드(TASK-008)가 **같은 부품을 사용**해야 한다(ARCHITECTURE 3.1).
- REQ-014(TASK-008)는 **백엔드 전용**이다. 프론트 작업 없음(SCR-002 재사용, ARCHITECTURE 12.3).

### 3.1 권장 진행 순서 (같은 담당자 내)
| 담당 | 순서 | 이유 |
|---|---|---|
| 개발자1 | 001 → 003 → 004 → 005 → 006 → 018 → 009 → 010 → 011 → 007 → 008 | 인증이 모든 API의 전제. 초기 admin이 있어야 실제 로그인 가능. 단일 JAR(018)은 배포 위험을 조기 해소. 공통코드(우선순위 상)를 계정 API보다 먼저. REQ-014는 우선순위 미확정(ISS-010, "중(안)") |
| 개발자2 | 002 → 012 → 013 → 014 → 015 → 016 → 017 → (백엔드 완료 후) 019 | 백엔드 진행과 무관하게 MSW로 진행. 019는 백엔드 API TASK 완료 후 |

---

## 4. 공통 완료 기준 (모든 TASK에 적용 — Definition of Done)
1. **설계 준수**: ARCHITECTURE·DB_DESIGN·API_SPEC·SCREEN_DESIGN 승인본과 일치. API 요청·응답 필드명·HTTP 상태·오류 코드·메시지 문구는 API_SPEC과 **글자 단위로 일치**.
2. **테스트**: TASK 범위의 단위 테스트(백엔드는 필요 시 Testcontainers 통합 테스트 포함)를 작성하고 실행해 통과. 결과 보고에 **실제 실행 명령과 통과/실패 수**를 적는다. 실행하지 않은 테스트를 통과로 적지 않는다.
   - 백엔드: `./gradlew build`(테스트 포함) 성공. 테스트 `@DisplayName`에 관련 REQ-ID 표기(TECH_STACK 8.2).
   - 프론트: `npm run typecheck`, `npm run lint`, `npm test -- --run`, `npm run build` 모두 성공.
3. **코딩 규칙**: TECH_STACK 8절(백엔드 8.2, 프론트 8.3) 준수.
4. **비밀정보 금지**: 비밀번호·해시·DB 비밀번호 값이 소스·설정·테스트 픽스처·로그·문서에 없음(테스트는 실행 시 생성한 임의 값 사용 — TECH_STACK 6절, DEC-028). 결과 보고에 확인 방법(검색 명령)을 적는다.
5. **범위 준수**: 개발자1은 `backend/`만, 개발자2는 `frontend/`만 수정(단, 이 문서의 상태·결과 보고 칸은 갱신).
6. **추적 ID**: 커밋하는 경우 메시지 `[TASK-xxx] 요약`, 한 커밋은 한 TASK(TECH_STACK 8.1).
7. **결과 보고**: 아래 5절 해당 TASK 행에 상태 "리뷰요청", 변경 파일 목록(또는 디렉터리), 테스트 결과, 확인 필요 사항을 기록.

---

## 5. 착수 전제 (환경) — 2026-12-10 PL 확인
PL이 작업 PC에서 확인한 결과(`java -version`, `node -v`, `docker info`):

| ID | 항목 | 필요 (TECH_STACK) | 확인 결과 | 영향 TASK |
|---|---|---|---|---|
| E-1 | JDK | Java **25** (Temurin 등) | PATH의 java는 **11.0.13** — Gradle 9.x 실행(17+ 필요)·Java 25 빌드 불가 | TASK-001 이후 백엔드 전체 |
| E-2 | Node.js | **v26 LTS** | **v22.22.3** — Vite·Vitest·MSW engines는 충족하나 승인 버전(v26 고정)과 다름 | TASK-002 이후 프론트 전체 |
| E-3 | Docker | 데몬 사용 가능(AS-08) | Docker 29.9.3 설치됨, **데몬 미기동**(Docker Desktop 미실행) | TASK-001(개발 DB·Testcontainers) |

- 개발자는 E-1~E-3이 해소된 환경에서 착수한다. 소프트웨어 설치·기동은 개발 PC 관리 사항이므로 **PM 확인 후** 진행한다(PL 보고 "PM 확인 필요").
- 해소 전 임시 진행: 개발자2는 Node v22.22로 TASK-002 골격을 만들 수 있으나(engines 충족), 완료 기준의 버전 확인은 **v26에서 재실행**해야 "완료"로 본다.

---

## 6. 결과 보고 (개발자 기록란)

| TASK-ID | 상태 | 담당 | 변경 파일(요약) | 테스트 결과(명령 / 통과·실패 수) | 확인 버전·보고 사항 / PL·AA 확인 필요 |
|---|---|---|---|---|---|
| TASK-001 | 착수가능 | dev-backend | | | |
| TASK-002 | 착수가능 | dev-frontend | | | |
| TASK-003 | 대기 | dev-backend | | | |
| TASK-004 | 대기 | dev-backend | | | |
| TASK-005 | 대기 | dev-backend | | | |
| TASK-006 | 대기 | dev-backend | | | |
| TASK-007 | 대기 | dev-backend | | | |
| TASK-008 | 대기 | dev-backend | | | |
| TASK-009 | 대기 | dev-backend | | | |
| TASK-010 | 대기 | dev-backend | | | |
| TASK-011 | 대기 | dev-backend | | | |
| TASK-012 | 대기 | dev-frontend | | | |
| TASK-013 | 대기 | dev-frontend | | | |
| TASK-014 | 대기 | dev-frontend | | | |
| TASK-015 | 대기 | dev-frontend | | | |
| TASK-016 | 대기 | dev-frontend | | | |
| TASK-017 | 대기 | dev-frontend | | | |
| TASK-018 | 대기 | dev-backend | | | |
| TASK-019 | 대기 | dev-frontend | | | |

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
| REQ-005 | TASK-001, TASK-018 | - | PostgreSQL·Flyway, 단일 배포본 |
| REQ-006 | TASK-009, TASK-010 | TASK-014, TASK-015 | |
| REQ-007 | TASK-003(페이징·LIKE), TASK-009 | TASK-014, TASK-015(강조) | |
| REQ-008 | TASK-003, TASK-005(`CurrentUser`), TASK-009~011 | TASK-012(표시 유틸), TASK-014~017 | |
| REQ-011 | TASK-004, TASK-006, TASK-007 | TASK-017 | |
| REQ-012 | TASK-004, TASK-005, TASK-006 | TASK-012, TASK-013 | |
| REQ-013 | TASK-011 | TASK-016 | |
| REQ-014 | TASK-004, TASK-008 | 없음(백엔드 전용) | |
| (공통) | - | TASK-019 | 계약 정합 |

## 변경 이력
| 일자 | 내용 | 작성 |
|---|---|---|
| 2026-12-10 | 최초 작성: TASK-001~019 정의, 선후 관계, 공통 완료 기준, 착수 전제 E-1~E-3 | PL |
