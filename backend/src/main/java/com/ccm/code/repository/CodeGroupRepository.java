package com.ccm.code.repository;

import com.ccm.code.domain.CodeGroup;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** 그룹코드 저장소. 호출한 Service 메서드의 트랜잭션 안에서 사용한다. */
public interface CodeGroupRepository extends JpaRepository<CodeGroup, Long>, CodeGroupSearchRepository {

    /** 삭제 여부와 무관하게 코드값으로 행 잠금 조회({@code SELECT ... FOR UPDATE}). 코드값은 전체 유일(DB_DESIGN 2.1). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from CodeGroup g where g.groupCode = :groupCode")
    Optional<CodeGroup> findByGroupCodeForUpdate(@Param("groupCode") String groupCode);

    /** 사용 중(삭제 제외) 그룹 조회. */
    Optional<CodeGroup> findByGroupCodeAndDeletedFalse(String groupCode);
}
