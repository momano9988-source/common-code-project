package com.ccm.account.service;

import com.ccm.common.error.ValidationMessages;

/**
 * 비밀번호 규칙 (DEC-022, AQ-10, DEC-043, ARCHITECTURE 5.6).
 *
 * <ul>
 *   <li>허용 문자: ASCII 출력 가능 문자 0x21~0x7E만. 공백(0x20)·탭·줄바꿈 등 제어 문자·한글·이모지 등은 불허.
 *   <li>길이: 문자(코드 포인트) 수 8~64.
 *   <li>영문({@code A-Za-z}) 1자 이상, 숫자({@code 0-9}) 1자 이상.
 *   <li>정규화 없음(앞뒤 공백을 제거하지 않는다 - 공백이 있으면 위반).
 * </ul>
 *
 * <p>허용 문자가 1자 1바이트이므로 통과한 값은 최대 64바이트라 BCrypt 72바이트 제한에 걸리지 않는다.
 * 따라서 이 클래스는 반드시 인코딩 전에 호출한다.
 *
 * <p>API(18·20·21), 초기 admin 생성(5.3), 복구 기동 모드(5.7)가 모두 이 클래스 하나를 사용한다.
 * Bean Validation 제약({@code ValidPassword})도 내부에서 이 클래스를 호출한다(규칙 중복 구현 금지).
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 64;

    private static final int ASCII_PRINTABLE_FIRST = 0x21;
    private static final int ASCII_PRINTABLE_LAST = 0x7E;

    /** 위반 사유 문구(API_SPEC 2절 "비밀번호"). 어느 규칙을 위반해도 같은 문구 1개다. */
    public static final String VIOLATION_REASON = ValidationMessages.PASSWORD;

    /** 규칙을 만족하면 true. null·빈 값은 false. */
    public static boolean isSatisfiedBy(String password) {
        if (password == null) {
            return false;
        }
        int length = password.codePointCount(0, password.length());
        if (length < MIN_LENGTH || length > MAX_LENGTH) {
            return false;
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (c < ASCII_PRINTABLE_FIRST || c > ASCII_PRINTABLE_LAST) {
                return false;
            }
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
                hasLetter = true;
            } else if (c >= '0' && c <= '9') {
                hasDigit = true;
            }
        }
        return hasLetter && hasDigit;
    }

    private PasswordPolicy() {}
}
