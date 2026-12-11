package com.ccm.common.api;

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

/** 페이지 크기 허용값(10, 20, 50 - DEC-035 SC-4) 검사. null은 통과시킨다(기본값 적용은 {@link PageQuery}). */
@Documented
@Constraint(validatedBy = ValidPageSize.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPageSize {

    String message() default ValidationMessages.PAGE;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidPageSize, Integer> {
        @Override
        public boolean isValid(Integer value, ConstraintValidatorContext context) {
            return value == null || PageQuery.ALLOWED_SIZES.contains(value);
        }
    }
}
