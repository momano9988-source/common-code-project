package com.ccm.account.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ccm.IntegrationTestSupport;
import com.ccm.account.domain.Account;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 커밋이 필요한 잠금 테스트가 있어 클래스 단위 롤백 대신 테스트마다 직접 정리한다. */
class AccountRepositoryTest extends IntegrationTestSupport {

    @Autowired
    private AccountRepository repository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PlatformTransactionManager txManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private Clock clock;

    private TransactionTemplate tx() {
        return new TransactionTemplate(txManager);
    }

    private String randomLoginId() {
        return "t" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    private String hash() {
        // 실행 시 생성한 임의 값을 인코딩한다(고정 비밀번호 문자열 없음).
        return passwordEncoder.encode("a1" + UUID.randomUUID());
    }

    private Account newAccount(String loginId) {
        return Account.create(loginId, hash(), "tester", OffsetDateTime.now(clock));
    }

    private void cleanUp(String... loginIds) {
        for (String id : loginIds) {
            jdbc.update("DELETE FROM account WHERE login_id = ?", id);
        }
    }

    @Test
    @DisplayName("REQ-012 PasswordEncoder는 {bcrypt} 접두어 해시를 만들고 matches로 검증한다")
    void 해시는_bcrypt_접두어다() {
        String raw = "a1" + UUID.randomUUID();
        String encoded = passwordEncoder.encode(raw);

        assertThat(encoded).startsWith("{bcrypt}");
        assertThat(passwordEncoder.matches(raw, encoded)).isTrue();
        assertThat(passwordEncoder.matches(raw + "x", encoded)).isFalse();
    }

    @Test
    @DisplayName("REQ-011 저장·조회: 컬럼 매핑(Y/N, 버전, 시각, 감사)이 DB와 일치하고 해시가 {bcrypt}로 시작한다")
    void 저장_조회() {
        String loginId = randomLoginId();
        try {
            tx().executeWithoutResult(s -> repository.save(newAccount(loginId)));

            tx().executeWithoutResult(s -> {
                Account found = repository.findByLoginId(loginId).orElseThrow();
                assertThat(found.getId()).isNotNull();
                assertThat(found.getPasswordHash()).startsWith("{bcrypt}");
                assertThat(found.isPasswordChangeRequired()).isTrue();
                assertThat(found.getCredentialVersion()).isZero();
                assertThat(found.getPasswordChangedAt()).isNotNull();
                assertThat(found.getCreatedBy()).isEqualTo("tester");
                assertThat(found.getUpdatedBy()).isEqualTo("tester");
            });

            String raw = jdbc.queryForObject(
                    "SELECT pw_change_required FROM account WHERE login_id = ?", String.class, loginId);
            assertThat(raw).isEqualTo("Y");
            assertThat(repository.findByLoginId("nobody" + loginId)).isEmpty();
        } finally {
            cleanUp(loginId);
        }
    }

    @Test
    @DisplayName("REQ-012 본인 변경 후 저장하면 DB에 pw_change_required=N, credential_version=1이 반영된다")
    void 변경_결과가_DB에_반영된다() {
        String loginId = randomLoginId();
        try {
            tx().executeWithoutResult(s -> repository.save(newAccount(loginId)));
            tx().executeWithoutResult(s -> repository
                    .findByLoginIdForUpdate(loginId)
                    .orElseThrow()
                    .changePasswordBySelf(hash(), OffsetDateTime.now(clock)));

            assertThat(jdbc.queryForObject(
                            "SELECT pw_change_required FROM account WHERE login_id = ?", String.class, loginId))
                    .isEqualTo("N");
            assertThat(jdbc.queryForObject(
                            "SELECT credential_version FROM account WHERE login_id = ?", Integer.class, loginId))
                    .isEqualTo(1);
            assertThat(jdbc.queryForObject(
                            "SELECT updated_by FROM account WHERE login_id = ?", String.class, loginId))
                    .isEqualTo(loginId);
        } finally {
            cleanUp(loginId);
        }
    }

    @Test
    @DisplayName("REQ-011 같은 아이디 중복 저장은 UNIQUE 위반이다")
    void 중복_아이디는_거부된다() {
        String loginId = randomLoginId();
        try {
            tx().executeWithoutResult(s -> repository.save(newAccount(loginId)));

            assertThatThrownBy(() -> tx().executeWithoutResult(s -> repository.saveAndFlush(newAccount(loginId))))
                    .isInstanceOf(DataIntegrityViolationException.class);
        } finally {
            cleanUp(loginId);
        }
    }

    @Test
    @DisplayName("REQ-011 건수 조회: count()는 저장된 계정 수를 반환한다")
    void 건수_조회() {
        String a = randomLoginId();
        String b = randomLoginId();
        try {
            long before = repository.count();
            tx().executeWithoutResult(s -> {
                repository.save(newAccount(a));
                repository.save(newAccount(b));
            });
            assertThat(repository.count()).isEqualTo(before + 2);
        } finally {
            cleanUp(a, b);
        }
    }

    @Test
    @DisplayName("REQ-011 전체 잠금 조회: 전체를 PK 오름차순으로 반환한다")
    void 전체_잠금_조회는_PK_오름차순이다() {
        String a = randomLoginId();
        String b = randomLoginId();
        try {
            tx().executeWithoutResult(s -> {
                repository.save(newAccount(a));
                repository.save(newAccount(b));
            });
            List<Account> all = tx().execute(s -> repository.findAllForUpdate());

            assertThat(all).extracting(Account::getId).isSorted();
            assertThat(all).extracting(Account::getLoginId).contains(a, b);
        } finally {
            cleanUp(a, b);
        }
    }

    @Test
    @DisplayName("REQ-011 잠금 조회(login_id): 다른 트랜잭션의 잠금 조회는 먼저 잡은 트랜잭션이 끝날 때까지 대기한다")
    void 잠금_조회는_다른_트랜잭션을_대기시킨다() throws Exception {
        String loginId = randomLoginId();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            tx().executeWithoutResult(s -> repository.save(newAccount(loginId)));

            CountDownLatch locked = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            Future<?> holder = pool.submit(() -> tx().executeWithoutResult(s -> {
                repository.findByLoginIdForUpdate(loginId).orElseThrow();
                locked.countDown();
                await(release);
            }));
            assertThat(locked.await(10, TimeUnit.SECONDS)).isTrue();

            Future<Boolean> waiter = pool.submit(
                    () -> tx().execute(s -> repository.findByLoginIdForUpdate(loginId).isPresent()));

            // 잠금을 쥔 동안에는 두 번째 조회가 끝나지 않는다.
            assertThatThrownBy(() -> waiter.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);

            release.countDown();
            holder.get(10, TimeUnit.SECONDS);
            assertThat(waiter.get(10, TimeUnit.SECONDS)).isTrue();
        } finally {
            pool.shutdownNow();
            cleanUp(loginId);
        }
    }

    @Test
    @DisplayName("REQ-011 전체 잠금 조회: 한 트랜잭션이 전체를 잠그면 다른 계정 행의 잠금 조회도 대기한다")
    void 전체_잠금은_다른_행_잠금도_대기시킨다() throws Exception {
        String a = randomLoginId();
        String b = randomLoginId();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            tx().executeWithoutResult(s -> {
                repository.save(newAccount(a));
                repository.save(newAccount(b));
            });

            CountDownLatch locked = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            Future<?> holder = pool.submit(() -> tx().executeWithoutResult(s -> {
                repository.findAllForUpdate();
                locked.countDown();
                await(release);
            }));
            assertThat(locked.await(10, TimeUnit.SECONDS)).isTrue();

            Future<Boolean> waiter =
                    pool.submit(() -> tx().execute(s -> repository.findByLoginIdForUpdate(b).isPresent()));
            assertThatThrownBy(() -> waiter.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);

            release.countDown();
            holder.get(10, TimeUnit.SECONDS);
            assertThat(waiter.get(10, TimeUnit.SECONDS)).isTrue();
        } finally {
            pool.shutdownNow();
            cleanUp(a, b);
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(20, TimeUnit.SECONDS)) {
                throw new IllegalStateException("latch timeout");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
