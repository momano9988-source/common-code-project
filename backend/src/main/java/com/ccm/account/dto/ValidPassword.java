package com.ccm.account.dto;

import com.ccm.account.service.PasswordPolicy;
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

/**
 * 비밀번호 규칙 제약. 규칙 본체는 {@link PasswordPolicy}다. null·빈 문자열은 통과시키므로 필수 여부는
 * {@code @NotEmpty(message = ValidationMessages.REQUIRED)}를 함께 지정한다(필드 오류 중복 방지).
 * 비밀번호는 공백을 제거하지 않는다.
 */
@Documented
@Constraint(validatedBy = ValidPassword.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPassword {

    String message() default ValidationMessages.PASSWORD;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidPassword, String> {
        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            return value == null || value.isEmpty() || PasswordPolicy.isSatisfiedBy(value);
        }
    }
}
