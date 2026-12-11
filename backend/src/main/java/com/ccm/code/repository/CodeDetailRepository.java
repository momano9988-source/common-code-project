package com.ccm.code.repository;

import com.ccm.code.domain.CodeDetail;
import com.ccm.code.domain.DeleteType;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** 상세코드 저장소. 벌크 UPDATE는 실행 전 flush, 실행 후 영속성 컨텍스트 clear(ARCHITECTURE 6.1). */
public interface CodeDetailRepository extends JpaRepository<CodeDetail, Long> {

    /** 그룹의 사용 중(삭제 제외) 상세코드 수. */
    long countByGroupIdAndDeletedFalse(Long groupId);

    /** API-06: 그룹의 삭제되지 않은 상세 전체(사용·미사용 모두), 정렬순서 → 상세코드 순. */
    List<CodeDetail> findByGroupIdAndDeletedFalseOrderBySortOrderAscDetailCodeAsc(Long groupId);

    /** 삭제 여부와 무관하게 (그룹, 상세코드)로 행 잠금 조회({@code SELECT ... FOR UPDATE}). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from CodeDetail d where d.groupId = :groupId and d.detailCode = :detailCode")
    Optional<CodeDetail> findByGroupIdAndDetailCodeForUpdate(
            @Param("groupId") Long groupId, @Param("detailCode") String detailCode);

    /** 삭제되지 않은 상세 단건 조회. */
    Optional<CodeDetail> findByGroupIdAndDetailCodeAndDeletedFalse(Long groupId, String detailCode);

    /**
     * 그룹 삭제 연쇄(6.4): 사용 중 상세만 {@code del_type='G'}로 논리 삭제한다. 이미 삭제된 {@code S}는 건드리지 않고
     * {@code updated_*}도 바꾸지 않는다.
     *
     * @return 삭제된 건수
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update CodeDetail d
               set d.deleted = true, d.deleteType = :type, d.deletedAt = :now, d.deletedBy = :actor
             where d.groupId = :groupId and d.deleted = false
            """)
    int cascadeDelete(
            @Param("groupId") Long groupId, @Param("type") DeleteType type, @Param("actor") String actor,
            @Param("now") OffsetDateTime now);

    /**
     * 그룹 복원 연쇄(6.4, DEC-025): {@code del_type='G'}인 하위만 복원한다({@code S}는 삭제 유지).
     * 삭제 정보 초기화, 수정자·수정일시 갱신.
     *
     * @return 복원된 건수
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update CodeDetail d
               set d.deleted = false, d.deleteType = null, d.deletedAt = null, d.deletedBy = null,
                   d.updatedBy = :actor, d.updatedAt = :now
             where d.groupId = :groupId and d.deleted = true and d.deleteType = :type
            """)
    int restoreCascaded(
            @Param("groupId") Long groupId, @Param("type") DeleteType type, @Param("actor") String actor,
            @Param("now") OffsetDateTime now);
}
