package com.ccm.code.dto;

import com.ccm.common.error.ValidationMessages;
import com.ccm.common.util.InputNormalizer;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** 상세코드 등록 요청 (API-08). 규칙은 그룹 등록(3.3절)과 같다. {@code useYn}은 문자열로 받아 검증한다. */
public record DetailCreateRequest(
        @NotEmpty(message = ValidationMessages.REQUIRED)
                @Pattern(regexp = "^([A-Z0-9_]{1,20})?$", message = ValidationMessages.CODE_FORMAT) String detailCode,
        @NotBlank(message = ValidationMessages.REQUIRED) @Size(max = 100, message = ValidationMessages.LENGTH_100)
                String detailName,
        @Size(max = 500, message = ValidationMessages.LENGTH_500) String description,
        @NotEmpty(message = ValidationMessages.REQUIRED) @Pattern(regexp = "^([YN])?$", message = ValidationMessages.USE_YN)
                String useYn,
        @ValidSortOrder BigDecimal sortOrder,
        @Size(max = 500, message = ValidationMessages.LENGTH_500) String remark) {

    public DetailCreateRequest {
        detailCode = InputNormalizer.code(detailCode);
        detailName = InputNormalizer.text(detailName);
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
