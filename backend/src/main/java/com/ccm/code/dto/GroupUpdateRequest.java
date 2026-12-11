package com.ccm.code.dto;

import com.ccm.common.error.ValidationMessages;
import com.ccm.common.util.InputNormalizer;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** 그룹코드 수정 요청 (API-04). {@code groupCode} 필드가 없다 — 본문에 있어도 무시한다(DEC-006). */
public record GroupUpdateRequest(
        @NotBlank(message = ValidationMessages.REQUIRED) @Size(max = 100, message = ValidationMessages.LENGTH_100)
                String groupName,
        @Size(max = 500, message = ValidationMessages.LENGTH_500) String description,
        @NotEmpty(message = ValidationMessages.REQUIRED) @Pattern(regexp = "^([YN])?$", message = ValidationMessages.USE_YN)
                String useYn,
        @ValidSortOrder BigDecimal sortOrder,
        @Size(max = 500, message = ValidationMessages.LENGTH_500) String remark) {

    public GroupUpdateRequest {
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
