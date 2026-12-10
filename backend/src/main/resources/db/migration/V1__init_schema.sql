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
