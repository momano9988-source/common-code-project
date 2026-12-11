package com.ccm.code.repository;

import com.ccm.code.domain.CodeGroup;

/** 목록 한 행: 그룹과 사용 중 상세코드 수(같은 쿼리의 서브쿼리 — N+1 없음). */
public record GroupWithDetailCount(CodeGroup group, long detailCount) {}
