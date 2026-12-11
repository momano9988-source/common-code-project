package com.ccm.account.dto;

/** 로그인·me·비밀번호 변경 응답의 {@code data} (API-15·17·18). */
public record AuthUserResponse(String loginId, boolean passwordChangeRequired) {}
