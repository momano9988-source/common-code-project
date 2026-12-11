package com.ccm.account.dto;

import com.ccm.account.service.LoginIdPolicy;
import com.ccm.common.error.ValidationMessages;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

/**
 * 계정 등록 요청 (API-20, DEC-012). 아이디는 생성 시점에 정규화(앞뒤 공백 제거·소문자)한 뒤 형식을 검증한다.
 * 비밀번호는 정규화하지 않는다.
 */
public record AccountCreateRequest(
        @NotBlank(message = ValidationMessages.REQUIRED) @ValidLoginId String loginId,
        @NotEmpty(message = ValidationMessages.REQUIRED) @ValidPassword String password) {

    public AccountCreateRequest {
        loginId = LoginIdPolicy.normalize(loginId);
    }
}
