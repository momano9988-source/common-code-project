package com.ccm.account.service;

import com.ccm.common.error.ValidationMessages;

/**
 * 비밀번호 규칙 (DEC-022, AQ-10): 8~64자, 영문 1자 이상, 숫자 1자 이상.
 *
 * <p>API(18·20·21), 초기 admin 생성(5.3), 복구 기동 모드(5.7)가 모두 이 클래스 하나를 사용한다.
 * Bean Validation 제약({@code ValidPassword})도 내부에서 이 클래스를 호출한다(규칙 중복 구현 금지).
 *
 * <p>해석(설계 문언 그대로, AA 확인 요청 중): "영문" = {@code A-Z}/{@code a-z}, "숫자" = {@code 0-9},
 * 길이 = 문자(코드 포인트) 수, 그 외 문자는 제한하지 않는다. 다른 답이 오면 이 클래스만 수정한다.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 64;

    /** 위반 사유 문구(API_SPEC 2절 "비밀번호"). */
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
