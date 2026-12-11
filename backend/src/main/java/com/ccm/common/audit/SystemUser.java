package com.ccm.common.audit;

/**
 * 시스템 처리(초기 admin 생성, 복구 기동 모드)의 감사 컬럼 예약값 (API_SPEC 1.1, DB_DESIGN 4절).
 * 아이디 규칙({@code ^[a-z0-9]{4,20}$})에 맞지 않아 계정으로 만들 수 없다.
 */
public final class SystemUser {

    public static final String ID = "#SYSTEM";

    private SystemUser() {}
}
