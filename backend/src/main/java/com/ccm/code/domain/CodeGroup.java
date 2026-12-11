package com.ccm.code.domain;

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
 * 그룹코드 (DB_DESIGN 3.1). 상태 전이는 이 클래스의 메서드로만 한다(ARCHITECTURE 6.2·6.4).
 *
 * <pre>
 * 처리                   del   deleted_*  updated_*          created_*
 * create                 N     NULL       actor/now          actor/now
 * overwrite(수정 API)     -     -          actor/now          유지
 * delete                 Y     actor/now  변경 안 함(AQ-20)   유지
 * restoreByReregistration N    NULL       actor/now + 입력값  유지(DEC-024)
 * restore(팝업 복원)       N     NULL       actor/now, 속성 유지  유지
 * </pre>
 */
@Entity
@Table(name = "code_group")
public class CodeGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "group_id")
    private Long id;

    @Column(name = "group_code", nullable = false, length = 20, updatable = false)
    private String groupCode;

    @Column(name = "group_name", nullable = false, length = 100)
    private String groupName;

    @Column(name = "description", length = 500)
    private String description;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "use_yn", nullable = false, length = 1)
    private boolean use;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "remark", length = 500)
    private String remark;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "del_yn", nullable = false, length = 1)
    private boolean deleted;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    @Column(name = "deleted_by", length = 20)
    private String deletedBy;

    @Column(name = "created_by", nullable = false, length = 20, updatable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_by", nullable = false, length = 20)
    private String updatedBy;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected CodeGroup() {}

    public static CodeGroup create(
            String groupCode, String groupName, String description, boolean use, int sortOrder, String remark,
            String actor, OffsetDateTime now) {
        CodeGroup g = new CodeGroup();
        g.groupCode = groupCode;
        g.applyAttributes(groupName, description, use, sortOrder, remark);
        g.deleted = false;
        g.createdBy = actor;
        g.createdAt = now;
        g.updatedBy = actor;
        g.updatedAt = now;
        return g;
    }

    /** 수정 API(API-04): 전체 덮어쓰기, 수정자·수정일시 갱신. 코드값은 바꾸지 않는다. */
    public void overwrite(
            String groupName, String description, boolean use, int sortOrder, String remark, String actor,
            OffsetDateTime now) {
        applyAttributes(groupName, description, use, sortOrder, remark);
        touch(actor, now);
    }

    /** 삭제(API-05): 삭제 정보만 기록하고 수정자·수정일시는 바꾸지 않는다. */
    public void delete(String actor, OffsetDateTime now) {
        this.deleted = true;
        this.deletedBy = actor;
        this.deletedAt = now;
    }

    /** 재등록 복원(API-03, DEC-024): 입력값으로 덮어쓰고 복원. 등록자·등록일시 유지, 수정자·수정일시 갱신. */
    public void restoreByReregistration(
            String groupName, String description, boolean use, int sortOrder, String remark, String actor,
            OffsetDateTime now) {
        applyAttributes(groupName, description, use, sortOrder, remark);
        clearDeletion();
        touch(actor, now);
    }

    /** 팝업 복원(API-13, TASK-011): 속성 유지, 수정자·수정일시 갱신. */
    public void restore(String actor, OffsetDateTime now) {
        clearDeletion();
        touch(actor, now);
    }

    private void applyAttributes(String groupName, String description, boolean use, int sortOrder, String remark) {
        this.groupName = groupName;
        this.description = description;
        this.use = use;
        this.sortOrder = sortOrder;
        this.remark = remark;
    }

    private void clearDeletion() {
        this.deleted = false;
        this.deletedAt = null;
        this.deletedBy = null;
    }

    private void touch(String actor, OffsetDateTime now) {
        this.updatedBy = actor;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public String getGroupCode() { return groupCode; }
    public String getGroupName() { return groupName; }
    public String getDescription() { return description; }
    public boolean isUse() { return use; }
    public int getSortOrder() { return sortOrder; }
    public String getRemark() { return remark; }
    public boolean isDeleted() { return deleted; }
    public OffsetDateTime getDeletedAt() { return deletedAt; }
    public String getDeletedBy() { return deletedBy; }
    public String getCreatedBy() { return createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public String getUpdatedBy() { return updatedBy; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
