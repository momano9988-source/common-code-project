package com.ccm.code.dto;

import com.ccm.code.domain.CodeDetail;
import com.ccm.common.config.ClockConfig;
import java.time.OffsetDateTime;

/** 공통 객체 {@code CodeDetail} (API_SPEC 4절). 시각은 Asia/Seoul 오프셋. */
public record DetailResponse(
        String groupCode,
        String detailCode,
        String detailName,
        String description,
        String useYn,
        int sortOrder,
        String remark,
        String createdBy,
        OffsetDateTime createdAt,
        String updatedBy,
        OffsetDateTime updatedAt) {

    public static DetailResponse of(CodeDetail d, String groupCode) {
        return new DetailResponse(
                groupCode, d.getDetailCode(), d.getDetailName(), d.getDescription(), d.isUse() ? "Y" : "N",
                d.getSortOrder(), d.getRemark(), d.getCreatedBy(), seoul(d.getCreatedAt()), d.getUpdatedBy(),
                seoul(d.getUpdatedAt()));
    }

    private static OffsetDateTime seoul(OffsetDateTime value) {
        return value.atZoneSameInstant(ClockConfig.ZONE).toOffsetDateTime();
    }
}
