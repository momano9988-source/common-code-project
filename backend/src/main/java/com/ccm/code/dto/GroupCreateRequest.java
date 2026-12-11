package com.ccm.code.dto;

import com.ccm.common.error.ValidationMessages;
import com.ccm.common.util.InputNormalizer;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 그룹코드 등록 요청 (API-03). 정규화(앞뒤 공백 제거·코드 대문자)는 생성 시점에 한 뒤 검증한다.
 * {@code useYn}은 허용값 위반이 VALIDATION_FAILED가 되도록 문자열로 받는다.
 */
public record GroupCreateRequest(
        @NotEmpty(message = ValidationMessages.REQUIRED)
                @Pattern(regexp = "^([A-Z0-9_]{1,20})?$", message = ValidationMessages.CODE_FORMAT) String groupCode,
        @NotBlank(message = ValidationMessages.REQUIRED) @Size(max = 100, message = ValidationMessages.LENGTH_100)
                String groupName,
        @Size(max = 500, message = ValidationMessages.LENGTH_500) String description,
        @NotEmpty(message = ValidationMessages.REQUIRED) @Pattern(regexp = "^([YN])?$", message = ValidationMessages.USE_YN)
                String useYn,
        @ValidSortOrder BigDecimal sortOrder,
        @Size(max = 500, message = ValidationMessages.LENGTH_500) String remark) {

    public GroupCreateRequest {
        groupCode = InputNormalizer.code(groupCode);
        groupName = InputNormalizer.text(groupName);
        description = InputNormalizer.optionalText(description);
        remark = InputNormalizer.optionalText(remark);
    }

    public boolean use() {
        return "Y".equals(useYn);
    }

    public int sortOrderValue() {
        return ValidSortOrder.Validator.toInt(sortOrder);
    }
}
