package com.ccm.common.error;

/**
 * 검증 사유({@code fieldErrors.reason}) 표준 문구 (API_SPEC 2절). Bean Validation 어노테이션의
 * {@code message}에 이 상수를 사용한다.
 */
public final class ValidationMessages {

    public static final String CODE_FORMAT = "영문 대문자, 숫자, 밑줄(_)만 20자 이내로 입력할 수 있습니다.";
    public static final String REQUIRED = "필수 입력 항목입니다.";
    public static final String LENGTH_100 = "100자 이내로 입력하세요.";
    public static final String LENGTH_500 = "500자 이내로 입력하세요.";
    public static final String SORT_ORDER = "0~9999 사이의 숫자를 입력하세요.";
    public static final String USE_YN = "Y 또는 N을 입력하세요.";
    public static final String LOGIN_ID = "영문과 숫자 4~20자로 입력하세요.";
    public static final String PASSWORD = "영문과 숫자를 포함하여 8~64자로 입력하세요. (영문·숫자·특수문자만 사용할 수 있습니다)";
    public static final String PAGE = "허용되지 않은 값입니다.";
    public static final String RESTORE_COUNT = "1~100건을 선택하세요.";

    /** 길이 사유 문구 "{n}자 이내로 입력하세요." (어노테이션 상수로 쓸 수 없는 값용). */
    public static String length(int max) {
        return max + "자 이내로 입력하세요.";
    }

    private ValidationMessages() {}
}
