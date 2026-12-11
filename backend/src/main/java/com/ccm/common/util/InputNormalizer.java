package com.ccm.common.util;

import java.util.Locale;

/**
 * 입력 정규화 (API_SPEC 1.1). 요청 record의 compact constructor에서 호출해 검증 전에 정규화한다
 * (ARCHITECTURE 9절). 공백 제거는 탭·줄바꿈 등 유니코드 공백을 모두 제거한다(RV-001-4).
 */
public final class InputNormalizer {

    /** 코드값: 앞뒤 공백 제거 후 대문자 변환. null은 null. */
    public static String code(String value) {
        return value == null ? null : value.strip().toUpperCase(Locale.ROOT);
    }

    /** 코드명 등 필수 문자열: 앞뒤 공백 제거. null은 null. */
    public static String text(String value) {
        return value == null ? null : value.strip();
    }

    /** 설명·비고 등 선택 문자열: 앞뒤 공백 제거, 빈 문자열이면 null. */
    public static String optionalText(String value) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        return stripped.isEmpty() ? null : stripped;
    }

    private InputNormalizer() {}
}
