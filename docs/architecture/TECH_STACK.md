# 기술 스택 (TECH_STACK)

| 항목 | 내용 |
|---|---|
| 문서 상태 | **승인** — DEC-033 (2026-12-10, TS-1~TS-9 및 10절 "그 외" AA 권고안대로 승인) |
| 작성 | AA, 2026-12-10 |
| 기준 | 요구사항 기준선 **v1.1** (DEC-039) |
| 버전 확인일 | 2026-12-10 (9절 "버전 출처"의 공식 페이지·패키지 레지스트리 기준) |
| 관련 문서 | ARCHITECTURE.md, DB_DESIGN.md, API_SPEC.md, SCREEN_DESIGN.md |

- 이 문서는 CLAUDE.md 1절에 따라 기술 스택의 **단일 기준**이다. DEC-033 승인으로 환경구성(WBS 4단계) 착수 가능(DEC-039).
- 고정 사항(CLAUDE.md): 백엔드 Java + Spring Boot, 프론트엔드 React.
- 버전은 공식 페이지·패키지 레지스트리에서 확인한 값만 적었다. 메이저(또는 마이너) 라인은 승인 사항이며, 패치 버전은 환경구성 시점의 해당 라인 최신 패치를 사용하고 이 문서에 기록한다(DECISION_LOG (*25)).
- 승인된 선택(TS-1~TS-9)을 바꾸려면 PM 승인이 필요하다(CLAUDE.md 3절 ②). 각 결정의 비교표는 승인 근거로 보존한다.

---

## 1. 전제 조건 (Q15 비기능 기준) — 승인 (DEC-033 TS-8, DEC-036 AQ-01)

Q15는 아래 값으로 결정되었다(REQUIREMENTS.md REQ-005). 값이 바뀌면 CR로 처리하고 "영향 받는 설계"를 재검토한다.

| ID | 항목 | 승인값 | 영향 받는 설계 |
|---|---|---|---|
| AS-01 | 데이터 규모 | 그룹코드 1천 건 이하, 상세코드 1만 건 이하(삭제 코드 포함) | 인덱스, 페이징, 캐시 미적용(Q14) |
| AS-02 | 응답시간 | 조회 응답 1초 이내(AS-01 규모 기준). 측정 방법·판정 절차는 QC 테스트 계획에서 확정 | 인덱스 설계 |
| AS-03 | 지원 브라우저 | Chrome·Edge 최신 버전(데스크톱). IE·모바일 미지원 | 프론트 빌드 대상(ES2022+) |
| AS-04 | 운영 환경 | 고객 내부망 **단일 서버 1대**(애플리케이션) + PostgreSQL 1대(동일 서버 가능). OS는 Linux 또는 Windows Server(JDK 실행 가능 환경) | 세션 저장 방식, 배포 형태 |
| AS-05 | 배포 형태 | 프론트엔드 빌드 결과를 Spring Boot 실행 파일(JAR)에 포함한 **단일 배포본** | ARCHITECTURE.md 1절 |
| AS-06 | HTTPS | 운영 환경에서 HTTPS 제공(고객 인프라의 리버스 프록시 또는 서버 인증서). 고객 보안 기준 없음 전제(DEC-030 ④) | 쿠키 Secure 속성 |
| AS-07 | 동시 사용자 | 관리자 10명 이하 | 커넥션 풀 크기 |
| AS-08 | 개발 PC | Docker(또는 호환 컨테이너 런타임) 사용 가능 | 6절 개발/테스트 DB |

---

## 2. 백엔드

| 구분 | 선정 | 버전 | 근거 | 관련 ID |
|---|---|---|---|---|
| 언어 | Java (Eclipse Temurin 등 OpenJDK 배포판) | **25 (LTS)** | 현행 LTS, 최소 2033-09 지원. Spring Boot 4.2 호환 범위(17~27) 안 | CLAUDE.md, DEC-033 |
| 프레임워크 | Spring Boot | **4.2.x** (확인 시점 4.2.0, 2026-11-19 GA) — **TS-2 확정** | OSS 지원 종료 2027-12-31로 가장 김 | DEC-033 |
| 웹 | Spring Web MVC (내장 Tomcat 11.0.x) | Boot 관리 버전 | 서블릿 기반 동기 처리로 충분(AS-07) | - |
| 보안 | Spring Security | 7.2.0 (Boot 4.2.0 관리 버전) | 세션 인증·CSRF·비밀번호 해시 표준 제공 | REQ-011, REQ-012, DEC-020 |
| 데이터 접근 | **Spring Data JPA (Hibernate ORM)** — **TS-3 확정** | Hibernate 7.4.15.Final (Boot 4.2.0 관리) | Boot 관리 버전, 단순 CRUD 코드량 적음 | REQ-001-1~REQ-004-2, REQ-005, DEC-033 |
| DB 마이그레이션 | Flyway | 12.11.0 (Boot 4.2.0 관리, `flyway-database-postgresql` 포함) | DDL 버전 관리. JPA `ddl-auto`는 `validate`만 사용 | REQ-005 |
| JDBC 드라이버 | PostgreSQL JDBC | 42.7.14 (Boot 4.2.0 관리) | 3절 DBMS | REQ-005 |
| 입력 검증 | Jakarta Bean Validation (`spring-boot-starter-validation`) | Boot 관리 버전 | 서버 측 형식 검증 표준 | DEC-003, DEC-022 |
| JSON | Jackson 3 (`tools.jackson`) | 3.1.8 (Boot 4.2.0 관리) | Boot 4 기본 | - |
| 로깅 | SLF4J + Logback (Spring Boot 기본 파일 롤링 설정 사용) | Boot 관리 버전 | Boot 기본. 운영 로그 정책은 ARCHITECTURE.md 8절 | - |
| 빌드 도구 | **Gradle (Kotlin DSL) + Gradle Wrapper** — **TS-4 확정** | 9.x (확인 시점 9.9.3). Java 25는 9.1.0부터 지원 | Boot 4.2 지원(8.14+, 9.x) | DEC-033 |
| 코드 생성 | Lombok **미사용** | - | DTO는 Java `record` | DEC-033 |

- 선택지 비교(승인 근거): 부록 A.1(TS-2), A.2(TS-3), A.3(TS-4). PM이 각 (A)를 승인했다(DEC-033).

---

## 3. DBMS — **TS-1 확정: PostgreSQL 18.x** (DEC-031, DEC-033)

| 항목 | 내용 |
|---|---|
| 선정 | PostgreSQL **18.x** (확인 시점 18.7, 지원 종료 2030-11-14) |
| 근거 | 고객 지정 DBMS 없음(DEC-031), 라이선스 비용 없음, CHECK·정규식 CHECK·UNIQUE로 코드 규칙(DEC-003)과 삭제·복원 정합성(H-1, H-3) 이중 보장, 디스크 기반으로 DEC-010 판정 기준 충족, 개발·테스트에서 동일 DBMS 컨테이너 사용 가능 |
| 미채택 | PostgreSQL 19.x(출시 직후), MySQL LTS, 상용 DBMS — 비교는 부록 A.4 |

관련: REQ-005, DEC-010, DEC-031, DEC-033, H-9

---

## 4. 인증·세션·비밀번호 (확정)

| 구분 | 선정 | 근거 | 관련 ID |
|---|---|---|---|
| 인증 방식 | **서버 세션 + 세션 쿠키**(Spring Security, JSON 로그인 API) — **TS-5 확정** | 로그아웃·계정 삭제 시 즉시 무효화 가능, 단일 서버(AS-04) | REQ-012, DEC-020, DEC-033 |
| 세션 저장소 | 애플리케이션 메모리(내장 Tomcat 세션). 서버 재기동 시 재로그인 필요 | 단일 서버(AS-04). 추가 테이블 불필요 | REQ-012 |
| 세션 만료 | 무활동 **30분** — **TS-9 확정** | | REQ-012, DEC-033, DEC-036 (AQ-07) |
| 세션 쿠키 | `HttpOnly`, `SameSite=Lax`, 운영은 `Secure`(AS-06) | 쿠키 탈취·CSRF 완화 | REQ-012 |
| CSRF | Spring Security CSRF. 토큰은 쿠키(`XSRF-TOKEN`)로 발급, 변경 요청 시 헤더 `X-XSRF-TOKEN`로 전송(상세 API_SPEC 1.5절) | 세션 쿠키 인증은 CSRF 대응 필수 | REQ-012 |
| 비밀번호 저장 | **단방향 해시(BCrypt)**, `DelegatingPasswordEncoder`(저장값 `{bcrypt}` 접두어). **평문·가역 암호화 저장 금지** | Spring Security 기본 권장 방식 | REQ-011, RSK-005, DEC-033 |
| 비밀번호 길이 | 8~64자, 영문·숫자 각 1자 이상 | DEC-022, AQ-10 (최대 64자) | DEC-022, DEC-036 |
| 로그인 실패 잠금 | 미적용 | 1차 제외 | DEC-022 |
| 초기 admin 비밀번호 지정 | **최초 기동 시 외부 설정값(환경변수)으로 설치 담당자가 1회 입력** — **TS-6 확정**(= AQ-18 (A)). 상세 ARCHITECTURE.md 5.3절 | 소스·문서에 값이 남지 않음 | DEC-021, DEC-028, DEC-033 |
| 비밀번호 복구(REQ-014) | **복구용 기동 모드**(실행 인자로 대상 아이디 지정 + 환경변수로 새 비밀번호 입력, 처리 후 종료). 추가 라이브러리 없음. 상세 ARCHITECTURE.md 5.7절 | TS-6과 같은 입력 수단으로 일관성 유지 | REQ-014, DEC-038 |

- 선택지 비교(승인 근거): 부록 A.5(TS-5), A.6(TS-6). PM이 각 (A)를 승인했다(DEC-033).

---

## 5. 프론트엔드

| 구분 | 선정 | 버전 | 근거 | 관련 ID |
|---|---|---|---|---|
| UI 라이브러리 | React | **19.3.x** (확인 시점 19.3.1) | CLAUDE.md 고정 | CLAUDE.md |
| 언어 | TypeScript (`strict`) | **7.0.x** (확인 시점 7.0.2) — typescript-eslint **비호환 확인**, 7.0 유지(5.1절) | API 계약 타입 일치 | DEC-042 |
| 빌드·개발 서버 | Vite | **8.x** (확인 시점 8.4.2). Node `^20.19.0 \|\| >=22.12.0` | React 표준 빌드 도구, 개발 서버 프록시 | - |
| Node.js(개발·빌드용) | Node.js LTS | **v26 LTS로 고정**(Active LTS 2026-10-28~, 지원 종료 2029-04-30). 운영 서버에는 Node 불필요(AS-05) | 5절 모든 도구의 engines 조건 충족(React Router ≥22.22, Vitest ^22.12/^24/≥26, ESLint ≥24) | - |
| 라우팅 | React Router | **8.x** (확인 시점 8.5.4) | 로그인·강제 변경 라우트 가드 | REQ-012 |
| 서버 상태 관리 | TanStack Query (`@tanstack/react-query`) | **5.x** (확인 시점 5.108.7) | 목록 조회 캐시·재조회·로딩/오류 상태 표준화 | REQ-002-1, REQ-002-2, REQ-007 |
| 클라이언트 상태 | React 내장(useState/Context) — 별도 전역 상태 라이브러리 **미사용** | - | 전역 상태가 로그인 사용자 정보뿐 | - |
| UI 컴포넌트 | **MUI (`@mui/material`)** — **TS-7 확정** | **9.x** (확인 시점 9.6.0, React 17~19 지원). 필수 동반 패키지 `@emotion/react` 11.14.0, `@emotion/styled` 11.14.1 (환경구성 확인, 9.1절) | 표·페이지네이션·모달·탭·폼 컴포넌트 | Q11, Q30, DEC-033 |
| HTTP 클라이언트 | 브라우저 `fetch` 래퍼(공통 모듈) | - | 공통 오류 처리·CSRF 헤더를 한 곳에서 처리 | - |
| 폼 검증 | 화면 즉시 검증 — 구현 방식은 개발자 재량, 서버 검증이 최종 기준 | - | DEC-003, DEC-022 | H-7 |
| 테스트 | Vitest + React Testing Library + MSW | Vitest **5.x**(5.1.2), `@testing-library/react` **16.x**(16.3.3), MSW **3.x**(3.0.10) | API_SPEC 기준 mock 개발 | - |
| 정적 분석 | ESLint + Prettier | ESLint **10.x**(10.16.0), Prettier **3.x**(3.10.2). TS/TSX는 비타입 규칙만 적용(5.1절) | 코드 일관성 | DEC-042 |

- 선택지 비교(승인 근거): 부록 A.7(TS-7). PM이 (A)를 승인했다(DEC-033).

### 5.1 타입 기반 lint 처리 (DEC-042) — TypeScript 7.0 / typescript-eslint 비호환

**확인 결과** (2026-12-10, TASK-002 개발자 보고 — `docs/tasks/TASKS.md` 6절, PL 리뷰 — `docs/tasks/REVIEW.md` RV-002)

| 항목 | 내용 |
|---|---|
| 대상 버전 | typescript-eslint 8.75.0(확인 시점 최신), TypeScript 7.0.2 |
| peer 조건 | `typescript >=4.8.4 <6.1.0` — 설치 시 ERESOLVE |
| 강제 설치 후 실행 | `Error: typescript-eslint does not support TS 7.0.` |
| 원인(PL 확인) | TypeScript 7.0.2 패키지의 기본 진입점은 버전 정보만 내보내고 API는 `unstable/*`로만 제공 |
| 지원 추적 | typescript-eslint issue 10940(개발자 보고 기준) |

**결정** — PM (A) 승인, 승인 기술 스택 변경 없음

- TypeScript 7.0을 유지하고 typescript-eslint는 설치하지 않는다.
- ESLint는 TS/TSX를 `@babel/eslint-parser`로 읽어 **비타입 규칙만** 적용한다(`@eslint/js` 기본 규칙, React Hooks 규칙). 타입 검사는 `npm run typecheck`(`tsc`, `strict`)로 한다.
- `any`, `@ts-ignore` 등이 lint에 걸리지 않는 점(RV-002-1)은 TASK-012에서 ESLint 규칙으로 보완한다.
- 타입 기반 검사(처리하지 않은 Promise 등)는 lint로 하지 않으며 PL이 TASK-012 이후 리뷰에서 직접 확인한다.
- typescript-eslint가 TypeScript 7을 지원하면 전환한다.

---

## 6. 개발·테스트 환경

| 구분 | 선정 | 근거 | 관련 ID |
|---|---|---|---|
| 개발용 DB | 개발 PC에서 **PostgreSQL 18 컨테이너**(Docker Compose, 데이터는 볼륨에 영구 저장) | 운영과 동일 DBMS. 재기동 후 데이터 유지(DEC-010) | REQ-005, DEC-010 |
| 백엔드 단위 테스트 | JUnit Jupiter 6.1.3 + Mockito 5.24.0 + AssertJ 3.27.7 (Boot 4.2.0 관리) | 빠른 실행 | - |
| 백엔드 통합 테스트 | **Testcontainers PostgreSQL 2.0.5**(Boot 4.2.0 관리). **H2 등 인메모리 DB 미사용** | 운영 DBMS와 동일 조건 검증 | DEC-010, RSK-003 |
| 프론트 테스트 | Vitest + RTL + MSW | 백엔드 미완성 시 API_SPEC 기준 mock | - |
| 비밀번호 값 | 개발·테스트용 계정 비밀번호도 **저장소에 커밋하지 않는다**. 테스트 코드는 실행 시 생성한 임의 값을 사용 | DEC-028, RSK-005 | DEC-028 |

- AS-08(Docker 사용 불가)인 경우: 개발 PC에 PostgreSQL 18을 직접 설치하고, 통합 테스트는 공용 테스트 DB 스키마를 사용한다(병렬 실행 충돌 주의).

---

## 7. 1차 미적용 기술 (확정)

| 항목 | 처리 | 근거 |
|---|---|---|
| 캐시(서버 데이터 캐시 — 공통코드 조회 결과 등의 애플리케이션 캐시, Spring Cache·외부 캐시 서버 포함) | **미적용**. 모든 조회는 DB 직접 조회 | Q14 (A) — DEC-036 (AQ-04) |
| 엑셀 업로드/다운로드 라이브러리 | **미포함** | Q13 (A) — DEC-036 (AQ-03) |
| 다건 저장(그리드 일괄 편집) | **미적용 — 단건 저장** | Q12 잔여 (A) — DEC-036 (AQ-02) |
| 다국어(i18n) 라이브러리 | 미적용 | DEC-018 |
| API 문서 자동화(springdoc 등) | 미적용 | API_SPEC.md가 계약 기준(CLAUDE.md 7절) |
| 세션 외부 저장소(Spring Session JDBC 등) | 미적용 | 단일 서버(AS-04) |
| 중앙 로그 수집·로그 위변조 방지 | 미적용 | 고객 보안 기준 없음(DEC-030 ④), ARCHITECTURE.md 8절 |

- 위 항목을 채택하려면 CR 절차를 따른다(REQUIREMENTS.md 기준선 상태 표 "변경 관리").
- "캐시 미적용"은 위 서버 데이터 캐시에 대한 것이다. 다음은 이 항목에 해당하지 않으며 별도 기술·라이브러리 추가도 없다.
  - 빌드 정적 파일(`/assets/**`, 해시 파일명)의 **브라우저 HTTP 캐시 응답 헤더**(`Cache-Control: max-age=31536000, immutable`) — DEC-047. `index.html`·`/api/**` 등은 캐시하지 않는다. 상세는 ARCHITECTURE.md 1절 "캐시 정책".
  - 프론트 TanStack Query(5절)의 화면 내 조회 상태 보관(변경 후 재조회).

---

## 8. 코딩 규칙 보완 (CLAUDE.md 7절 "AA가 보완")

### 8.1 공통
- 커밋 메시지: `[TASK-xxx] 요약` (CLAUDE.md). 한 커밋은 한 TASK.
- 문자 인코딩 UTF-8, 줄바꿈 LF(저장소 `.gitattributes`로 고정).
- **비밀번호·해시값·접속 비밀정보를 소스·설정 파일·로그·테스트 픽스처·문서에 기재 금지**(DEC-028). 접속 정보는 환경변수로 주입. 환경변수 **이름**만 문서화한다(ARCHITECTURE.md 10.1절).
- 날짜·시간: DB는 `timestamptz`, API는 ISO-8601 오프셋 포함 문자열(예: `2026-12-10T14:03:00+09:00`, 서버 기준 시간대 Asia/Seoul), 화면 표시는 `YYYY-MM-DD HH:mm:ss`.
- 코드값·아이디·사용여부 등 열거값은 API_SPEC.md의 표기를 그대로 사용한다.

### 8.2 백엔드
- 패키지·레이어 규칙은 ARCHITECTURE.md 3절을 따른다. Controller → Service → Repository 단방향 의존.
- 엔티티를 API 응답으로 직접 반환하지 않는다. 요청·응답 DTO는 `record`, 이름은 `XxxRequest`/`XxxResponse`.
- 트랜잭션은 Service 메서드에만 선언한다(`@Transactional`, 조회는 `readOnly = true`).
- 입력 검증: DTO에 Bean Validation, 업무 규칙 위반은 `BusinessException(ErrorCode)`(ARCHITECTURE.md 7절).
- DDL은 Flyway 스크립트(`V{번호}__{설명}.sql`)로만 변경한다. 적용된 스크립트는 수정하지 않고 새 버전을 추가한다. JPA `ddl-auto`는 `validate`. **스키마 변경은 PM 승인 사항**(CLAUDE.md 3절 ③).
  - 1회 예외(DEC-040): `V1__init_schema.sql`의 `ck_code_detail_del_info` 결함은 V1을 직접 수정한다(V1 미커밋·미배포, 업무 데이터 0행. V1 커밋 전에 반영). 위 규칙은 바뀌지 않으며 이후 변경에는 이 예외를 적용하지 않는다.
- 로깅: 요청 단위로 로그인 아이디를 MDC에 넣는다. 요청 본문 전체 로깅 금지. 운영 로그 정책은 ARCHITECTURE.md 8절.
- 테스트: 서비스 단위 테스트 + 리포지토리/트랜잭션 통합 테스트(Testcontainers). 테스트 메서드 이름 한글 허용, `@DisplayName`에 관련 REQ-ID 표기.

### 8.3 프론트엔드
- TypeScript `strict`. API 요청·응답 타입은 API_SPEC.md와 1:1로 `src/api/types.ts`에 정의.
- API 호출은 `src/api/` 모듈을 통해서만 한다(컴포넌트에서 `fetch` 직접 호출 금지).
- 컴포넌트 파일명 PascalCase, 훅은 `useXxx`. 화면 단위(`src/pages/`)와 공통 컴포넌트(`src/components/`) 분리(ARCHITECTURE.md 3.2절).
- 화면 문구(안내·오류 메시지)는 SCREEN_DESIGN.md 및 API 오류 메시지를 따른다.
- 비밀번호 입력값은 상태 관리 캐시·로컬 저장소(localStorage 등)에 저장하지 않는다.

---

## 9. 버전 출처 (2026-12-10 확인)

| 항목 | 확인 값 | 출처 |
|---|---|---|
| Spring Boot 4.2.0 GA | 2026-11-19 | https://spring.io/blog/2026/11/19/spring-boot-4-2-0-available-now/ |
| Spring Boot 4.2 시스템 요구사항 | Java 17~27, Spring Framework 7.1+, Gradle 8.14+/9.x, Maven 3.6.3+, Tomcat 11.0.x | https://docs.spring.io/spring-boot/system-requirements.html |
| Spring Boot 4.2 관리 의존성 | Hibernate 7.4.15.Final, Flyway 12.11.0, PostgreSQL JDBC 42.7.14, Spring Security 7.2.0, Spring Session JDBC 4.2.0, Testcontainers 2.0.5, JUnit Jupiter 6.1.3, Mockito 5.24.0, AssertJ 3.27.7, Jackson 3.1.8, Lombok 1.18.48 | https://docs.spring.io/spring-boot/appendix/dependency-versions/coordinates.html |
| Spring Boot 라인별 OSS 지원 종료 | 4.2: 2027-12-31, 4.1: 2027-07-31, 4.0: 2026-12-31 | https://endoflife.date/spring-boot (보조 출처), 정책: https://spring.io/support-policy |
| Java LTS | 25 LTS(최소 2033-09), 21 LTS(최소 2031-09) | https://adoptium.net/support/ |
| PostgreSQL | 18.7(EOL 2030-11-14), 19.0(2026-11-19 출시) | https://www.postgresql.org/support/versioning/ |
| Gradle | 9.9.3(2026-11-27), Java 25 지원 9.1.0부터 | https://gradle.org/releases/ , https://docs.gradle.org/current/userguide/compatibility.html |
| Node.js 릴리스 일정 | v26: LTS 2026-10-28, 유지보수 2027-10-20, 종료 2029-04-30 / v24: 종료 2028-04-30 | https://github.com/nodejs/Release (schedule.json) |
| React | 19.3.1 | https://registry.npmjs.org/react/latest , https://react.dev/versions |
| Vite | 8.4.2, engines node `^20.19.0 \|\| >=22.12.0` | https://registry.npmjs.org/vite/latest |
| TypeScript | 7.0.2 | https://registry.npmjs.org/typescript/latest |
| React Router | 8.5.4, engines node `>=22.22.0` | https://registry.npmjs.org/react-router/latest |
| TanStack Query | `@tanstack/react-query` 5.108.7 | https://registry.npmjs.org/@tanstack/react-query/latest |
| MUI | `@mui/material` 9.6.0 (peer react ^17 \|\| ^18 \|\| ^19) | https://registry.npmjs.org/@mui/material/latest |
| Vitest | 5.1.2, engines node `^22.12.0 \|\| ^24.0.0 \|\| >=26.0.0` | https://registry.npmjs.org/vitest/latest |
| React Testing Library | `@testing-library/react` 16.3.3 (peer `@testing-library/dom` ^10) | https://registry.npmjs.org/@testing-library/react/latest |
| MSW | 3.0.10, engines node `>=22.12.0` | https://registry.npmjs.org/msw/latest |
| ESLint | 10.16.0, engines node `^20.19.0 \|\| ^22.13.0 \|\| >=24` | https://registry.npmjs.org/eslint/latest |
| Prettier | 3.10.2 | https://registry.npmjs.org/prettier/latest |

### 9.1 환경구성 확인 결과 (2026-12-10, TASK-001·TASK-002)

출처: `docs/tasks/TASKS.md` 5.1·6절(개발자 보고), `docs/tasks/REVIEW.md` RV-001·RV-002(PL 재확인). 승인 버전 라인(2~5절)과 어긋나는 항목은 없다.

**백엔드·실행 환경**

| 항목 | 확인 버전 |
|---|---|
| JDK (Eclipse Temurin) | 25.0.5.1+2 |
| Gradle Wrapper | 9.9.3 |
| Spring Boot | 4.2.0 |
| Hibernate ORM | 7.4.15.Final |
| Flyway | 12.11.0 |
| PostgreSQL JDBC | 42.7.14 |
| Testcontainers PostgreSQL | 2.0.5 |
| JUnit Jupiter | 6.1.3 |
| PostgreSQL 이미지 | `postgres:18.7` |
| Docker 서버 | 29.10.1 |

**프론트엔드** (`package-lock.json` 기준)

| 항목 | 확인 버전 |
|---|---|
| Node.js / npm | 26.15.0 / 11.21.3 |
| react, react-dom | 19.3.1 |
| typescript | 7.0.2 |
| vite | 8.4.2 |
| react-router | 8.5.4 |
| @tanstack/react-query | 5.108.7 |
| @mui/material | 9.6.0 |
| @emotion/react / @emotion/styled | 11.14.0 / 11.14.1 |
| vitest | 5.1.2 |
| @testing-library/react / dom / user-event | 16.3.3 / 10.4.2 / 14.6.15 |
| msw | 3.0.10 |
| eslint / prettier | 10.16.0 / 3.10.2 |

**환경구성에서 추가한 개발 의존성** (승인 도구를 동작시키기 위한 보조 패키지)

| 패키지 | 확인 버전 | 용도 |
|---|---|---|
| @vitejs/plugin-react | 6.3.1 | React 변환 |
| jsdom | 31.1.0 | 테스트 DOM |
| @eslint/js | 10.0.1 | ESLint 기본 규칙 |
| eslint-plugin-react-hooks | 7.1.1 | Hooks 규칙 |
| @babel/core / @babel/eslint-parser | 8.1.5 / 8.1.5 | TS/TSX 파싱(5.1절) |
| globals | 17.15.0 | lint 전역 정의 |
| @types/react / @types/react-dom / @types/node | 19.3.3 / 19.3.0 / 26.6.12 | 타입 정의 |

- typescript-eslint의 TypeScript 7.0 호환 여부는 비호환으로 확인되었다(5.1절, DEC-042).

---

## 10. PM 승인 결과 (DEC-033)

| No | 항목 | 승인 결과 | 절 |
|---|---|---|---|
| TS-1 | DBMS | PostgreSQL 18.x | 3 |
| TS-2 | Spring Boot 버전 라인 | 4.2.x | 2 |
| TS-3 | 데이터 접근 기술 | Spring Data JPA | 2 |
| TS-4 | 빌드 도구 | Gradle Kotlin DSL | 2 |
| TS-5 | 인증 방식 | 서버 세션 + 세션 쿠키 | 4 |
| TS-6 | 초기 admin 비밀번호 지정 방식 | 최초 기동 시 환경변수 1회 입력(= AQ-18 (A)) | 4 |
| TS-7 | UI 컴포넌트 라이브러리 | MUI v9 | 5 |
| TS-8 | Q15 가정값 AS-01~AS-08 | 승인(= AQ-01) | 1 |
| TS-9 | 세션 무활동 만료 시간 | 30분(= AQ-07) | 4 |
| 그 외 | Java 25, BCrypt, Vite·React·TanStack Query, 테스트 도구, 8절 코딩 규칙 | 표 기재대로 승인 | 2, 4~8 |

---

## 부록 A. 승인 근거 비교표 (2026-12-10 제출안, DEC-033으로 각 (A) 승인)

### A.1 Spring Boot 버전 라인 (TS-2)
| 선택지 | 장점 | 단점 |
|---|---|---|
| **(A) 4.2.x — 승인** | OSS 지원 기간 최장(2027-12-31). 최신 의존성 | GA 3주 경과(2026-11-19). 초기 패치 누적 전 |
| (B) 4.1.x | 패치 누적(4.1.3)으로 안정화 | OSS 지원 2027-07-31 종료 — 일정(Q16 미정)에 따라 운영 중 지원 종료 가능 |

### A.2 데이터 접근 기술 (TS-3)
| 선택지 | 장점 | 단점 |
|---|---|---|
| **(A) Spring Data JPA — 승인** | Boot 관리 버전. 단건 CRUD 코드 최소. 동적 검색은 JPQL/Specification, 연쇄 삭제·복원은 벌크 JPQL `UPDATE` | SQL이 코드에 덜 드러남. 벌크 갱신 후 영속성 컨텍스트 정리 규칙 필요(ARCHITECTURE.md 6절) |
| (B) MyBatis | SQL 명시, SI 친숙도 | 별도 스타터 버전 관리, CRUD SQL 직접 작성 |

### A.3 빌드 도구 (TS-4)
| 선택지 | 장점 | 단점 |
|---|---|---|
| **(A) Gradle Kotlin DSL — 승인** | 스크립트 간결, 프론트 빌드 연계 태스크 작성 용이 | 고객 빌드 서버 경험 부족 가능(Wrapper로 완화) |
| (B) Maven | 표준적, SI 친숙도 | 프론트 빌드 연계 시 플러그인 추가 필요 |

### A.4 DBMS (TS-1)
| 선택지 | 장점 | 단점 |
|---|---|---|
| **(A) PostgreSQL 18.x — 승인** | 무료, 제약조건 표현력, Boot·Flyway·Testcontainers 공식 지원, 2030-11까지 지원 | 고객 운영 인력 경험 부족 가능 |
| (B) PostgreSQL 19.x | 지원 1년 더 김(2031-11) | 출시 직후로 마이너 패치 누적 전 |
| (C) MySQL LTS(8.4 / 9.7) | 무료, 국내 운영 인력 친숙 | CHECK·정규식 제약 표현력 낮음, 콜레이션에 따른 대소문자 비교 주의 |
| (D) 상용 DBMS | 고객사 표준이면 운영 친숙 | 라이선스 비용, 고객 지정 없음(DEC-031) |

### A.5 인증 방식 (TS-5)
| 선택지 | 장점 | 단점 |
|---|---|---|
| **(A) 서버 세션 — 승인** | 로그아웃·계정 삭제 시 즉시 차단, 구현 단순, 동일 출처 배포(AS-05) | 서버 재기동 시 재로그인. 다중 서버 시 세션 공유 필요 |
| (B) JWT | 서버 무상태, 확장 용이 | 즉시 무효화 어려움(블랙리스트 필요), 토큰 저장 위치에 따른 XSS 위험 |

### A.6 초기 admin 비밀번호 지정 방식 (TS-6 = AQ-18)
| 선택지 | 장점 | 단점 |
|---|---|---|
| **(A) 최초 기동 시 환경변수 — 승인** | 소스·설치 문서에 값이 남지 않음, 추가 도구 불필요, 규칙 검증을 앱이 수행 | 설치 후 환경변수 제거를 절차로 안내해야 함 |
| (B) 설치 명령 모드(콘솔 입력) | 값이 환경변수·셸 이력에 남지 않음 | 별도 기동 모드 구현 필요 |
| (C) 해시 SQL 적재 | 앱 기능 추가 없음 | 해시 생성 도구 필요, 규칙 검증 누락 가능 |

### A.7 UI 컴포넌트 라이브러리 (TS-7)
| 선택지 | 장점 | 단점 |
|---|---|---|
| **(A) MUI v9 — 승인** | 사용량 최다, 표·모달·탭 기본 제공(MIT) | Material 기본 스타일 |
| (B) Ant Design | 관리자 화면 지향, 국내 SI 사례 | 번들 크기 큼 |
| (C) 직접 구현 | 의존성 없음 | 공수 증가 |

## 변경 이력
| 일자 | 내용 | 작성 | 승인 |
|---|---|---|---|
| 2026-12-10 | 최초 작성(안) | AA | - |
| 2026-12-10 | 승인 확정 반영: 문서 상태 "승인", 기준 v1.1, TS-1~TS-9 확정 표기, 1절 AS-01~AS-08 가정 → 승인값, 7절 캐시·엑셀 미적용·단건 저장 확정, 4절 비밀번호 길이·REQ-014 복구 기동 모드 행 추가, 5절 "환경구성 시 확인" 세부 버전 중 확인 가능한 항목 기재(npm 레지스트리·Node 릴리스 일정 기준) 및 Node.js v26 LTS 고정, 9절 출처 추가 | AA | DEC-033, DEC-036, DEC-038, DEC-039 |
| 2026-12-10 | 5.1절 신설(typescript-eslint의 TypeScript 7.0 비호환 확인 결과와 처리), 5절 언어·UI 컴포넌트·정적 분석 행 갱신, 9.1절 신설(환경구성 확인 버전, "환경구성 시 확인" 잔여 항목 해소), 8.2절에 DEC-040 1회 예외 기록(규칙 변경 없음). 승인 기술 스택 변경 없음 | AA | DEC-040, DEC-042 |
| 2026-12-11 | 7절 "캐시 미적용"의 대상을 서버 데이터 캐시(Q14, AQ-04)로 명시하고, DEC-047 정적 파일 브라우저 캐시 헤더·TanStack Query 화면 상태는 해당하지 않음을 주석(혼동 방지, DECISION_LOG (*43)). 승인 기술 스택 변경 없음 | AA | DEC-047 (AQ-04 변경 아님) |
