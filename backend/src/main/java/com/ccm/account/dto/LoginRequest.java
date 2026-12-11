package com.ccm.account.dto;

import com.ccm.account.service.LoginIdPolicy;
import tools.jackson.databind.annotation.JsonDeserialize;

/**
 * 로그인 요청 (API-15). 아이디는 앞뒤 공백 제거·소문자 변환만 하고 형식 규칙은 검증하지 않는다.
 * 비밀번호는 정규화·형식 검증을 하지 않는다. 빈 값 판정은 {@link #isLoginIdBlank()}, {@link #isPasswordBlank()}.
 */
public record LoginRequest(
        @JsonDeserialize(using = StrictStringDeserializer.class) String loginId,
        @JsonDeserialize(using = StrictStringDeserializer.class) String password) {

    public LoginRequest {
        loginId = LoginIdPolicy.normalize(loginId);
    }

    public boolean isLoginIdBlank() {
        return loginId == null || loginId.isEmpty();
    }

    public boolean isPasswordBlank() {
        return password == null || password.isEmpty();
    }
}
