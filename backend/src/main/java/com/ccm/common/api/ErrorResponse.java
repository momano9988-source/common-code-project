package com.ccm.common.api;

import com.ccm.common.error.ErrorCode;
import java.util.List;

/**
 * 오류 응답 공통 포맷 (API_SPEC 1.4). 해당 없는 필드는 {@code null}로 출력한다(필드는 항상 5개).
 */
public record ErrorResponse(Body error) {

    public record Body(
            String code, String message, List<FieldErrorItem> fieldErrors, List<?> details, String traceId) {}

    public record FieldErrorItem(String field, String reason) {}

    public static ErrorResponse of(ErrorCode code) {
        return new ErrorResponse(new Body(code.name(), code.getMessage(), null, null, null));
    }

    public static ErrorResponse of(ErrorCode code, List<?> details) {
        return new ErrorResponse(new Body(code.name(), code.getMessage(), null, details, null));
    }

    public static ErrorResponse validation(List<FieldErrorItem> fieldErrors) {
        ErrorCode code = ErrorCode.VALIDATION_FAILED;
        return new ErrorResponse(new Body(code.name(), code.getMessage(), fieldErrors, null, null));
    }

    public static ErrorResponse internal(String traceId) {
        ErrorCode code = ErrorCode.INTERNAL_ERROR;
        return new ErrorResponse(new Body(code.name(), code.getMessage(), null, null, traceId));
    }
}
