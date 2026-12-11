package com.ccm.code.repository;

/**
 * 그룹 목록 검색 조건(정규화 완료). 값이 null이면 조건 없음이다. 텍스트 값은 이스케이프 전 원문이다.
 */
public record GroupSearchCondition(String groupCode, String groupName, String detailName, Boolean use) {}
