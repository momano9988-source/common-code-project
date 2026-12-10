# DB 설계서 — 테이블 정의서 (DB_DESIGN)

| 항목 | 내용 |
|---|---|
| 문서 상태 | **승인** — DEC-034 (2026-12-10, DB-1~DB-3 AA 안대로 승인, `account` 포함 4절 DDL 확정). 일부 변경 DEC-040(`ck_code_detail_del_info` 결함 수정) |
| 작성 | AA, 2026-12-10 |
| DBMS | PostgreSQL 18.x (TECH_STACK TS-1, DEC-033) |
| 기준 | 요구사항 기준선 **v1.1** (DEC-039) |
| 확정 근거 | `account`: Q34 (B)(DEC-037, 스키마 변경 없음), AQ-10 (A)·AQ-11 (A)·AQ-12 (A)(DEC-036). 삭제자·삭제일시: AQ-17 (A)(DEC-036). REQ-014(DEC-038): **스키마 변경 없음**(7절) |
| 변경 통제 | 스키마 변경은 PM 승인 사항(CLAUDE.md 3절 ③). 이 문서의 4절 DDL이 Flyway `V1__init_schema.sql`의 기준이다 |

---

## 1. 테이블 목록

| 테이블 | 논리명 | 설명 | 관련 REQ |
|---|---|---|---|
| `code_group` | 그룹코드 | 공통코드 그룹(2단계 중 1단계) | REQ-001-1, 002-1, 003-1, 004-1, 005, 006, 007, 008, 013 |
| `code_detail` | 상세코드 | 그룹에 속한 상세코드(2단계) | REQ-001-2, 002-2, 003-2, 004-2, 005, 006, 007, 008, 013 |
| `account` | 계정 | 로그인 계정(권한 구분 없음) | REQ-011, REQ-012, REQ-008 |
| `flyway_schema_history` | (Flyway 관리) | 스키마 버전 이력 — 직접 수정 금지 | REQ-005 |

ERD(논리):
```
code_group (1) ──< (0..N) code_detail
   group_id  PK            detail_id PK
   group_code UK           group_id  FK → code_group.group_id
                           (group_id, detail_code) UK

account   (독립. 코드 테이블의 created_by/updated_by/deleted_by는 login_id 문자열을 기록하며 FK 없음)
```

---

## 2. 설계 결정 사항

### 2.1 코드값 유일성 보장 방식 (H-1, DEC-003, DEC-005, DEC-013, RSK-003)
삭제된 코드값을 다시 등록하면 **새 행을 만들지 않고 기존 행을 복원**한다(DEC-013). 따라서 같은 코드값의 행은 삭제 여부와 관계없이 **항상 1개**다.

| 선택지 | 내용 | 판단 |
|---|---|---|
| **(A) 삭제 행 포함 전체에 단순 UNIQUE (채택안)** | `code_group(group_code)`, `code_detail(group_id, detail_code)` UNIQUE | 복원 방식과 정확히 일치. 동시 신규 등록도 DB가 차단. 삭제 행이 같은 키로 중복 생기는 결함을 원천 차단 |
| (B) 사용 중 행만 부분 UNIQUE(`WHERE del_yn='N'`) | 삭제 행 중복 허용 | 복원 대상이 여러 개가 될 수 있어 DEC-013과 맞지 않음 — 미채택 |
| (C) 애플리케이션 검사만 | DB 제약 없음 | 동시 등록 시 중복 가능 — 미채택 |

등록 처리 로직(중복/복원 판정)은 ARCHITECTURE.md 6.3절.

### 2.2 그룹 삭제 시 함께 삭제된 하위 구분 (H-3, DEC-014, DEC-025)
| 선택지 | 내용 | 판단 |
|---|---|---|
| **(A) 상세코드에 삭제 구분 컬럼 `del_type` (S: 개별, G: 그룹 연동) (채택안)** | 그룹 삭제 시 사용 중 상세만 `G`로 삭제, 그룹 복원 시 `G`만 복원 | 2단계 고정 구조(DEC-002)에서 충분하고 단순. 팝업에 삭제 구분 표시 가능 |
| (B) 삭제 묶음 ID(`delete_batch_id`)를 그룹·하위에 공통 기록 | 같은 묶음 ID의 하위만 복원 | 범용적이나 2단계 구조에서는 과함 |
| (C) 그룹 삭제일시와 상세 삭제일시가 같은 것을 연동으로 간주 | 컬럼 추가 없음 | 시각 일치에 의존 — 오판 위험, 미채택 |

### 2.3 키 설계
- 대리키(`BIGINT GENERATED ALWAYS AS IDENTITY`) PK + 업무키 UNIQUE. 코드값은 수정 불가(DEC-006)라 업무키로도 안정적이며, API는 업무키(코드값)로 식별한다(API_SPEC).
- 상세 → 그룹 FK는 `ON DELETE RESTRICT`(물리 삭제 미채택, DEC-005).

### 2.4 감사 컬럼 (REQ-008, DEC-008, DEC-020, DEC-024)
- `created_by`, `created_at`, `updated_by`, `updated_at`: 모든 테이블 NOT NULL. 등록 시 수정자·수정일시도 등록 값과 같게 채운다.
- 값: 로그인 계정 아이디(DEC-020). **시스템 처리**(초기 admin 생성 — ARCHITECTURE 5.3, 복구 기동 옵션에 의한 비밀번호 재지정 — ARCHITECTURE 5.7, REQ-014)는 예약값 `#SYSTEM`(아이디 규칙상 계정으로 만들 수 없는 값). 화면에는 "시스템"으로 표시한다(SCREEN_DESIGN 9절).
- 감사 컬럼은 `account`에 대한 FK를 두지 않는다 → 계정이 삭제(물리 삭제, AQ-11)되어도 기록 보존.
- 재등록·팝업 복원: 등록자·등록일시 유지, 수정자·수정일시 갱신(DEC-024, AQ-20 — DEC-036, ARCHITECTURE 6.4).
- 삭제자·삭제일시(`deleted_by`, `deleted_at`): **확정 — AQ-17 (A) 기록·팝업 표시**(DEC-034, DEC-036). 그룹 연동 삭제된 상세코드는 그룹과 같은 값. 복원 시 NULL로 초기화. 삭제 시 `updated_*`는 변경하지 않는다(AQ-20).
- 변경 이력 테이블 없음(DEC-008).

### 2.5 기타 (DB-3 확정, DEC-034)
- 사용여부·삭제여부: `CHAR(1)` `Y`/`N` + CHECK(화면·API 표기와 일치).
- 시각: `TIMESTAMPTZ`(DB 서버 시간대와 무관하게 정확한 시점 보관).
- 문자열 길이: 코드명 100자, 설명 500자, 비고 500자(AQ-16 확정). PostgreSQL `VARCHAR(n)`은 문자 수 기준이므로 한글도 n자까지.
- 정렬순서: `INTEGER` 0~9999, 미입력 시 0(AQ-15 확정).

---

## 3. 테이블 정의

### 3.1 `code_group` — 그룹코드
| No | 컬럼 | 논리명 | 타입 | NULL | 기본값 | 키/제약 | 설명 | 관련 ID |
|---|---|---|---|---|---|---|---|---|
| 1 | group_id | 그룹 ID | BIGINT | N | IDENTITY | PK | 대리키(외부 비노출) | - |
| 2 | group_code | 그룹코드 | VARCHAR(20) | N | | UK, CHECK `^[A-Z0-9_]{1,20}$` | 전체 유일, 수정 불가, 대문자 | DEC-003, DEC-006, REQ-001-1 |
| 3 | group_name | 그룹코드명 | VARCHAR(100) | N | | CHECK 공백만 불가 | 필수 | DEC-004 |
| 4 | description | 설명 | VARCHAR(500) | Y | | | | DEC-004 |
| 5 | use_yn | 사용여부 | CHAR(1) | N | 'Y' | CHECK IN ('Y','N') | 노출여부 대용 | DEC-004, DEC-019, REQ-006 |
| 6 | sort_order | 정렬순서 | INTEGER | N | 0 | CHECK 0~9999 | 목록 정렬 1순위 | DEC-004, DEC-009, REQ-006 |
| 7 | remark | 비고 | VARCHAR(500) | Y | | | | DEC-004 |
| 8 | del_yn | 삭제여부 | CHAR(1) | N | 'N' | CHECK IN ('Y','N') | 논리 삭제 | DEC-005, REQ-004-1 |
| 9 | deleted_at | 삭제일시 | TIMESTAMPTZ | Y | | CHECK 삭제 정합성 | `del_yn='Y'`일 때만 값 (AQ-17) | REQ-013 |
| 10 | deleted_by | 삭제자 | VARCHAR(20) | Y | | CHECK 삭제 정합성 | 로그인 아이디 (AQ-17) | REQ-013 |
| 11 | created_by | 등록자 | VARCHAR(20) | N | | | 로그인 아이디 | REQ-008, DEC-020 |
| 12 | created_at | 등록일시 | TIMESTAMPTZ | N | now() | | | REQ-008 |
| 13 | updated_by | 수정자 | VARCHAR(20) | N | | | 로그인 아이디 | REQ-008, DEC-020 |
| 14 | updated_at | 수정일시 | TIMESTAMPTZ | N | now() | | | REQ-008 |

인덱스
| 이름 | 컬럼 | 종류 | 용도 |
|---|---|---|---|
| pk_code_group | group_id | PK | |
| uk_code_group_code | group_code | UNIQUE | 중복·복원 판정(H-1), 코드값 조회 |
| ix_code_group_list | del_yn, sort_order, group_code | B-tree | 관리 목록 기본 정렬(정렬순서 → 코드값, DEC-009) |

- 코드명 부분 일치 검색(`LIKE '%…%'`)은 B-tree 인덱스를 쓰지 않으나 AS-01 규모(그룹 1천 건)에서는 전체 스캔으로 충분하다. 규모 가정이 커지면 `pg_trgm` 인덱스 검토.

### 3.2 `code_detail` — 상세코드
| No | 컬럼 | 논리명 | 타입 | NULL | 기본값 | 키/제약 | 설명 | 관련 ID |
|---|---|---|---|---|---|---|---|---|
| 1 | detail_id | 상세 ID | BIGINT | N | IDENTITY | PK | 대리키 | - |
| 2 | group_id | 그룹 ID | BIGINT | N | | FK → code_group, UK(group_id, detail_code) | 소속 그룹 | DEC-002 |
| 3 | detail_code | 상세코드 | VARCHAR(20) | N | | UK(그룹 내), CHECK `^[A-Z0-9_]{1,20}$` | 그룹 내 유일, 수정 불가 | DEC-003, DEC-006, REQ-001-2 |
| 4 | detail_name | 상세코드명 | VARCHAR(100) | N | | CHECK 공백만 불가 | 필수 | DEC-004 |
| 5 | description | 설명 | VARCHAR(500) | Y | | | | DEC-004 |
| 6 | use_yn | 사용여부 | CHAR(1) | N | 'Y' | CHECK | | DEC-004, REQ-006 |
| 7 | sort_order | 정렬순서 | INTEGER | N | 0 | CHECK 0~9999 | | DEC-004, REQ-006 |
| 8 | remark | 비고 | VARCHAR(500) | Y | | | | DEC-004 |
| 9 | del_yn | 삭제여부 | CHAR(1) | N | 'N' | CHECK | 논리 삭제 | DEC-005 |
| 10 | del_type | 삭제구분 | CHAR(1) | Y | | CHECK IN ('S','G'), 삭제 정합성 | S: 개별 삭제, G: 그룹 삭제 연동. 사용 중이면 NULL, 삭제 상태면 NULL 불가(`ck_code_detail_del_info`) | DEC-014, DEC-025, DEC-040, H-3 |
| 11 | deleted_at | 삭제일시 | TIMESTAMPTZ | Y | | | 연동 삭제 시 그룹과 같은 값 (AQ-17) | REQ-013 |
| 12 | deleted_by | 삭제자 | VARCHAR(20) | Y | | | (AQ-17) | REQ-013 |
| 13~16 | created_by, created_at, updated_by, updated_at | 감사 | (code_group과 동일) | N | | | | REQ-008 |

인덱스
| 이름 | 컬럼 | 종류 | 용도 |
|---|---|---|---|
| pk_code_detail | detail_id | PK | |
| uk_code_detail_code | group_id, detail_code | UNIQUE | 그룹 내 유일·복원 판정, 그룹별 상세 조회·연쇄 삭제/복원(선두 컬럼 group_id) |
| ix_code_detail_group_list | group_id, del_yn, sort_order, detail_code | B-tree | 그룹별 상세 목록 정렬 조회(DEC-009) |

- 상세코드명 검색(DEC-027): `EXISTS (SELECT 1 FROM code_detail d WHERE d.group_id = g.group_id AND d.del_yn = 'N' AND d.detail_name LIKE …)` — 삭제된 상세는 검색 대상에서 제외(DEC-015).

### 3.3 `account` — 계정 (확정 — DEC-034, DEC-036, DEC-037)
| No | 컬럼 | 논리명 | 타입 | NULL | 기본값 | 키/제약 | 설명 | 관련 ID |
|---|---|---|---|---|---|---|---|---|
| 1 | account_id | 계정 ID | BIGINT | N | IDENTITY | PK | 대리키(외부 비노출) | - |
| 2 | login_id | 아이디 | VARCHAR(20) | N | | UK, CHECK `^[a-z0-9]{4,20}$` | **소문자로 저장**(입력은 대소문자 구분 없이 소문자로 변환 — AQ-10 (A)). 수정 불가 | DEC-022, DEC-023, DEC-036 |
| 3 | password_hash | 비밀번호 해시 | VARCHAR(255) | N | | | `{bcrypt}` 접두어 포함 해시. 평문 금지 | REQ-011, DEC-033 |
| 4 | pw_change_required | 비밀번호 변경 필요 | CHAR(1) | N | 'N' | CHECK IN ('Y','N') | Y면 로그인 후 변경 전까지 다른 기능 차단. 설정 시점은 아래 3.3.1 표 | DEC-028, DEC-037, DEC-038 |
| 5 | pw_changed_at | 비밀번호 설정일시 | TIMESTAMPTZ | Y | | | 마지막으로 비밀번호가 설정된 시각. 계정 생성·모든 비밀번호 변경·복구 재지정 시 현재 시각으로 기록(운영상 항상 값이 있으나 DDL은 승인본대로 NULL 허용) | DEC-028, DEC-029 |
| 6 | credential_version | 인증정보 버전 | INTEGER | N | 0 | | 비밀번호가 바뀔 때마다 +1. 세션에 저장한 값과 다르면 그 세션은 무효(ARCHITECTURE 5.5) | DEC-029, DEC-036 (AQ-12) |
| 7~10 | created_by, created_at, updated_by, updated_at | 감사 | (공통) | N | | | 시스템 처리는 `#SYSTEM` | REQ-008 |

인덱스: `pk_account`(account_id), `uk_account_login_id`(login_id).

#### 3.3.1 비밀번호 관련 컬럼 갱신 규칙 (확정)
| 처리 | 트리거(API·기능) | `pw_change_required` | `credential_version` | `pw_changed_at` | `updated_by` | 근거 |
|---|---|---|---|---|---|---|
| 초기 admin 생성 | 최초 기동(ARCHITECTURE 5.3) | **Y** | 0 | 현재 시각 | `#SYSTEM`(created_by도) | DEC-021, DEC-028 |
| 계정 등록 | API-20 | **Y** | 0 | 현재 시각 | 등록한 관리자(created_by도) | DEC-037 (Q34 (B)) |
| 본인 비밀번호 변경(강제 변경 포함) | API-18, API-21(대상 = 본인) | **N** | +1 (본인 세션은 새 값으로 갱신해 유지) | 현재 시각 | 본인 | DEC-028, DEC-036 (AQ-08), DEC-037 "본인 변경 제외" |
| 다른 계정 비밀번호 변경 | API-21(대상 ≠ 본인) | **Y** | +1 (대상 계정의 기존 세션 무효) | 현재 시각 | 변경한 관리자 | DEC-029, DEC-036 (AQ-12), DEC-037 |
| 복구 기동 옵션 재지정 | REQ-014(ARCHITECTURE 5.7) | **Y** | +1 (대상 계정의 기존 세션 무효) | 현재 시각 | `#SYSTEM` | DEC-038 |
| 계정 삭제 | API-22 | (행 삭제) | (행 삭제 → 세션 무효) | - | - | DEC-036 (AQ-11, AQ-12) |

- **계정 삭제 방식: 물리 삭제(행 삭제) 확정** — AQ-11 (A). 같은 아이디로 다시 등록할 수 있다. 감사 컬럼은 아이디 문자열이므로 코드 테이블의 기록은 남는다. 삭제 관련 컬럼은 두지 않는다.
- 권한 컬럼 없음: 모든 계정은 동일 관리자 권한(DEC-012, REQ-009 보류).
- 로그인 실패 횟수·잠금 컬럼 없음(DEC-022).
- 초기 admin 행은 Flyway가 아니라 애플리케이션 초기화 로직이 생성한다(ARCHITECTURE 5.3). **비밀번호·해시 값은 어떤 스크립트·문서에도 기재하지 않는다(DEC-028).**

---

## 4. DDL (확정 — Flyway `V1__init_schema.sql`의 기준, DEC-034, DEC-040)

```sql
-- 그룹코드 (REQ-001-1 ~ REQ-004-1, REQ-006~008, REQ-013)
CREATE TABLE code_group (
    group_id     BIGINT GENERATED ALWAYS AS IDENTITY,
    group_code   VARCHAR(20)  NOT NULL,
    group_name   VARCHAR(100) NOT NULL,
    description  VARCHAR(500),
    use_yn       CHAR(1)      NOT NULL DEFAULT 'Y',
    sort_order   INTEGER      NOT NULL DEFAULT 0,
    remark       VARCHAR(500),
    del_yn       CHAR(1)      NOT NULL DEFAULT 'N',
    deleted_at   TIMESTAMPTZ,
    deleted_by   VARCHAR(20),
    created_by   VARCHAR(20)  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_by   VARCHAR(20)  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_code_group PRIMARY KEY (group_id),
    CONSTRAINT uk_code_group_code UNIQUE (group_code),
    CONSTRAINT ck_code_group_code CHECK (group_code ~ '^[A-Z0-9_]{1,20}$'),
    CONSTRAINT ck_code_group_name CHECK (length(btrim(group_name)) > 0),
    CONSTRAINT ck_code_group_use_yn CHECK (use_yn IN ('Y','N')),
    CONSTRAINT ck_code_group_sort CHECK (sort_order BETWEEN 0 AND 9999),
    CONSTRAINT ck_code_group_del_yn CHECK (del_yn IN ('Y','N')),
    CONSTRAINT ck_code_group_del_info CHECK (
        (del_yn = 'N' AND deleted_at IS NULL AND deleted_by IS NULL) OR
        (del_yn = 'Y' AND deleted_at IS NOT NULL AND deleted_by IS NOT NULL))
);
CREATE INDEX ix_code_group_list ON code_group (del_yn, sort_order, group_code);

-- 상세코드 (REQ-001-2 ~ REQ-004-2, REQ-006~008, REQ-013)
CREATE TABLE code_detail (
    detail_id    BIGINT GENERATED ALWAYS AS IDENTITY,
    group_id     BIGINT       NOT NULL,
    detail_code  VARCHAR(20)  NOT NULL,
    detail_name  VARCHAR(100) NOT NULL,
    description  VARCHAR(500),
    use_yn       CHAR(1)      NOT NULL DEFAULT 'Y',
    sort_order   INTEGER      NOT NULL DEFAULT 0,
    remark       VARCHAR(500),
    del_yn       CHAR(1)      NOT NULL DEFAULT 'N',
    del_type     CHAR(1),
    deleted_at   TIMESTAMPTZ,
    deleted_by   VARCHAR(20),
    created_by   VARCHAR(20)  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_by   VARCHAR(20)  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_code_detail PRIMARY KEY (detail_id),
    CONSTRAINT fk_code_detail_group FOREIGN KEY (group_id)
        REFERENCES code_group (group_id) ON DELETE RESTRICT,
    CONSTRAINT uk_code_detail_code UNIQUE (group_id, detail_code),
    CONSTRAINT ck_code_detail_code CHECK (detail_code ~ '^[A-Z0-9_]{1,20}$'),
    CONSTRAINT ck_code_detail_name CHECK (length(btrim(detail_name)) > 0),
    CONSTRAINT ck_code_detail_use_yn CHECK (use_yn IN ('Y','N')),
    CONSTRAINT ck_code_detail_sort CHECK (sort_order BETWEEN 0 AND 9999),
    CONSTRAINT ck_code_detail_del_yn CHECK (del_yn IN ('Y','N')),
    CONSTRAINT ck_code_detail_del_info CHECK (
        (del_yn = 'N' AND del_type IS NULL AND deleted_at IS NULL AND deleted_by IS NULL) OR
        (del_yn = 'Y' AND del_type IS NOT NULL AND del_type IN ('S','G') AND deleted_at IS NOT NULL AND deleted_by IS NOT NULL))
);
CREATE INDEX ix_code_detail_group_list ON code_detail (group_id, del_yn, sort_order, detail_code);

-- 계정 (REQ-011, REQ-012, REQ-014) — Q34 (B), AQ-10/11/12 (A) 반영 확정
CREATE TABLE account (
    account_id          BIGINT GENERATED ALWAYS AS IDENTITY,
    login_id            VARCHAR(20)  NOT NULL,
    password_hash       VARCHAR(255) NOT NULL,
    pw_change_required  CHAR(1)      NOT NULL DEFAULT 'N',
    pw_changed_at       TIMESTAMPTZ,
    credential_version  INTEGER      NOT NULL DEFAULT 0,
    created_by          VARCHAR(20)  NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_by          VARCHAR(20)  NOT NULL,
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_account PRIMARY KEY (account_id),
    CONSTRAINT uk_account_login_id UNIQUE (login_id),
    CONSTRAINT ck_account_login_id CHECK (login_id ~ '^[a-z0-9]{4,20}$'),
    CONSTRAINT ck_account_pw_change CHECK (pw_change_required IN ('Y','N'))
);
```
- 감사 컬럼 `*_by` 길이 20은 로그인 아이디 최대 길이(DEC-022)와 예약값 `#SYSTEM`을 수용한다.
- `#SYSTEM`은 `ck_account_login_id`에 의해 계정으로 만들 수 없다.
- `ck_code_detail_del_info` 삭제 분기의 `del_type IS NOT NULL`은 생략할 수 없다(DEC-040, REQ-004-1, REQ-004-2, REQ-005). `del_type`이 NULL이면 `del_type IN ('S','G')`가 UNKNOWN이 되고, CHECK는 UNKNOWN인 행을 통과시킨다.

---

## 5. 주요 데이터 조작 규칙 요약 (상세: ARCHITECTURE.md 6절)
| 처리 | code_group | code_detail |
|---|---|---|
| 그룹 삭제 | del_yn=Y, deleted_* 기록 | 해당 그룹의 del_yn=N 행만 → del_yn=Y, del_type=G, 같은 deleted_* |
| 상세 삭제 | - | del_yn=Y, del_type=S, deleted_* |
| 그룹 복원(팝업) | del_yn=N, deleted_* NULL, updated_* 갱신 | del_type=G 행만 복원(updated_* 갱신) |
| 그룹 재등록 복원 | 위 + 입력값으로 속성 덮어쓰기 | 위와 같음 |
| 상세 복원(팝업/재등록) | 그룹이 del_yn=N일 때만 | del_yn=N, del_type NULL, deleted_* NULL, updated_* 갱신(재등록은 속성 덮어쓰기) |

- 계정(`account`)의 비밀번호 관련 갱신 규칙은 3.3.1절 표.

## 6. PM 승인 결과
| No | 항목 | 결과 | DEC |
|---|---|---|---|
| DB-1 | 3개 테이블 구조·DDL(4절) | 승인. 이후 `ck_code_detail_del_info` 삭제 분기 수정 승인 | DEC-034, DEC-040 |
| DB-2 | 유일성 방식 2.1 (A) / 연동 삭제 구분 2.2 (A) | 승인 | DEC-034 |
| DB-3 | 문자열 길이(코드명 100, 설명·비고 500), 정렬순서 0~9999·기본 0 | 승인 | DEC-034, DEC-036 (AQ-15, AQ-16) |
| Q34 | 비밀번호 변경 강제 적용 대상 | (B) — 스키마 변경 없이 `pw_change_required` 설정 시점 추가(3.3.1) | DEC-037 (CR-001) |
| AQ-10 | 아이디 대소문자 | 구분 안 함, 소문자 저장(`ck_account_login_id`) | DEC-036 |
| AQ-11 | 계정 삭제 방식 | 물리 삭제(아이디 재등록 가능) | DEC-036 |
| AQ-12 | 계정 삭제·타인 비밀번호 변경 시 기존 세션 | 즉시 무효(`credential_version`) | DEC-036 |
| AQ-17 | 삭제자·삭제일시 | 기록·팝업 표시(`deleted_by`, `deleted_at`) | DEC-036 |

## 7. REQ-014(CR-002) 스키마 영향 분석
| 필요한 데이터 처리 | 사용 컬럼(기존) | 스키마 변경 |
|---|---|---|
| 지정 계정 식별 | `login_id`(UK) | 없음 |
| 비밀번호 재지정 | `password_hash` | 없음 |
| 다음 로그인 시 변경 강제 | `pw_change_required = 'Y'` | 없음 |
| 기존 로그인 세션 무효 | `credential_version + 1` | 없음 |
| 감사정보 | `updated_by = '#SYSTEM'`, `updated_at`, `pw_changed_at` | 없음 |
| 복구 실행 기록(누가·언제·어느 서버에서) | DB가 아닌 애플리케이션 감사 로그(ARCHITECTURE 5.7, 8절) | 없음 |

- 결론: **REQ-014는 스키마 변경 없이 구현한다.** 따라서 DEC-034 (*26)의 "스키마 변경 시 별도 PM 승인" 대상이 아니다.
- 복구 이력을 DB에 남기는 방식(예: 복구 이력 테이블, `account`에 복구 일시 컬럼)은 스키마 변경이므로 채택하지 않았다. 필요하면 CR로 요청한다.

## 변경 이력
| 일자 | 내용 | 작성 | 승인 |
|---|---|---|---|
| 2026-12-10 | 최초 작성(안) | AA | - |
| 2026-12-10 | 승인 확정 반영: 문서 상태 "승인", 기준 v1.1, `account` 확정(Q34 (B) — 3.3.1 갱신 규칙 표 추가, AQ-10 소문자 CHECK, AQ-11 물리 삭제, AQ-12 `credential_version`), AQ-15·16·17 확정 표기, `#SYSTEM` 적용 범위에 REQ-014 추가, 6절 승인 결과, 7절 REQ-014 스키마 영향 분석(변경 없음). DDL 본문 변경 없음 | AA | DEC-034, DEC-036, DEC-037, DEC-038, DEC-039 |
| 2026-12-10 | DDL 결함 수정(RV-001-1): 4절 `ck_code_detail_del_info` 삭제 분기에 `del_type IS NOT NULL AND` 추가, 3.2절 `del_type` 설명·4절 주석·6절 DB-1 갱신. 그 밖의 스키마 변경 없음. 새 버전 스크립트 없이 `V1__init_schema.sql`을 직접 수정한다(TECH_STACK 8.2의 1회 예외, V1 커밋 전 반영 — 담당 개발자1) | AA | DEC-040 |
