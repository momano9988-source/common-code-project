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
 * 상세코드 (DB_DESIGN 3.2). TASK-009에서는 그룹 연쇄 삭제·복원(벌크 UPDATE)과 건수 조회에 쓰는 매핑이다.
 * 상세코드 단건 상태 전이 메서드는 TASK-010에서 추가한다.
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
