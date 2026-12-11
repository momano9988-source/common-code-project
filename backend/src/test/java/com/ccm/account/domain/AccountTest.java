package com.ccm.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** DB_DESIGN 3.3.1 표의 행별 컬럼 변화를 대조한다. 해시 값은 의미 없는 자리표시 문자열이다. */
class AccountTest {

    private static final OffsetDateTime T0 = OffsetDateTime.parse("2026-12-10T10:00:00+09:00");
    private static final OffsetDateTime T1 = OffsetDateTime.parse("2026-12-11T11:00:00+09:00");

    private static Account account(String actor) {
        return Account.create("user01", "placeholder-hash-0", actor, T0);
    }

    @Test
    @DisplayName("REQ-012 생성(초기 admin): 변경 필요 Y, 버전 0, 설정일시·감사 = #SYSTEM")
    void 초기_admin_생성() {
        Account a = Account.create("admin", "placeholder-hash-0", "#SYSTEM", T0);

        assertThat(a.isPasswordChangeRequired()).isTrue();
        assertThat(a.getCredentialVersion()).isZero();
        assertThat(a.getPasswordChangedAt()).isEqualTo(T0);
        assertThat(a.getCreatedBy()).isEqualTo("#SYSTEM");
        assertThat(a.getUpdatedBy()).isEqualTo("#SYSTEM");
        assertThat(a.getCreatedAt()).isEqualTo(T0);
        assertThat(a.getUpdatedAt()).isEqualTo(T0);
        assertThat(a.getLoginId()).isEqualTo("admin");
        assertThat(a.getPasswordHash()).isEqualTo("placeholder-hash-0");
    }

    @Test
    @DisplayName("REQ-011 생성(API-20): 등록 관리자가 created_by·updated_by, 변경 필요 Y, 버전 0")
    void 관리자_등록_생성() {
        Account a = account("admin");

        assertThat(a.isPasswordChangeRequired()).isTrue();
        assertThat(a.getCredentialVersion()).isZero();
        assertThat(a.getCreatedBy()).isEqualTo("admin");
        assertThat(a.getUpdatedBy()).isEqualTo("admin");
    }

    @Test
    @DisplayName("REQ-012 본인 변경: 변경 필요 N, 버전 +1, 설정일시 갱신, 수정자 = 본인, 등록 정보 유지")
    void 본인_변경() {
        Account a = account("admin");

        a.changePasswordBySelf("placeholder-hash-1", T1);

        assertThat(a.isPasswordChangeRequired()).isFalse();
        assertThat(a.getCredentialVersion()).isEqualTo(1);
        assertThat(a.getPasswordChangedAt()).isEqualTo(T1);
        assertThat(a.getUpdatedBy()).isEqualTo("user01");
        assertThat(a.getUpdatedAt()).isEqualTo(T1);
        assertThat(a.getPasswordHash()).isEqualTo("placeholder-hash-1");
        assertThat(a.getCreatedBy()).isEqualTo("admin");
        assertThat(a.getCreatedAt()).isEqualTo(T0);
    }

    @Test
    @DisplayName("REQ-011 타인 변경: 변경 필요 Y, 버전 +1, 설정일시 갱신, 수정자 = 변경한 관리자")
    void 타인_변경() {
        Account a = account("admin");
        a.changePasswordBySelf("placeholder-hash-1", T0);

        a.changePasswordByOther("placeholder-hash-2", "manager1", T1);

        assertThat(a.isPasswordChangeRequired()).isTrue();
        assertThat(a.getCredentialVersion()).isEqualTo(2);
        assertThat(a.getPasswordChangedAt()).isEqualTo(T1);
        assertThat(a.getUpdatedBy()).isEqualTo("manager1");
        assertThat(a.getUpdatedAt()).isEqualTo(T1);
        assertThat(a.getPasswordHash()).isEqualTo("placeholder-hash-2");
        assertThat(a.getCreatedBy()).isEqualTo("admin");
    }

    @Test
    @DisplayName("REQ-014 복구 재지정: 변경 필요 Y, 버전 +1, 수정자 = #SYSTEM, created_* 유지")
    void 복구_재지정() {
        Account a = account("admin");

        a.resetPasswordByRecovery("placeholder-hash-3", T1);

        assertThat(a.isPasswordChangeRequired()).isTrue();
        assertThat(a.getCredentialVersion()).isEqualTo(1);
        assertThat(a.getPasswordChangedAt()).isEqualTo(T1);
        assertThat(a.getUpdatedBy()).isEqualTo("#SYSTEM");
        assertThat(a.getUpdatedAt()).isEqualTo(T1);
        assertThat(a.getCreatedBy()).isEqualTo("admin");
        assertThat(a.getCreatedAt()).isEqualTo(T0);
    }

    @Test
    @DisplayName("REQ-012 변경할 때마다 인증정보 버전이 1씩 증가한다")
    void 버전은_변경마다_증가한다() {
        Account a = account("admin");

        a.changePasswordBySelf("placeholder-hash-1", T1);
        a.changePasswordByOther("placeholder-hash-2", "admin", T1);
        a.resetPasswordByRecovery("placeholder-hash-3", T1);

        assertThat(a.getCredentialVersion()).isEqualTo(3);
    }
}
