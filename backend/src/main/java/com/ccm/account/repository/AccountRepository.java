package com.ccm.account.repository;

import com.ccm.account.domain.Account;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** 계정 저장소. 건수는 {@link #count()}를 사용한다. 호출한 Service 메서드의 트랜잭션 안에서 사용해야 한다. */
public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByLoginId(String loginId);

    /** 전체 목록(API-19), 아이디 오름차순. */
    List<Account> findAllByOrderByLoginIdAsc();

    /** {@code login_id}로 행 잠금 조회({@code SELECT ... FOR UPDATE}). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.loginId = :loginId")
    Optional<Account> findByLoginIdForUpdate(@Param("loginId") String loginId);

    /** 전체 계정 행 잠금 조회(계정 삭제 시 남은 계정 수 검사용, ARCHITECTURE 6.7). PK 오름차순으로 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a order by a.id asc")
    List<Account> findAllForUpdate();
}
