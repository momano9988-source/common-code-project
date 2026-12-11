package com.ccm.common.logging;

/** MDC 키 (ARCHITECTURE 8.1). 로그 패턴이 같은 이름을 참조한다. */
public final class MdcKeys {

    public static final String TRACE_ID = "traceId";
    public static final String LOGIN_ID = "loginId";
    /** 비로그인 상태의 {@code loginId} 표시값. */
    public static final String NO_LOGIN = "-";

    private MdcKeys() {}
}
