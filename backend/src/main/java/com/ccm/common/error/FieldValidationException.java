package com.ccm.common.error;

import com.ccm.common.api.ErrorResponse.FieldErrorItem;
import java.util.List;

/**
 * Bean Validation 어노테이션으로 표현할 수 없는 검증(처리 순서에 종속된 규칙, 조건부 필수 등)의 실패.
 * {@link GlobalExceptionHandler}가 400 {@code VALIDATION_FAILED} + {@code fieldErrors}로 변환한다.
 */
public class FieldValidationException extends RuntimeException {

    private final transient List<FieldErrorItem> fieldErrors;

    public FieldValidationException(List<FieldErrorItem> fieldErrors) {
        super("field validation failed");
        this.fieldErrors = List.copyOf(fieldErrors);
    }

    public FieldValidationException(String field, String reason) {
        this(List.of(new FieldErrorItem(field, reason)));
    }

    public List<FieldErrorItem> getFieldErrors() {
        return fieldErrors;
    }
}
