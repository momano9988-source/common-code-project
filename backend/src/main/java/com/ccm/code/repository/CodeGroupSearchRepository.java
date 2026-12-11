package com.ccm.code.repository;

import com.ccm.common.api.PageQuery;
import java.util.List;

/** 그룹 목록 검색 쿼리(API-01). */
public interface CodeGroupSearchRepository {

    /** 삭제 제외, 정렬 {@code sortOrder → groupCode}, 서버 페이징. */
    List<GroupWithDetailCount> search(GroupSearchCondition condition, PageQuery page);

    long count(GroupSearchCondition condition);
}
