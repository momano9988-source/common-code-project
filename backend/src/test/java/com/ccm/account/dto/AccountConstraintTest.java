package com.ccm.account.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.ccm.account.service.LoginIdPolicy;
import com.ccm.common.error.ValidationMessages;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AccountConstraintTest {

    record Sample(
            @NotBlank(message = ValidationMessages.REQUIRED) @ValidLoginId String loginId,
            @NotEmpty(message = ValidationMessages.REQUIRED) @ValidPassword String password) {
        Sample {
            loginId = LoginIdPolicy.normalize(loginId);
        }
    }

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private List<String> reasons(Sample sample, String field) {
        return validator.validate(sample).stream()
                .filter(v -> v.getPropertyPath().toString().equals(field))
                .map(ConstraintViolation::getMessage)
                .toList();
    }

    @Test
    @DisplayName("REQ-011 정규화된 올바른 아이디·비밀번호는 위반이 없다")
    void 정상값은_통과한다() {
        Sample sample = new Sample("  User01 ", "a1" + "b".repeat(6));

        assertThat(validator.validate(sample)).isEmpty();
        assertThat(sample.loginId()).isEqualTo("user01");
    }

    @Test
    @DisplayName("REQ-011 형식 위반은 표준 문구 하나만 반환한다")
    void 형식_위반_문구() {
        Sample sample = new Sample("ab", "a1");

        assertThat(reasons(sample, "loginId")).containsExactly("영문과 숫자 4~20자로 입력하세요.");
        assertThat(reasons(sample, "password")).containsExactly("영문과 숫자를 포함하여 8~64자로 입력하세요. (영문·숫자·특수문자만 사용할 수 있습니다)");
    }

    @Test
    @DisplayName("REQ-011 빈 값·null은 '필수' 사유 하나만 반환한다(형식 사유와 중복되지 않음)")
    void 빈_값은_필수_사유_하나다() {
        assertThat(reasons(new Sample("   ", ""), "loginId")).containsExactly("필수 입력 항목입니다.");
        assertThat(reasons(new Sample("   ", ""), "password")).containsExactly("필수 입력 항목입니다.");
        assertThat(reasons(new Sample(null, null), "loginId")).containsExactly("필수 입력 항목입니다.");
        assertThat(reasons(new Sample(null, null), "password")).containsExactly("필수 입력 항목입니다.");
    }
}
