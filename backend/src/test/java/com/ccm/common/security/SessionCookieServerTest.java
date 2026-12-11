package com.ccm.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.ccm.IntegrationTestSupport;
import com.ccm.account.domain.Account;
import com.ccm.account.repository.AccountRepository;
import com.ccm.common.support.CommonTestController;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.context.WebApplicationContext;

/**
 * 실제 내장 서버(Tomcat)로 세션 만료 설정과 쿠키 속성을 확인한다(MockMvc는 컨테이너의 쿠키 설정을 적용하지 않는다).
 * 운영 기본값 기준(local 프로파일 아님): Secure 포함.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(CommonTestController.class)
class SessionCookieServerTest extends IntegrationTestSupport {

    @LocalServerPort
    private int port;

    @Autowired
    private WebApplicationContext webContext;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private Clock clock;

    private Long accountId;

    private final HttpClient client = HttpClient.newHttpClient();

    @AfterEach
    void cleanUp() {
        if (accountId != null) {
            accountRepository.deleteById(accountId);
        }
    }

    private HttpResponse<String> send(String method, String path, String cookie, String csrf, String body)
            throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        if (cookie != null) {
            builder.header("Cookie", cookie);
        }
        if (csrf != null) {
            builder.header("X-XSRF-TOKEN", csrf);
        }
        if (body != null) {
            builder.header("Content-Type", "application/json");
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String setCookie(HttpResponse<?> response, String name) {
        List<String> all = response.headers().allValues("Set-Cookie");
        return all.stream().filter(h -> h.startsWith(name + "=")).findFirst().orElse(null);
    }

    private static String valueOf(String setCookieHeader) {
        Matcher m = Pattern.compile("^[^=]+=([^;]*)").matcher(setCookieHeader);
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    @Test
    @DisplayName("REQ-012 세션 만료 30분, 세션 쿠키 HttpOnly·SameSite=Lax·Secure(운영 기본), XSRF 쿠키는 HttpOnly 아님, 로그아웃 시 쿠키 만료")
    void 세션_만료와_쿠키_속성() throws Exception {
        String loginId = "t" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String password = "a1" + UUID.randomUUID().toString().replace("-", "");
        Account account = Account.create(loginId, passwordEncoder.encode(password), "tester", OffsetDateTime.now(clock));
        account.changePasswordBySelf(passwordEncoder.encode(password), OffsetDateTime.now(clock));
        accountId = accountRepository.save(account).getId();

        assertThat(webContext.getServletContext().getSessionTimeout()).isEqualTo(30);

        // 앱 시작: me(401)에서 CSRF 쿠키 발급
        HttpResponse<String> me = send("GET", "/api/auth/me", null, null, null);
        assertThat(me.statusCode()).isEqualTo(401);
        String xsrfHeader = setCookie(me, "XSRF-TOKEN");
        assertThat(xsrfHeader).isNotNull().doesNotContain("HttpOnly").contains("SameSite=Lax");
        String xsrf = valueOf(xsrfHeader);

        // 로그인: 쿠키 값을 그대로 헤더에 사용
        HttpResponse<String> login = send("POST", "/api/auth/login", "XSRF-TOKEN=" + xsrf, xsrf,
                "{\"loginId\":\"" + loginId + "\",\"password\":\"" + password + "\"}");
        assertThat(login.statusCode()).isEqualTo(200);
        String sessionHeader = setCookie(login, "JSESSIONID");
        assertThat(sessionHeader).isNotNull().contains("HttpOnly").contains("SameSite=Lax").contains("Secure");
        String rotatedXsrf = valueOf(setCookie(login, "XSRF-TOKEN"));
        assertThat(rotatedXsrf).isNotEqualTo(xsrf);
        String cookies = "JSESSIONID=" + valueOf(sessionHeader) + "; XSRF-TOKEN=" + rotatedXsrf;

        // 세션 무활동 만료 시간 = 1800초, 로그인 상태 유지
        HttpResponse<String> info = send("GET", "/api/test/session-info", cookies, null, null);
        assertThat(info.statusCode()).isEqualTo(200);
        assertThat(info.body()).contains("1800");
        assertThat(send("GET", "/api/auth/me", cookies, null, null).statusCode()).isEqualTo(200);

        // 로그아웃: 204, 세션 쿠키 만료, 이후 같은 쿠키는 401
        HttpResponse<String> logout = send("POST", "/api/auth/logout", cookies, rotatedXsrf, null);
        assertThat(logout.statusCode()).isEqualTo(204);
        assertThat(setCookie(logout, "JSESSIONID")).contains("Max-Age=0");
        assertThat(send("GET", "/api/auth/me", cookies, null, null).statusCode()).isEqualTo(401);
    }
}
