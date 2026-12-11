package com.ccm.account.service;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 아이디 정규화·형식 규칙 (ARCHITECTURE 5.6, AQ-10 (A)): 앞뒤 공백 제거 후 소문자 변환,
 * {@code ^[a-z0-9]{4,20}$}. 로그인·계정 등록·경로 변수({@code {loginId}})·복구 기동 모드가 공통으로 사용한다.
 */
public final class LoginIdPolicy {

    private static final Pattern FORMAT = Pattern.compile("^[a-z0-9]{4,20}$");

    /** 앞뒤 공백 제거 후 소문자 변환({@link Locale#ROOT}). null은 null. 형식 검증은 하지 않는다. */
    public static String normalize(String loginId) {
        return loginId == null ? null : loginId.strip().toLowerCase(Locale.ROOT);
    }

    /** 정규화된 아이디가 형식 규칙을 만족하면 true. */
    public static boolean isValidFormat(String normalizedLoginId) {
        return normalizedLoginId != null && FORMAT.matcher(normalizedLoginId).matches();
    }

    private LoginIdPolicy() {}
}
