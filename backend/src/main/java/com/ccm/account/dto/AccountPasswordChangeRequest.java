package com.ccm.account.dto;

import com.ccm.common.error.ValidationMessages;
import jakarta.validation.constraints.NotEmpty;

/**
 * 계정 비밀번호 변경 요청 (API-21). {@code currentPassword}는 대상이 본인일 때만 필수이므로 어노테이션이 아니라
 * 서비스가 검사한다. 새 비밀번호 규칙은 처리 순서(현재 비밀번호 확인 → 규칙 → 동일 불허) 때문에 서비스가 검사한다.
 */
public record AccountPasswordChangeRequest(
        String currentPassword, @NotEmpty(message = ValidationMessages.REQUIRED) String newPassword) {}
