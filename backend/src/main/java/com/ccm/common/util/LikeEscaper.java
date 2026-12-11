package com.ccm.common.util;

/**
 * LIKE 검색어 이스케이프 (API_SPEC 3.1). {@code %}, {@code _}, 이스케이프 문자 자체를 문자 그대로
 * 검색하도록 변환한다. 쿼리에는 {@code ESCAPE '\'}를 함께 지정한다(PostgreSQL 기본 이스케이프 문자와 동일).
 */
public final class LikeEscaper {

    public static final char ESCAPE_CHAR = '\\';

    /** 와일드카드 문자를 이스케이프한 검색어(패턴 기호는 붙이지 않음). */
    public static String escape(String value) {
        StringBuilder sb = new StringBuilder(value.length() + 4);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == ESCAPE_CHAR || c == '%' || c == '_') {
                sb.append(ESCAPE_CHAR);
            }
            sb.append(c);
        }
        return sb.toString();
    }

    /** 부분 일치 패턴 {@code %검색어%}. */
    public static String contains(String value) {
        return "%" + escape(value) + "%";
    }

    private LikeEscaper() {}
}
