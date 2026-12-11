package com.ccm.code.dto;

import com.ccm.common.error.ValidationMessages;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.math.BigDecimal;

/**
 * 정렬순서: 0~9999 정수(AQ-15). null은 통과(생략·null이면 0). 소수(1.5)는 정수가 아니므로 위반이다 —
 * Jackson이 소수를 정수로 잘라 저장하지 않도록 요청 필드를 {@link BigDecimal}로 받아 이 제약으로 검증한다.
 */
@Documented
@Constraint(validatedBy = ValidSortOrder.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidSortOrder {

    String message() default ValidationMessages.SORT_ORDER;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    int MAX = 9999;

    class Validator implements ConstraintValidator<ValidSortOrder, BigDecimal> {
        /** 검증을 통과한 값을 int로 변환한다. null이면 0. */
        public static int toInt(BigDecimal value) {
            return value == null ? 0 : value.intValueExact();
        }

        @Override
        public boolean isValid(BigDecimal value, ConstraintValidatorContext context) {
            if (value == null) {
                return true;
            }
            if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(BigDecimal.valueOf(MAX)) > 0) {
                return false;
            }
            return value.signum() == 0 || value.stripTrailingZeros().scale() <= 0;
        }
    }
}
