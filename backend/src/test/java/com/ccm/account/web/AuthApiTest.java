package com.ccm.account.web;

import static com.ccm.common.support.TestAuth.anonymous;
import static com.ccm.common.support.TestAuth.csrf;
import static com.ccm.common.support.TestAuth.csrfMismatch;
import static com.ccm.common.support.TestAuth.noCsrf;
import static com.ccm.common.support.TestAuth.noCsrfHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import com.ccm.account.domain.Account;
import com.ccm.common.support.CommonWebTestSupport;
import com.ccm.common.support.LogCapture;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/** TASK-005: 인증·보안(API-15~18), 5.1 접근 표, CSRF, 세션 검증, 변경 강제. 계정·비밀번호는 실행 시 생성한 임의 값이다. */
class AuthApiTest extends CommonWebTestSupport {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    @Autowired
    private ApplicationContext context;

    // ---------------------------------------------------------------- 도우미

    private static String body(String loginId, String password) {
        return "{\"loginId\":\"" + loginId + "\",\"password\":\"" + password + "\"}";
    }

    private static String passwordBody(String current, String next) {
        return "{\"currentPassword\":\"" + current + "\",\"newPassword\":\"" + next + "\"}";
    }

    /** 비로그인 + 유효한 CSRF 쿠키·헤더로 로그인 요청. */
    private ResultActions login(String loginId, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .with(anonymous())
                .with(csrf("tok-" + UUID.randomUUID()))
                .contentType(JSON)
                .content(body(loginId, password)));
    }

    private Account reload(TestAccount account) {
        return accountRepository.findById(account.id()).orElseThrow();
    }

    private static String randomPassword() {
        return "n9" + UUID.randomUUID().toString().replace("-", "");
    }

    // ------------------------------------------------- 5.1 접근 표(3상태 x 경로)

    @Test
    @DisplayName("REQ-012 5.1 표 - 비로그인: 정적·로그인·로그아웃 허용, me·password·그 외 /api/** 는 401 AUTH_UNAUTHENTICATED")
    void 접근표_비로그인() throws Exception {
        mockMvc.perform(get("/assets/existing.js").with(anonymous())).andExpect(status().isOk());
        mockMvc.perform(get("/codes").with(anonymous())).andExpect(status().isOk());
        mockMvc.perform(get("/").with(anonymous())).andExpect(status().isOk());

        // 로그인 허용: 보안에 막히지 않고 컨트롤러가 빈 값 400으로 응답한다(CSRF 토큰은 있음).
        mockMvc.perform(post("/api/auth/login").with(anonymous()).with(csrf("t1")).contentType(JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/logout").with(anonymous()).with(csrf("t1")))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auth/me").with(anonymous()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_UNAUTHENTICATED"))
                .andExpect(jsonPath("$.error.message").value("로그인이 필요합니다."))
                .andExpect(jsonPath("$.error.fieldErrors").value((Object) null));
        mockMvc.perform(put("/api/auth/password").with(anonymous()).with(csrf("t1")).contentType(JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_UNAUTHENTICATED"));
        mockMvc.perform(get("/api/test/plain").with(anonymous()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_UNAUTHENTICATED"));
    }

    @Test
    @DisplayName("REQ-012 5.1 표 - 변경 필요 상태: 정적·로그인·me·password·로그아웃 허용, 그 외 /api/** 는 403 AUTH_PASSWORD_CHANGE_REQUIRED")
    void 접근표_변경필요_상태() throws Exception {
        MockHttpSession forced = sessionFor(createAccount(true));

        mockMvc.perform(get("/codes").session(forced)).andExpect(status().isOk());
        mockMvc.perform(get("/assets/existing.js").session(forced)).andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/login").session(forced).contentType(JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/auth/me").session(forced))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordChangeRequired").value(true));
        mockMvc.perform(put("/api/auth/password").session(forced).contentType(JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        mockMvc.perform(post("/api/auth/logout").session(forced)).andExpect(status().isNoContent());

        MockHttpSession forcedAgain = sessionFor(createAccount(true));
        mockMvc.perform(get("/api/test/plain").session(forcedAgain))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_PASSWORD_CHANGE_REQUIRED"))
                .andExpect(jsonPath("$.error.message").value("비밀번호를 변경한 후 이용할 수 있습니다."));
        mockMvc.perform(post("/api/test/echo-body").session(forcedAgain).contentType(JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_PASSWORD_CHANGE_REQUIRED"));
        // 없는 API 경로도 변경 필요 상태에서는 403이 먼저다(필터 순서).
        mockMvc.perform(get("/api/nothing").session(forcedAgain))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_PASSWORD_CHANGE_REQUIRED"));
    }

    @Test
    @DisplayName("REQ-012 5.1 표 - 로그인(정상): 모든 칸 허용, 없는 /api 경로는 404 API_NOT_FOUND")
    void 접근표_정상_상태() throws Exception {
        mockMvc.perform(get("/codes")).andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/login").contentType(JSON).content("{}")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.loginId").value(defaultAccount.loginId()))
                .andExpect(jsonPath("$.data.passwordChangeRequired").value(false));
        mockMvc.perform(put("/api/auth/password").contentType(JSON).content("{}")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/test/plain")).andExpect(status().isOk());
        mockMvc.perform(get("/api/nothing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("API_NOT_FOUND"));
        mockMvc.perform(post("/api/auth/logout")).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("REQ-012 비로그인 상태의 없는 /api 경로는 404가 아니라 401이다 (DEC-044 필터 순서)")
    void 비로그인_없는_경로는_401() throws Exception {
        mockMvc.perform(get("/api/nothing/here").with(anonymous()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_UNAUTHENTICATED"));
    }

    @Test
    @DisplayName("REQ-012 CurrentUser는 세션의 로그인 아이디를 제공하고 비로그인이면 401이다")
    void CurrentUser는_세션_아이디를_제공한다() throws Exception {
        mockMvc.perform(get("/api/test/current-user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(defaultAccount.loginId()));
        mockMvc.perform(get("/api/test/current-user").with(anonymous())).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("REQ-012 임시 사용자·임시 비밀번호(UserDetailsService)가 만들어지지 않는다")
    void 임시_사용자_없음() {
        assertThat(context.getBeanNamesForType(UserDetailsService.class)).isEmpty();
    }

    // -------------------------------------------------------------------- CSRF

    @Test
    @DisplayName("REQ-012 CSRF - 로그인·로그아웃·PUT·POST에서 헤더 누락 또는 불일치는 403 AUTH_CSRF_INVALID다")
    void CSRF_누락_불일치는_403() throws Exception {
        // 헤더 누락(쿠키만 있음)
        mockMvc.perform(post("/api/auth/login").with(noCsrfHeader()).contentType(JSON).content(body("abcd", "x")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_CSRF_INVALID"))
                .andExpect(jsonPath("$.error.message").value("요청이 만료되었습니다. 화면을 새로고침하세요."))
                .andExpect(jsonPath("$.error.fieldErrors").value((Object) null))
                .andExpect(jsonPath("$.error.details").value((Object) null))
                .andExpect(jsonPath("$.error.traceId").value((Object) null));
        // 쿠키·헤더 모두 없음
        mockMvc.perform(post("/api/auth/login").with(anonymous()).contentType(JSON).content(body("abcd", "x")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_CSRF_INVALID"));
        // 로그아웃: 불일치, 헤더 누락
        mockMvc.perform(post("/api/auth/logout").with(csrfMismatch("aaa", "bbb")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_CSRF_INVALID"));
        mockMvc.perform(post("/api/auth/logout").with(noCsrfHeader()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_CSRF_INVALID"));
        // 비밀번호 변경(PUT), 그 외 POST
        mockMvc.perform(put("/api/auth/password").with(noCsrfHeader()).contentType(JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_CSRF_INVALID"));
        mockMvc.perform(post("/api/test/echo-body").with(csrfMismatch("aaa", "bbb")).contentType(JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_CSRF_INVALID"));
        // 비로그인에서도 CSRF 검사가 먼저다
        mockMvc.perform(post("/api/test/echo-body").with(anonymous()).contentType(JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_CSRF_INVALID"));
    }

    @Test
    @DisplayName("REQ-012 CSRF - GET 요청은 토큰 없이 허용된다")
    void CSRF_GET은_토큰이_필요_없다() throws Exception {
        mockMvc.perform(get("/api/test/plain").with(noCsrfHeader())).andExpect(status().isOk());
    }

    @Test
    @DisplayName("REQ-012 CSRF - me는 401 응답에도 XSRF-TOKEN 쿠키(HttpOnly 아님)를 발급하고, 그 값을 그대로 헤더에 넣으면 통과한다")
    void me는_401에도_토큰_쿠키를_발급한다() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/me").with(anonymous()))
                .andExpect(status().isUnauthorized())
                .andReturn();
        Cookie xsrf = result.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrf).isNotNull();
        assertThat(xsrf.isHttpOnly()).isFalse();
        assertThat(xsrf.getValue()).isNotBlank();

        // 발급된 값을 쿠키·헤더에 그대로 사용(가공 없음)
        mockMvc.perform(post("/api/auth/logout").with(anonymous()).with(csrf(xsrf.getValue())))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/auth/login")
                        .with(anonymous()).with(csrf(xsrf.getValue())).contentType(JSON)
                        .content(body("abcd", "x")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_LOGIN_FAILED"));
    }

    @Test
    @DisplayName("REQ-012 CSRF - me 200 응답에도 쿠키가 없으면 발급하고, 이미 있으면 다시 쓰지 않는다")
    void me_200에도_쿠키를_발급한다() throws Exception {
        MvcResult without = mockMvc.perform(
                        get("/api/auth/me").session(sessionFor(defaultAccount)).with(noCsrf()))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(without.getResponse().getCookie("XSRF-TOKEN")).isNotNull();

        MvcResult withCookie = mockMvc.perform(get("/api/auth/me")).andExpect(status().isOk()).andReturn();
        assertThat(withCookie.getResponse().getCookie("XSRF-TOKEN")).isNull();
    }

    // ------------------------------------------------------------- API-15 로그인

    @Test
    @DisplayName("REQ-012 로그인 - 대문자·공백 아이디는 소문자로 정규화되어 성공하고 응답은 {data:{loginId, passwordChangeRequired}}다")
    void 로그인_성공_정규화() throws Exception {
        TestAccount account = createAccount(true);

        MvcResult result = login("  " + account.loginId().toUpperCase() + " ", account.password())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.loginId").value(account.loginId()))
                .andExpect(jsonPath("$.data.passwordChangeRequired").value(true))
                .andExpect(jsonPath("$.message").doesNotExist())
                .andReturn();
        String responseBody = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(responseBody).doesNotContain("\"password\"", "Hash", "{bcrypt}", account.password());

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        assertThat(session.getAttribute("accountId")).isEqualTo(account.id());
        assertThat(session.getAttribute("loginId")).isEqualTo(account.loginId());
        assertThat(session.getAttribute("passwordChangeRequired")).isEqualTo(true);
        assertThat(session.getAttribute("credentialVersion")).isEqualTo(0);
        // 세션 속성은 4개만(비밀번호·해시 없음)
        assertThat(Collections.list(session.getAttributeNames()))
                .containsExactlyInAnyOrder("accountId", "loginId", "passwordChangeRequired", "credentialVersion");
        // 세션으로 이후 요청: me 200, 변경 필요이므로 그 외 API 403
        mockMvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/test/plain").session(session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_PASSWORD_CHANGE_REQUIRED"));
    }

    @Test
    @DisplayName("REQ-012 로그인 - 변경이 필요 없는 계정은 passwordChangeRequired=false다")
    void 로그인_변경_불필요_계정() throws Exception {
        login(defaultAccount.loginId(), defaultAccount.password())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordChangeRequired").value(false));
    }

    @Test
    @DisplayName("REQ-012 로그인 - 없는 아이디와 틀린 비밀번호는 같은 401 AUTH_LOGIN_FAILED 응답이다")
    void 로그인_실패_응답은_동일하다() throws Exception {
        String missing = login("zz" + UUID.randomUUID().toString().substring(0, 8), "a1" + UUID.randomUUID())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_LOGIN_FAILED"))
                .andExpect(jsonPath("$.error.message").value("아이디 또는 비밀번호가 올바르지 않습니다."))
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        String wrongPassword = login(defaultAccount.loginId(), "a1" + UUID.randomUUID())
                .andExpect(status().isUnauthorized())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        assertThat(wrongPassword).isEqualTo(missing);
    }

    @Test
    @DisplayName("REQ-012 로그인 - 아이디·비밀번호가 둘 다 빈 값이면 400 VALIDATION_FAILED(두 필드 필수 사유)다 (A-5: API_SPEC 6.1 문언)")
    void 로그인_둘_다_빈_값은_400() throws Exception {
        for (String json : new String[] {
            "{}", "{\"loginId\":\"\",\"password\":\"\"}", "{\"loginId\":\"   \",\"password\":null}"
        }) {
            mockMvc.perform(post("/api/auth/login").with(anonymous()).with(csrf("t")).contentType(JSON).content(json))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("loginId"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("필수 입력 항목입니다."))
                    .andExpect(jsonPath("$.error.fieldErrors[1].field").value("password"))
                    .andExpect(jsonPath("$.error.fieldErrors[1].reason").value("필수 입력 항목입니다."));
        }
    }

    private ResultActions rawLogin(String json) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .with(anonymous())
                .with(csrf("tok-" + UUID.randomUUID()))
                .contentType(JSON)
                .content(json));
    }

    private void expectOnlyRequired(ResultActions actions, String field) throws Exception {
        actions.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors.length()").value(1))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value(field))
                .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("필수 입력 항목입니다."));
    }

    @Test
    @DisplayName("REQ-012 로그인 - 한쪽만 빈 값이면 400 VALIDATION_FAILED이고 fieldErrors는 빈 필드만이다 (DEC-045)")
    void 로그인_한쪽만_빈_값은_400() throws Exception {
        expectOnlyRequired(login("", "a1" + UUID.randomUUID()), "loginId");
        expectOnlyRequired(login(defaultAccount.loginId(), ""), "password");
        expectOnlyRequired(login("   ", "a1" + UUID.randomUUID()), "loginId");
    }

    @Test
    @DisplayName("REQ-012 RV-008-1 로그인 - 필드 누락·null이면 500이 아니라 400이고 빈 필드만 사유가 된다 (DEC-045)")
    void 로그인_필드_누락_null은_400() throws Exception {
        String pw = "a1" + UUID.randomUUID();
        expectOnlyRequired(rawLogin("{\"password\":\"" + pw + "\"}"), "loginId");
        expectOnlyRequired(rawLogin("{\"loginId\":null,\"password\":\"" + pw + "\"}"), "loginId");
        expectOnlyRequired(rawLogin("{\"loginId\":\"" + defaultAccount.loginId() + "\"}"), "password");
        expectOnlyRequired(rawLogin("{\"loginId\":\"" + defaultAccount.loginId() + "\",\"password\":null}"), "password");
    }

    @Test
    @DisplayName("REQ-012 로그인 - 공백뿐인 비밀번호는 빈 값이 아니라 401 AUTH_LOGIN_FAILED다 (DEC-045)")
    void 로그인_공백뿐인_비밀번호는_401() throws Exception {
        login(defaultAccount.loginId(), " ")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_LOGIN_FAILED"));
        login(defaultAccount.loginId(), "     ").andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("REQ-012 로그인 - 빈 값 400 본문은 계정 존재 여부와 무관하게 같다 (DEC-045)")
    void 로그인_빈_값_400_본문은_계정과_무관하다() throws Exception {
        String missing = login("no-" + UUID.randomUUID().toString().substring(0, 8), "")
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String existing = login(defaultAccount.loginId(), "")
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(removeTraceId(existing)).isEqualTo(removeTraceId(missing));
    }

    private static String removeTraceId(String json) {
        return json.replaceAll("\"traceId\":\"[^\"]*\"", "\"traceId\":null");
    }

    @Test
    @DisplayName("REQ-012 로그인 - 타입 불일치(loginId가 숫자)는 400 BAD_REQUEST다 (DEC-045)")
    void 로그인_타입_불일치는_BAD_REQUEST() throws Exception {
        rawLogin("{\"loginId\":123,\"password\":\"a1" + UUID.randomUUID() + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    @Test
    @DisplayName("REQ-012 로그인 - 형식 규칙(길이·문자)은 검증하지 않고 불일치는 401이며, 72바이트 초과·한글 입력도 500이 아니다")
    void 로그인_형식_검증_없음_긴_입력도_401() throws Exception {
        login("x", "y").andExpect(status().isUnauthorized());
        login(defaultAccount.loginId(), "가".repeat(60)).andExpect(status().isUnauthorized());
        login(defaultAccount.loginId(), "a1".repeat(200)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("REQ-012 로그인 - 성공하면 세션 ID가 재발급되고(기존 세션 무효) CSRF 토큰 쿠키도 새로 발급된다")
    void 로그인은_세션을_재발급한다() throws Exception {
        MockHttpSession old = new MockHttpSession();
        old.setAttribute("marker", "stale");
        String oldId = old.getId();

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .session(old).with(csrf("t")).contentType(JSON)
                        .content(body(defaultAccount.loginId(), defaultAccount.password())))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(old.isInvalid()).isTrue();
        MockHttpSession created = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(created).isNotNull().isNotSameAs(old);
        assertThat(created.getId()).isNotEqualTo(oldId);
        assertThat(created.getAttribute("marker")).isNull();
        Cookie rotated = result.getResponse().getCookie("XSRF-TOKEN");
        assertThat(rotated).isNotNull();
        assertThat(rotated.getValue()).isNotEqualTo("t");
    }

    @Test
    @DisplayName("REQ-012 로그인 - 이미 로그인한 상태에서 다른 계정으로 로그인하면 기존 세션을 버리고 새로 로그인한다")
    void 로그인_상태에서_재로그인() throws Exception {
        MockHttpSession first = sessionFor(defaultAccount);
        TestAccount other = createAccount(false);

        MvcResult result = mockMvc.perform(post("/api/auth/login").session(first).contentType(JSON)
                        .content(body(other.loginId(), other.password())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.loginId").value(other.loginId()))
                .andReturn();

        assertThat(first.isInvalid()).isTrue();
        MockHttpSession second = (MockHttpSession) result.getRequest().getSession(false);
        mockMvc.perform(get("/api/auth/me").session(second))
                .andExpect(jsonPath("$.data.loginId").value(other.loginId()));
    }

    @Test
    @DisplayName("REQ-012 로그인 - 오래된 세션 쿠키(삭제된 계정)가 있어도 로그인할 수 있다")
    void 만료된_세션이_있어도_로그인된다() throws Exception {
        TestAccount gone = createAccount(false);
        MockHttpSession stale = sessionFor(gone);
        accountRepository.deleteById(gone.id());

        mockMvc.perform(post("/api/auth/login").session(stale).contentType(JSON)
                        .content(body(defaultAccount.loginId(), defaultAccount.password())))
                .andExpect(status().isOk());
    }

    // ------------------------------------------------------------ API-16 로그아웃

    @Test
    @DisplayName("REQ-012 로그아웃 - 세션을 무효화하고 세션 쿠키를 만료시키며 204, 이후 같은 세션은 401이다")
    void 로그아웃은_세션을_무효화한다() throws Exception {
        MockHttpSession session = sessionFor(defaultAccount);

        MvcResult result = mockMvc.perform(post("/api/auth/logout").session(session))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""))
                .andReturn();

        assertThat(session.isInvalid()).isTrue();
        assertThat(result.getResponse().getHeaders("Set-Cookie"))
                .anyMatch(h -> h.startsWith("JSESSIONID=") && h.contains("Max-Age=0") && h.contains("HttpOnly"));
    }

    @Test
    @DisplayName("REQ-012 로그아웃 - 비로그인 상태에서도 204다")
    void 비로그인_로그아웃도_204() throws Exception {
        mockMvc.perform(post("/api/auth/logout").with(anonymous()).with(csrf("t")))
                .andExpect(status().isNoContent());
    }

    // --------------------------------------------------------------- 세션 검증

    @Test
    @DisplayName("REQ-012 세션 검증 - 계정 행이 삭제되면 다음 요청은 401이고 세션이 무효화된다")
    void 계정_삭제_후_요청은_401() throws Exception {
        TestAccount victim = createAccount(false);
        MockHttpSession session = sessionFor(victim);
        mockMvc.perform(get("/api/test/plain").session(session)).andExpect(status().isOk());

        accountRepository.deleteById(victim.id());

        mockMvc.perform(get("/api/test/plain").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_UNAUTHENTICATED"));
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    @DisplayName("REQ-012 세션 검증 - credential_version이 바뀌면(다른 관리자의 변경) 다음 요청은 401이고 세션이 무효화된다")
    void 인증정보_버전_변경_후_요청은_401() throws Exception {
        TestAccount target = createAccount(false);
        MockHttpSession session = sessionFor(target);
        mockMvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());

        Account account = reload(target);
        account.changePasswordByOther(
                passwordEncoder.encode(randomPassword()), "other", OffsetDateTime.now(clock));
        accountRepository.save(account);

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_UNAUTHENTICATED"));
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    @DisplayName("REQ-012 세션 검증 - 세션에 로그인 속성이 없으면 비로그인으로 취급한다")
    void 속성_없는_세션은_비로그인() throws Exception {
        mockMvc.perform(get("/api/test/plain").session(new MockHttpSession())).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------- API-18 변경

    @Test
    @DisplayName("REQ-012 API-18 - 현재 비밀번호가 틀리면 400 AUTH_CURRENT_PASSWORD_MISMATCH이고 규칙 위반 새 비밀번호보다 우선한다")
    void 비밀번호_변경_현재_불일치() throws Exception {
        mockMvc.perform(put("/api/auth/password").contentType(JSON)
                        .content(passwordBody("a1" + UUID.randomUUID(), "a1" + UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("AUTH_CURRENT_PASSWORD_MISMATCH"))
                .andExpect(jsonPath("$.error.message").value("현재 비밀번호가 올바르지 않습니다."));
        // 새 비밀번호가 규칙 위반이어도 현재 비밀번호 확인이 먼저다(ARCHITECTURE 5.4 처리 순서)
        mockMvc.perform(put("/api/auth/password").contentType(JSON)
                        .content(passwordBody("a1" + UUID.randomUUID(), "short")))
                .andExpect(jsonPath("$.error.code").value("AUTH_CURRENT_PASSWORD_MISMATCH"));
    }

    @Test
    @DisplayName("REQ-012 API-18 - 새 비밀번호 규칙 위반은 400 VALIDATION_FAILED(field newPassword, 표준 사유)다 - 한글·공백·길이 포함 (DEC-043)")
    void 비밀번호_변경_규칙_위반() throws Exception {
        String reason = "영문과 숫자를 포함하여 8~64자로 입력하세요. (영문·숫자·특수문자만 사용할 수 있습니다)";
        for (String invalid : new String[] {
            "short1", "a".repeat(10), "1".repeat(10), "a1" + "가".repeat(10), "a1 b2c3d4", "a1" + "b".repeat(63)
        }) {
            mockMvc.perform(put("/api/auth/password").contentType(JSON)
                            .content(passwordBody(defaultAccount.password(), invalid)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("newPassword"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value(reason));
        }
    }

    @Test
    @DisplayName("REQ-012 API-18 - 빈 값·누락은 필수 입력 사유의 VALIDATION_FAILED다")
    void 비밀번호_변경_필수_누락() throws Exception {
        mockMvc.perform(put("/api/auth/password").contentType(JSON).content("{\"currentPassword\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors[*].reason",
                        Matchers.everyItem(Matchers.is("필수 입력 항목입니다."))))
                .andExpect(jsonPath("$.error.fieldErrors[*].field",
                        Matchers.containsInAnyOrder("currentPassword", "newPassword")));
    }

    @Test
    @DisplayName("REQ-012 API-18 - 현재와 같은 비밀번호는 400 AUTH_PASSWORD_SAME_AS_CURRENT다")
    void 비밀번호_변경_동일_불허() throws Exception {
        mockMvc.perform(put("/api/auth/password").contentType(JSON)
                        .content(passwordBody(defaultAccount.password(), defaultAccount.password())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("AUTH_PASSWORD_SAME_AS_CURRENT"))
                .andExpect(jsonPath("$.error.message").value("현재 비밀번호와 다른 비밀번호를 입력하세요."));
    }

    @Test
    @DisplayName("REQ-012 API-18 - 성공 시 변경 필요 해제(N)·버전 +1·{bcrypt} 해시 저장, 본인 세션은 유지되고 다른 세션은 401이다")
    void 비밀번호_변경_성공() throws Exception {
        TestAccount account = createAccount(true);
        MockHttpSession mine = sessionFor(account);
        MockHttpSession other = sessionFor(account);
        String before = reload(account).getPasswordHash();
        String newPassword = randomPassword();

        mockMvc.perform(put("/api/auth/password").session(mine).contentType(JSON)
                        .content(passwordBody(account.password(), newPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.loginId").value(account.loginId()))
                .andExpect(jsonPath("$.data.passwordChangeRequired").value(false))
                .andExpect(jsonPath("$.message").value("비밀번호가 변경되었습니다."))
                .andExpect(content().string(Matchers.not(Matchers.containsString(newPassword))));

        Account saved = reload(account);
        assertThat(saved.isPasswordChangeRequired()).isFalse();
        assertThat(saved.getCredentialVersion()).isEqualTo(1);
        assertThat(saved.getUpdatedBy()).isEqualTo(account.loginId());
        assertThat(saved.getPasswordHash()).startsWith("{bcrypt}").isNotEqualTo(before);
        assertThat(passwordEncoder.matches(newPassword, saved.getPasswordHash())).isTrue();

        // 본인 세션: 플래그 해제·버전 갱신, 같은 요청 이후에도 유지되고 다른 API도 허용
        assertThat(mine.getAttribute("passwordChangeRequired")).isEqualTo(false);
        assertThat(mine.getAttribute("credentialVersion")).isEqualTo(1);
        mockMvc.perform(get("/api/auth/me").session(mine))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordChangeRequired").value(false));
        mockMvc.perform(get("/api/test/plain").session(mine)).andExpect(status().isOk());
        // 다른 세션은 버전 불일치로 무효
        mockMvc.perform(get("/api/auth/me").session(other)).andExpect(status().isUnauthorized());
        assertThat(other.isInvalid()).isTrue();
        // 새 비밀번호로 로그인되고 이전 비밀번호는 실패
        login(account.loginId(), newPassword)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordChangeRequired").value(false));
        login(account.loginId(), account.password()).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("REQ-012 API-18 - 최대 길이 64자 새 비밀번호도 인코딩 오류 없이 변경된다 (DEC-043)")
    void 비밀번호_변경_최대_길이() throws Exception {
        String max = "a1" + "~".repeat(62);
        mockMvc.perform(put("/api/auth/password").contentType(JSON)
                        .content(passwordBody(defaultAccount.password(), max)))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- 감사 로그

    private static List<String> auditMessages(LogCapture capture) {
        return capture.events().stream()
                .filter(e -> e.getLoggerName().equals("AUDIT"))
                .map(ILoggingEvent::getFormattedMessage)
                .toList();
    }

    @Test
    @DisplayName("REQ-008 감사 로그 - 로그인 성공 INFO·실패 WARN(정규화 아이디·IP)·로그아웃·변경 완료가 남고 비밀번호·세션 ID는 없다")
    void 감사_로그() throws Exception {
        TestAccount account = createAccount(true);
        String newPassword = randomPassword();
        String wrongPassword = "a1" + UUID.randomUUID();
        try (LogCapture capture = new LogCapture()) {
            login("  " + account.loginId().toUpperCase(), wrongPassword).andExpect(status().isUnauthorized());
            MvcResult ok = login(account.loginId(), account.password()).andExpect(status().isOk()).andReturn();
            MockHttpSession session = (MockHttpSession) ok.getRequest().getSession(false);
            mockMvc.perform(put("/api/auth/password").session(session).contentType(JSON)
                            .content(passwordBody(account.password(), newPassword)))
                    .andExpect(status().isOk());
            mockMvc.perform(post("/api/auth/logout").session(session)).andExpect(status().isNoContent());

            List<String> audit = auditMessages(capture);
            assertThat(audit).anyMatch(m -> m.startsWith("[AUDIT] LOGIN_FAILED")
                    && m.contains("loginId=" + account.loginId()) && m.contains("ip="));
            assertThat(audit).anyMatch(
                    m -> m.startsWith("[AUDIT] LOGIN_SUCCESS") && m.contains("loginId=" + account.loginId()));
            assertThat(audit).anyMatch(
                    m -> m.startsWith("[AUDIT] PASSWORD_CHANGED") && m.contains("scope=SELF"));
            assertThat(audit).anyMatch(m -> m.startsWith("[AUDIT] PASSWORD_FORCED_CHANGE_COMPLETED")
                    && m.contains("loginId=" + account.loginId()));
            assertThat(audit).anyMatch(
                    m -> m.startsWith("[AUDIT] LOGOUT") && m.contains("loginId=" + account.loginId()));

            List<ILoggingEvent> audits = capture.events().stream()
                    .filter(e -> e.getLoggerName().equals("AUDIT"))
                    .toList();
            assertThat(audits.stream()
                            .filter(e -> e.getFormattedMessage().contains("LOGIN_FAILED"))
                            .map(ILoggingEvent::getLevel))
                    .containsOnly(Level.WARN);
            assertThat(audits.stream()
                            .filter(e -> e.getFormattedMessage().contains("LOGIN_SUCCESS"))
                            .map(ILoggingEvent::getLevel))
                    .containsOnly(Level.INFO);

            assertThat(capture.allMessages())
                    .doesNotContain(account.password(), newPassword, wrongPassword, "{bcrypt}");
        }
    }

    @Test
    @DisplayName("REQ-012 감사 로그 - 세션 검증으로 무효화되면 사유(ACCOUNT_DELETED)가 남는다")
    void 세션_무효화_감사_로그() throws Exception {
        TestAccount deleted = createAccount(false);
        MockHttpSession session = sessionFor(deleted);
        accountRepository.deleteById(deleted.id());
        try (LogCapture capture = new LogCapture()) {
            mockMvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());

            assertThat(auditMessages(capture)).anyMatch(m -> m.startsWith("[AUDIT] SESSION_INVALIDATED")
                    && m.contains("loginId=" + deleted.loginId())
                    && m.contains("reason=ACCOUNT_DELETED"));
        }
    }

    @Test
    @DisplayName("REQ-008 요청 로그의 MDC loginId - 로그인 사용자는 아이디, 비로그인은 '-', 로그인 요청은 로그인한 아이디다")
    void 요청_로그_MDC_로그인_아이디() throws Exception {
        try (LogCapture capture = new LogCapture()) {
            mockMvc.perform(get("/api/auth/me"));
            mockMvc.perform(get("/api/auth/me").with(anonymous()));
            login(defaultAccount.loginId(), defaultAccount.password());

            List<ILoggingEvent> requestLogs = capture.events().stream()
                    .filter(e -> e.getLoggerName().equals("com.ccm.common.logging.RequestLoggingFilter"))
                    .toList();
            assertThat(requestLogs).hasSize(3);
            assertThat(requestLogs.get(0).getMDCPropertyMap()).containsEntry("loginId", defaultAccount.loginId());
            assertThat(requestLogs.get(1).getMDCPropertyMap()).containsEntry("loginId", "-");
            assertThat(requestLogs.get(2).getMDCPropertyMap()).containsEntry("loginId", defaultAccount.loginId());
        }
    }
}
