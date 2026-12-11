package com.ccm.code.dto;

import java.util.List;

/** API-06 {@code data} — 페이징 없는 전체 목록. */
public record DetailListResponse(List<DetailResponse> items) {}
