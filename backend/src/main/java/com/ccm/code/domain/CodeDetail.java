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
 * 상세코드 (DB_DESIGN 3.2). 단건 상태 전이는 이 클래스의 메서드로 한다(TASK-010).
 * 그룹 연쇄 삭제·복원은 {@code CodeDetailRepository}의 벌크 UPDATE가 맡는다(TASK-009).
 */
@Entity
@Table(name = "code_detail")
public class CodeDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "detail_id")
    private Long id;

    @Column(name = "group_id", nullable = false, updatable = false)
    private Long groupId;

    @Column(name = "detail_code", nullable = false, length = 20, updatable = false)
    private String detailCode;

    @Column(name = "detail_name", nullable = false, length = 100)
    private String detailName;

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

    @Convert(converter = DeleteTypeConverter.class)
    @Column(name = "del_type", length = 1)
    private DeleteType deleteType;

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

    protected CodeDetail() {}

    public static CodeDetail create(
            Long groupId, String detailCode, String detailName, String description, boolean use, int sortOrder,
            String remark, String actor, OffsetDateTime now) {
        CodeDetail d = new CodeDetail();
        d.groupId = groupId;
        d.detailCode = detailCode;
        d.detailName = detailName;
        d.description = description;
        d.use = use;
        d.sortOrder = sortOrder;
        d.remark = remark;
        d.deleted = false;
        d.createdBy = actor;
        d.createdAt = now;
        d.updatedBy = actor;
        d.updatedAt = now;
        return d;
    }

    /** 수정 API(API-09): 전체 덮어쓰기, 수정자·수정일시 갱신. 코드값은 바꾸지 않는다. */
    public void overwrite(
            String detailName, String description, boolean use, int sortOrder, String remark, String actor,
            OffsetDateTime now) {
        applyAttributes(detailName, description, use, sortOrder, remark);
        touch(actor, now);
    }

    /** 개별 삭제(API-10): {@code del_type='S'}와 삭제 정보만 기록하고 수정자·수정일시는 바꾸지 않는다(AQ-20). */
    public void delete(String actor, OffsetDateTime now) {
        this.deleted = true;
        this.deleteType = DeleteType.SINGLE;
        this.deletedBy = actor;
        this.deletedAt = now;
    }

    /** 재등록 복원(API-08, DEC-024): 입력값으로 덮어쓰고 복원. 등록자·등록일시 유지, 수정자·수정일시 갱신. */
    public void restoreByReregistration(
            String detailName, String description, boolean use, int sortOrder, String remark, String actor,
            OffsetDateTime now) {
        applyAttributes(detailName, description, use, sortOrder, remark);
        this.deleted = false;
        this.deleteType = null;
        this.deletedAt = null;
        this.deletedBy = null;
        touch(actor, now);
    }

    private void applyAttributes(String detailName, String description, boolean use, int sortOrder, String remark) {
        this.detailName = detailName;
        this.description = description;
        this.use = use;
        this.sortOrder = sortOrder;
        this.remark = remark;
    }

    private void touch(String actor, OffsetDateTime now) {
        this.updatedBy = actor;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public Long getGroupId() { return groupId; }
    public String getDetailCode() { return detailCode; }
    public String getDetailName() { return detailName; }
    public String getDescription() { return description; }
    public boolean isUse() { return use; }
    public int getSortOrder() { return sortOrder; }
    public String getRemark() { return remark; }
    public boolean isDeleted() { return deleted; }
    public DeleteType getDeleteType() { return deleteType; }
    public OffsetDateTime getDeletedAt() { return deletedAt; }
    public String getDeletedBy() { return deletedBy; }
    public String getCreatedBy() { return createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public String getUpdatedBy() { return updatedBy; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
