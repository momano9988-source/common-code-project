package com.ccm.common.logging;

import java.util.UUID;
import org.slf4j.MDC;

/** 요청 추적 ID. 요청마다 {@link RequestLoggingFilter}가 생성해 MDC에 둔다. */
public final class TraceIds {

    public static String newId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    /** 현재 요청의 추적 ID. 요청 필터 밖(MDC 없음)이면 새로 만들어 MDC에 둔다. */
    public static String current() {
        String traceId = MDC.get(MdcKeys.TRACE_ID);
        if (traceId == null) {
            traceId = newId();
            MDC.put(MdcKeys.TRACE_ID, traceId);
        }
        return traceId;
    }

    private TraceIds() {}
}
