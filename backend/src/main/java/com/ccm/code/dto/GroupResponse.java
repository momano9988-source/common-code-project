package com.ccm.code.dto;

import com.ccm.code.domain.CodeGroup;
import com.ccm.common.config.ClockConfig;
import java.time.OffsetDateTime;

/** 공통 객체 {@code CodeGroup} (API_SPEC 3절). 시각은 Asia/Seoul 오프셋. */
public record GroupResponse(
        String groupCode,
        String groupName,
        String description,
        String useYn,
        int sortOrder,
        String remark,
        long detailCount,
        String createdBy,
        OffsetDateTime createdAt,
        String updatedBy,
        OffsetDateTime updatedAt) {

    public static GroupResponse of(CodeGroup g, long detailCount) {
        return new GroupResponse(
                g.getGroupCode(), g.getGroupName(), g.getDescription(), g.isUse() ? "Y" : "N", g.getSortOrder(),
                g.getRemark(), detailCount, g.getCreatedBy(), seoul(g.getCreatedAt()), g.getUpdatedBy(),
                seoul(g.getUpdatedAt()));
    }

    private static OffsetDateTime seoul(OffsetDateTime value) {
        return value.atZoneSameInstant(ClockConfig.ZONE).toOffsetDateTime();
    }
}
