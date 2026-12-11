package com.ccm.account.dto;

import com.ccm.account.domain.Account;
import com.ccm.common.config.ClockConfig;
import java.time.OffsetDateTime;

/** 공통 객체 {@code Account} (API_SPEC 7절). 비밀번호·해시는 포함하지 않는다. 시각은 Asia/Seoul 오프셋. */
public record AccountResponse(
        String loginId,
        boolean self,
        boolean passwordChangeRequired,
        String createdBy,
        OffsetDateTime createdAt,
        String updatedBy,
        OffsetDateTime updatedAt) {

    public static AccountResponse of(Account a, String currentLoginId) {
        return new AccountResponse(
                a.getLoginId(), a.getLoginId().equals(currentLoginId), a.isPasswordChangeRequired(),
                a.getCreatedBy(), seoul(a.getCreatedAt()), a.getUpdatedBy(), seoul(a.getUpdatedAt()));
    }

    private static OffsetDateTime seoul(OffsetDateTime value) {
        return value.atZoneSameInstant(ClockConfig.ZONE).toOffsetDateTime();
    }
}
