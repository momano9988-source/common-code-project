package com.ccm.account.domain;

import com.ccm.common.audit.SystemUser;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.type.YesNoConverter;

/**
 * 계정 (DB_DESIGN 3.3). 비밀번호 관련 컬럼은 3.3.1 표의 행별 도메인 메서드로만 바꾼다.
 *
 * <pre>
 * 처리                  pw_change_required  credential_version  pw_changed_at  updated_by
 * create (초기 admin/API-20)  Y                0                   now            생성자(created_by 동일)
 * changePasswordBySelf        N                +1                  now            본인
 * changePasswordByOther       Y                +1                  now            변경 관리자
 * resetPasswordByRecovery     Y                +1                  now            #SYSTEM (created_* 유지)
 * </pre>
 *
 * 해시는 호출자가 {@code PasswordEncoder}로 만들어 넘긴다(평문은 이 클래스에 들어오지 않는다).
 */
@Entity
@Table(name = "account")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "account_id")
    private Long id;

    @Column(name = "login_id", nullable = false, length = 20, updatable = false)
    private String loginId;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "pw_change_required", nullable = false, length = 1)
    private boolean passwordChangeRequired;

    @Column(name = "pw_changed_at")
    private OffsetDateTime passwordChangedAt;

    @Column(name = "credential_version", nullable = false)
    private int credentialVersion;

    @Column(name = "created_by", nullable = false, length = 20, updatable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_by", nullable = false, length = 20)
    private String updatedBy;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected Account() {}

    /**
     * 계정 생성. 초기 admin은 {@code actor = SystemUser.ID}, API-20은 등록한 관리자 아이디.
     * 항상 비밀번호 변경 필요(Y), 인증정보 버전 0.
     */
    public static Account create(String loginId, String passwordHash, String actor, OffsetDateTime now) {
        Account account = new Account();
        account.loginId = loginId;
        account.passwordHash = passwordHash;
        account.passwordChangeRequired = true;
        account.credentialVersion = 0;
        account.passwordChangedAt = now;
        account.createdBy = actor;
        account.createdAt = now;
        account.updatedBy = actor;
        account.updatedAt = now;
        return account;
    }

    /** 본인 비밀번호 변경(API-18, API-21 본인): 변경 필요 해제(N), 버전 +1, 수정자 = 본인. */
    public void changePasswordBySelf(String newPasswordHash, OffsetDateTime now) {
        applyPasswordChange(newPasswordHash, false, loginId, now);
    }

    /** 다른 계정 비밀번호 변경(API-21 타인): 변경 필요(Y), 버전 +1, 수정자 = 변경한 관리자. */
    public void changePasswordByOther(String newPasswordHash, String adminLoginId, OffsetDateTime now) {
        applyPasswordChange(newPasswordHash, true, adminLoginId, now);
    }

    /** 복구 기동 모드 재지정(REQ-014): 변경 필요(Y), 버전 +1, 수정자 = #SYSTEM. 등록 정보는 유지. */
    public void resetPasswordByRecovery(String newPasswordHash, OffsetDateTime now) {
        applyPasswordChange(newPasswordHash, true, SystemUser.ID, now);
    }

    private void applyPasswordChange(String newPasswordHash, boolean changeRequired, String actor, OffsetDateTime now) {
        this.passwordHash = newPasswordHash;
        this.passwordChangeRequired = changeRequired;
        this.credentialVersion = this.credentialVersion + 1;
        this.passwordChangedAt = now;
        this.updatedBy = actor;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getLoginId() {
        return loginId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isPasswordChangeRequired() {
        return passwordChangeRequired;
    }

    public OffsetDateTime getPasswordChangedAt() {
        return passwordChangedAt;
    }

    public int getCredentialVersion() {
        return credentialVersion;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
