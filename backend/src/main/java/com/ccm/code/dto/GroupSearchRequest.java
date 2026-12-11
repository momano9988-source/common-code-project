package com.ccm.code.dto;

import com.ccm.code.repository.GroupSearchCondition;
import com.ccm.common.error.ValidationMessages;
import com.ccm.common.util.InputNormalizer;
import jakarta.validation.constraints.Pattern;

/**
 * 그룹 목록 검색 조건 쿼리 (API-01). 모든 필드는 문자열로 받는다 — {@code useYn}은 허용값 위반이
 * {@code BAD_REQUEST}가 아니라 {@code VALIDATION_FAILED}가 되도록 문자열로 받아 검증한다(API_SPEC 2절).
 * 앞뒤 공백 제거 후 빈 문자열은 조건 없음이다. 코드값은 대문자로 변환한다.
 */
public record GroupSearchRequest(
        String groupCode,
        String groupName,
        String detailName,
        @Pattern(regexp = "^([YN])?$", message = ValidationMessages.USE_YN) String useYn) {

    public GroupSearchRequest {
        groupCode = emptyToNull(InputNormalizer.code(groupCode));
        groupName = emptyToNull(InputNormalizer.text(groupName));
        detailName = emptyToNull(InputNormalizer.text(detailName));
    }

    public GroupSearchCondition toCondition() {
        Boolean use = (useYn == null || useYn.isEmpty()) ? null : "Y".equals(useYn);
        return new GroupSearchCondition(groupCode, groupName, detailName, use);
    }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}
