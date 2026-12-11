package com.ccm.account.dto;

import com.ccm.account.service.LoginIdPolicy;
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
 * 아이디 형식 제약. {@link LoginIdPolicy#normalize}로 정규화된 값에 적용한다(요청 record의 compact
 * constructor에서 정규화). null·빈 문자열은 통과시키므로 필수 여부는
 * {@code @NotBlank(message = ValidationMessages.REQUIRED)}를 함께 지정한다.
 */
@Documented
@Constraint(validatedBy = ValidLoginId.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidLoginId {

    String message() default ValidationMessages.LOGIN_ID;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidLoginId, String> {
        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            return value == null || value.isEmpty() || LoginIdPolicy.isValidFormat(value);
        }
    }
}
