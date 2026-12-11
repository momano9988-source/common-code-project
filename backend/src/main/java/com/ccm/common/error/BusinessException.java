package com.ccm.common.error;

import java.util.List;

/** 업무 규칙 위반. {@link GlobalExceptionHandler}가 {@link ErrorCode}의 상태·메시지로 응답한다. */
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final transient List<?> details;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, null);
    }

    /** @param details 일괄 복원 실패 대상 목록 등(API_SPEC 5.3·5.4). 없으면 null */
    public BusinessException(ErrorCode errorCode, List<?> details) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
        this.details = details;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public List<?> getDetails() {
        return details;
    }
}
