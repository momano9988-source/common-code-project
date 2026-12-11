package com.ccm.account.dto;

import java.util.List;

/** API-19 응답 {@code data} (API_SPEC 7.1): {@code { "items": Account[] }}. */
public record AccountListResponse(List<AccountResponse> items) {}
