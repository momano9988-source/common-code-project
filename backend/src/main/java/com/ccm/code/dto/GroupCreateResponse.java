package com.ccm.code.dto;

/** API-03 {@code data}. */
public record GroupCreateResponse(GroupResponse group, boolean restored, int restoredDetailCount) {}
