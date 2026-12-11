package com.ccm.account.web;

import static com.ccm.common.support.TestAuth.anonymous;
import static com.ccm.common.support.TestAuth.csrf;
import static com.ccm.common.support.TestAuth.noCsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ccm.account.domain.Account;
import com.ccm.account.service.AccountService;
import com.ccm.common.error.BusinessException;
import com.ccm.common.error.ErrorCode;
import com.ccm.common.security.SessionUser;
import com.ccm.common.support.CommonWebTestSupport;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

/**
 * TASK-007: 계정 관리 API(API-19~22). 계정·비밀번호는 실행 시 생성한 임의 값이다.
 * 공유 테스트 DB에는 초기 admin 등 다른 계정이 있을 수 있으므로(RV-011-3) 건수는 상대값·포함 여부로 검증하고,
 * 계정 수 자체가 전제인 동시 삭제 테스트만 다른 계정을 임시로 치웠다가 복원한다.
 */
class AccountApiTest extends CommonWebTestSupport {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AccountService accountService;

    private final List<String> createdViaApi = new ArrayList<>();

    @AfterEach
    void cleanUpApiAccounts() {
        for (String loginId : createdViaApi) {
            accountRepository.findByLoginId(loginId).ifPresent(accountRepository::delete);
        }
        createdViaApi.clear();
    }

    // ---------------------------------------------------------------- 도우미

    private static String randomPassword() {
        return "n9" + UUID.randomUUID().toString().replace("-", "");
    }

    private static String randomLoginId() {
        return "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    private ResultActions create(String loginId, String password) throws Exception {
        return mockMvc.perform(post("/api/accounts")
                .contentType(JSON)
                .content("{\"loginId\":\"" + loginId + "\",\"password\":\"" + password + "\"}"));
    }

    private ResultActions changePassword(String pathLoginId, String current, String next) throws Exception {
        String body = current == null
                ? "{\"newPassword\":\"" + next + "\"}"
                : "{\"currentPassword\":\"" + current + "\",\"newPassword\":\"" + next + "\"}";
        return mockMvc.perform(put("/api/accounts/" + pathLoginId + "/password").contentType(JSON).content(body));
    }

    private Account reload(TestAccount account) {
        return accountRepository.findById(account.id()).orElseThrow();
    }

    // ---------------------------------------------------------------- API-19 목록

    @Test
    @DisplayName("REQ-011 API-19 - 아이디 오름차순, self는 로그인 본인만 true, 비밀번호·해시 키 없음")
    void 목록() throws Exception {
        TestAccount other = createAccount(true);

        String json = mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isArray())
                .andExpect(jsonPath("$.data.items[?(@.loginId=='" + defaultAccount.loginId() + "')].self").value(true))
                .andExpect(jsonPath("$.data.items[?(@.loginId=='" + other.loginId() + "')].self").value(false))
                .andExpect(jsonPath("$.data.items[?(@.loginId=='" + other.loginId() + "')].passwordChangeRequired")
                        .value(true))
                .andExpect(jsonPath("$.data.items[?(@.loginId=='" + defaultAccount.loginId() + "')].createdBy")
                        .value("tester"))
                .andReturn().getResponse().getContentAsString();

        List<String> ids = com.jayway.jsonpath.JsonPath.read(json, "$.data.items[*].loginId");
        assertThat(ids).isSorted().contains(defaultAccount.loginId(), other.loginId());
        assertThat(com.jayway.jsonpath.JsonPath.<List<Object>>read(json, "$.data.items[?(@.self==true)]"))
                .hasSize(1);
        assertThat(json.toLowerCase()).doesNotContain("password\"", "hash").doesNotContain(defaultAccount.password());
    }

    @Test
    @DisplayName("REQ-011 API-19 - 비로그인 401, 변경 필요 상태 403")
    void 목록_접근() throws Exception {
        mockMvc.perform(get("/api/accounts").with(anonymous()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_UNAUTHENTICATED"));

        TestAccount forced = createAccount(true);
        mockMvc.perform(get("/api/accounts").session(sessionFor(forced)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_PASSWORD_CHANGE_REQUIRED"));
    }

    // ---------------------------------------------------------------- API-20 등록

    @Test
    @DisplayName("REQ-011 API-20 - 201, 대문자·공백 아이디는 소문자 저장, 변경 필요 Y, 등록자=로그인 관리자, 해시 저장")
    void 등록_정상() throws Exception {
        String loginId = randomLoginId();
        String password = randomPassword();
        createdViaApi.add(loginId);

        String response = create("  " + loginId.toUpperCase() + " ", password)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("계정이 등록되었습니다."))
                .andExpect(jsonPath("$.data.loginId").value(loginId))
                .andExpect(jsonPath("$.data.self").value(false))
                .andExpect(jsonPath("$.data.passwordChangeRequired").value(true))
                .andExpect(jsonPath("$.data.createdBy").value(defaultAccount.loginId()))
                .andExpect(jsonPath("$.data.updatedBy").value(defaultAccount.loginId()))
                .andReturn().getResponse().getContentAsString();
        assertThat(response).doesNotContain(password).doesNotContain("bcrypt");

        Account saved = accountRepository.findByLoginId(loginId).orElseThrow();
        assertThat(saved.getPasswordHash()).startsWith("{bcrypt}");
        assertThat(passwordEncoder.matches(password, saved.getPasswordHash())).isTrue();
        assertThat(saved.isPasswordChangeRequired()).isTrue();
        assertThat(saved.getCredentialVersion()).isZero();
        assertThat(saved.getCreatedBy()).isEqualTo(defaultAccount.loginId());
    }

    @Test
    @DisplayName("REQ-011 API-20 - 중복 아이디(대소문자 달라도) 409 ACCOUNT_ID_DUPLICATE")
    void 등록_중복() throws Exception {
        create(defaultAccount.loginId(), randomPassword())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_ID_DUPLICATE"));
        create(defaultAccount.loginId().toUpperCase(), randomPassword())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_ID_DUPLICATE"));
    }

    @Test
    @DisplayName("REQ-011 API-20 - 아이디·비밀번호 형식 위반·누락은 400 VALIDATION_FAILED + 해당 필드")
    void 등록_검증() throws Exception {
        create("abc", randomPassword())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("loginId"));
        create("ab_cd", randomPassword()).andExpect(status().isBadRequest());
        create("a".repeat(21), randomPassword()).andExpect(status().isBadRequest());
        create(randomLoginId(), "abcdefgh") // 숫자 없음
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("password"));
        create(randomLoginId(), "ab1 cdefgh").andExpect(status().isBadRequest());
        create(randomLoginId(), "a1").andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/accounts").contentType(JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors.length()").value(2));
        mockMvc.perform(post("/api/accounts").contentType(JSON).content("{broken"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    @Test
    @DisplayName("REQ-011 API-20·21·22 -비로그인 401, CSRF 없음 403")
    void 쓰기_접근() throws Exception {
        String body = "{\"loginId\":\"" + randomLoginId() + "\",\"password\":\"" + randomPassword() + "\"}";
        mockMvc.perform(post("/api/accounts").with(anonymous()).with(csrf("t")).contentType(JSON).content(body))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/accounts").with(noCsrf()).contentType(JSON).content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_CSRF_INVALID"));
        mockMvc.perform(delete("/api/accounts/abcd").with(noCsrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/accounts/abcd/password").with(anonymous()).with(csrf("t")).contentType(JSON)
                        .content("{\"newPassword\":\"" + randomPassword() + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- API-21 비밀번호 변경

    @Test
    @DisplayName("REQ-011 API-21 타인 - currentPassword 무시, 변경 필요 Y, 수정자=관리자, 대상 기존 세션 401, 다음 로그인 passwordChangeRequired=true")
    void 비밀번호변경_타인() throws Exception {
        TestAccount target = createAccount(false);
        MockHttpSession targetSession = sessionFor(target);
        int before = reload(target).getCredentialVersion();
        String next = randomPassword();

        changePassword(target.loginId().toUpperCase(), "무시되는-값", next)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("비밀번호가 변경되었습니다."))
                .andExpect(jsonPath("$.data.loginId").value(target.loginId()))
                .andExpect(jsonPath("$.data.self").value(false))
                .andExpect(jsonPath("$.data.passwordChangeRequired").value(true))
                .andExpect(jsonPath("$.data.updatedBy").value(defaultAccount.loginId()));

        Account saved = reload(target);
        assertThat(saved.getCredentialVersion()).isEqualTo(before + 1);
        assertThat(saved.isPasswordChangeRequired()).isTrue();
        assertThat(passwordEncoder.matches(next, saved.getPasswordHash())).isTrue();

        mockMvc.perform(get("/api/accounts").session(targetSession))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_UNAUTHENTICATED"));

        mockMvc.perform(post("/api/auth/login")
                        .with(anonymous())
                        .with(csrf("tok-" + UUID.randomUUID()))
                        .contentType(JSON)
                        .content("{\"loginId\":\"" + target.loginId() + "\",\"password\":\"" + next + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordChangeRequired").value(true));
    }

    @Test
    @DisplayName("REQ-011 API-21 타인 - 현재 비밀번호와 같으면 400 AUTH_PASSWORD_SAME_AS_CURRENT, 규칙 위반은 VALIDATION_FAILED")
    void 비밀번호변경_타인_오류() throws Exception {
        TestAccount target = createAccount(false);
        int before = reload(target).getCredentialVersion();

        changePassword(target.loginId(), null, target.password())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("AUTH_PASSWORD_SAME_AS_CURRENT"));
        changePassword(target.loginId(), null, "short1")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("newPassword"));
        mockMvc.perform(put("/api/accounts/" + target.loginId() + "/password").contentType(JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("newPassword"));

        assertThat(reload(target).getCredentialVersion()).isEqualTo(before);
    }

    @Test
    @DisplayName("REQ-011 API-21 본인 - 현재 비밀번호 확인, 변경 필요 N, 버전+1, 현재 세션 유지")
    void 비밀번호변경_본인() throws Exception {
        TestAccount me = createAccount(false);
        MockHttpSession session = sessionFor(me);
        int before = reload(me).getCredentialVersion();
        String next = randomPassword();

        mockMvc.perform(put("/api/accounts/" + me.loginId().toUpperCase() + "/password")
                        .session(session)
                        .contentType(JSON)
                        .content("{\"currentPassword\":\"" + me.password() + "\",\"newPassword\":\"" + next + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.self").value(true))
                .andExpect(jsonPath("$.data.passwordChangeRequired").value(false))
                .andExpect(jsonPath("$.data.updatedBy").value(me.loginId()));

        Account saved = reload(me);
        assertThat(saved.getCredentialVersion()).isEqualTo(before + 1);
        assertThat(saved.isPasswordChangeRequired()).isFalse();
        assertThat(passwordEncoder.matches(next, saved.getPasswordHash())).isTrue();
        assertThat(session.getAttribute("credentialVersion")).isEqualTo(before + 1);

        mockMvc.perform(get("/api/accounts").session(session)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("REQ-011 API-21 본인 - 현재 비밀번호 누락 400 VALIDATION_FAILED, 불일치 400 AUTH_CURRENT_PASSWORD_MISMATCH, 동일 불허")
    void 비밀번호변경_본인_오류() throws Exception {
        int before = reload(defaultAccount).getCredentialVersion();

        changePassword(defaultAccount.loginId(), null, randomPassword())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("currentPassword"));
        changePassword(defaultAccount.loginId(), "", randomPassword())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("currentPassword"));
        changePassword(defaultAccount.loginId(), randomPassword(), randomPassword())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("AUTH_CURRENT_PASSWORD_MISMATCH"));
        // 현재 비밀번호 확인이 규칙 검증보다 먼저다.
        changePassword(defaultAccount.loginId(), randomPassword(), "short")
                .andExpect(jsonPath("$.error.code").value("AUTH_CURRENT_PASSWORD_MISMATCH"));
        changePassword(defaultAccount.loginId(), defaultAccount.password(), "short")
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("newPassword"));
        changePassword(defaultAccount.loginId(), defaultAccount.password(), defaultAccount.password())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("AUTH_PASSWORD_SAME_AS_CURRENT"));

        assertThat(reload(defaultAccount).getCredentialVersion()).isEqualTo(before);
    }

    @Test
    @DisplayName("REQ-011 API-21 - 없는 계정·형식이 잘못된 경로 아이디 404 ACCOUNT_NOT_FOUND")
    void 비밀번호변경_없는_계정() throws Exception {
        changePassword(randomLoginId(), null, randomPassword())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_NOT_FOUND"));
        changePassword("a", null, randomPassword()).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- API-22 삭제

    @Test
    @DisplayName("REQ-011 API-22 - 204 물리 삭제, 대문자 경로 허용, 삭제된 계정 세션 401, 같은 아이디 재등록 가능")
    void 삭제_정상() throws Exception {
        TestAccount target = createAccount(false);
        MockHttpSession targetSession = sessionFor(target);

        mockMvc.perform(delete("/api/accounts/" + target.loginId().toUpperCase()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertThat(accountRepository.findById(target.id())).isEmpty();
        mockMvc.perform(get("/api/accounts").session(targetSession))
                .andExpect(status().isUnauthorized());

        String password = randomPassword();
        createdViaApi.add(target.loginId());
        create(target.loginId(), password).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("REQ-011 API-22 - 없는 계정 404, 본인 409 ACCOUNT_DELETE_SELF(404가 우선하지 않음)")
    void 삭제_오류() throws Exception {
        mockMvc.perform(delete("/api/accounts/" + randomLoginId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_NOT_FOUND"));
        mockMvc.perform(delete("/api/accounts/" + defaultAccount.loginId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_DELETE_SELF"));
        assertThat(accountRepository.findById(defaultAccount.id())).isPresent();
    }

    @Test
    @DisplayName("REQ-011 API-22 - 마지막 1개 409 ACCOUNT_DELETE_LAST(요청자 계정이 이미 없는 경합 상황), 본인 검사가 먼저")
    void 삭제_마지막() throws Exception {
        TestAccount a = createAccount(false);
        TestAccount b = createAccount(false);
        MockHttpSession sessionOfA = sessionFor(a);
        withOnlyAccounts(a, b, () -> {
            // a가 b를 삭제하면 a만 남는다.
            mockMvc.perform(delete("/api/accounts/" + b.loginId()).session(sessionOfA))
                    .andExpect(status().isNoContent());
            // 남은 1개(a)를 본인이 지우려 하면 SELF가 LAST보다 먼저다.
            mockMvc.perform(delete("/api/accounts/" + a.loginId()).session(sessionOfA))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error.code").value("ACCOUNT_DELETE_SELF"));
            // 요청자 계정이 이미 삭제된 경합(세션 검증 통과 후 삭제됨)을 서비스 직접 호출로 재현한다.
            SessionUser ghost = new SessionUser(-1L, "ghostuser", false, 0);
            assertThatThrownBy(() -> accountService.delete(ghost, a.loginId()))
                    .isInstanceOfSatisfying(BusinessException.class, e ->
                            assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_DELETE_LAST));
            assertThat(jdbc.queryForObject("select count(*) from account", Long.class)).isEqualTo(1L);
        });
    }

    @Test
    @DisplayName("REQ-011 API-22 - 계정 2개에서 서로 동시 삭제하면 정확히 1건만 삭제되고 계정 0건이 되지 않는다")
    void 삭제_동시() throws Exception {
        for (int round = 0; round < 3; round++) {
            TestAccount a = createAccount(false);
            TestAccount b = createAccount(false);
            MockHttpSession sessionOfA = sessionFor(a);
            MockHttpSession sessionOfB = sessionFor(b);
            withOnlyAccounts(a, b, () -> {
                ExecutorService pool = Executors.newFixedThreadPool(2);
                try {
                    CountDownLatch ready = new CountDownLatch(2);
                    CountDownLatch go = new CountDownLatch(1);
                    Future<Integer> aDeletesB = pool.submit(() -> {
                        ready.countDown();
                        go.await();
                        return mockMvc.perform(delete("/api/accounts/" + b.loginId()).session(sessionOfA))
                                .andReturn().getResponse().getStatus();
                    });
                    Future<Integer> bDeletesA = pool.submit(() -> {
                        ready.countDown();
                        go.await();
                        return mockMvc.perform(delete("/api/accounts/" + a.loginId()).session(sessionOfB))
                                .andReturn().getResponse().getStatus();
                    });
                    ready.await();
                    go.countDown();
                    List<Integer> statuses = List.of(aDeletesB.get(), bDeletesA.get());

                    assertThat(statuses.stream().filter(s -> s == 204).count()).isEqualTo(1);
                    // 패자는 요청자 계정이 이미 삭제되어 401(세션 검증)이거나, 잠금 후 마지막 1개로 409다.
                    assertThat(statuses.stream().filter(s -> s != 204).findFirst().orElseThrow()).isIn(401, 409);
                    assertThat(jdbc.queryForObject("select count(*) from account", Long.class)).isEqualTo(1L);
                } finally {
                    pool.shutdownNow();
                }
            });
        }
    }

    // ---------------------------------------------------------------- 공유 DB 격리

    /** 두 계정 외의 모든 계정을 임시로 치우고 작업을 실행한 뒤 원래 행을 그대로 복원한다. */
    private void withOnlyAccounts(TestAccount a, TestAccount b, ThrowingRunnable work) throws Exception {
        List<Map<String, Object>> others = jdbc.queryForList(
                "select * from account where account_id not in (?, ?)", a.id(), b.id());
        jdbc.update("delete from account where account_id not in (?, ?)", a.id(), b.id());
        try {
            work.run();
        } finally {
            jdbc.update("delete from account where account_id in (?, ?)", a.id(), b.id());
            for (Map<String, Object> row : others) {
                jdbc.update(
                        "insert into account (account_id, login_id, password_hash, pw_change_required, pw_changed_at,"
                                + " credential_version, created_by, created_at, updated_by, updated_at)"
                                + " overriding system value values (?,?,?,?,?,?,?,?,?,?)",
                        row.get("account_id"), row.get("login_id"), row.get("password_hash"),
                        row.get("pw_change_required"), row.get("pw_changed_at"), row.get("credential_version"),
                        row.get("created_by"), row.get("created_at"), row.get("updated_by"), row.get("updated_at"));
            }
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
