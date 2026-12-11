package com.ccm.account.dto;

import com.ccm.common.error.ValidationMessages;
import jakarta.validation.constraints.NotEmpty;

/**
 * 본인 비밀번호 변경 요청 (API-18). 새 비밀번호 규칙({@code PasswordPolicy})은 처리 순서
 * (현재 비밀번호 확인 → 규칙 검증 → 동일 불허, ARCHITECTURE 5.4) 때문에 어노테이션이 아니라
 * {@code AuthService}가 현재 비밀번호 확인 뒤에 호출한다. 비밀번호는 공백을 제거하지 않는다.
 */
public record PasswordChangeRequest(
        @NotEmpty(message = ValidationMessages.REQUIRED) String currentPassword,
        @NotEmpty(message = ValidationMessages.REQUIRED) String newPassword) {}
