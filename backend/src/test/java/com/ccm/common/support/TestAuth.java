package com.ccm.common.support;

import jakarta.servlet.http.Cookie;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * MockMvc 기본 요청에 "로그인된 사용자 세션 + CSRF 쿠키/헤더"를 붙이는 후처리기(테스트 전용).
 * 세션이 이미 지정된 요청에는 세션을 덮어쓰지 않고, CSRF 쿠키·헤더가 이미 있으면 그대로 둔다.
 * 비로그인·CSRF 없음을 검증하는 테스트는 {@link #anonymous()}, {@link #noCsrfHeader()}를 사용한다.
 */
public final class TestAuth implements RequestPostProcessor {

    public static final String CSRF_COOKIE = "XSRF-TOKEN";
    public static final String CSRF_HEADER = "X-XSRF-TOKEN";

    private volatile MockHttpSession session;
    private final String csrfToken = UUID.randomUUID().toString();

    void use(MockHttpSession session) {
        this.session = session;
    }

    public String csrfToken() {
        return csrfToken;
    }

    @Override
    public MockHttpServletRequest postProcessRequest(MockHttpServletRequest request) {
        MockHttpSession current = session;
        if (current != null && request.getSession(false) == null) {
            request.setSession(current);
        }
        addCsrf(request, csrfToken);
        return request;
    }

    /** 세션·CSRF 쿠키·헤더를 모두 제거한 완전한 비로그인 요청. */
    public static RequestPostProcessor anonymous() {
        return request -> {
            request.setSession(null);
            request.setCookies();
            request.removeHeader(CSRF_HEADER);
            return request;
        };
    }

    /** CSRF 쿠키·헤더를 모두 제거한다(세션은 유지). */
    public static RequestPostProcessor noCsrf() {
        return request -> {
            request.setCookies();
            request.removeHeader(CSRF_HEADER);
            return request;
        };
    }

    /** CSRF 헤더만 제거(쿠키는 유지). */
    public static RequestPostProcessor noCsrfHeader() {
        return request -> {
            request.removeHeader(CSRF_HEADER);
            return request;
        };
    }

    /** 쿠키·헤더를 같은 값으로 지정한다. */
    public static RequestPostProcessor csrf(String token) {
        return request -> {
            request.setCookies();
            request.removeHeader(CSRF_HEADER);
            addCsrf(request, token);
            return request;
        };
    }

    /** 쿠키와 헤더를 서로 다른 값으로 지정한다. */
    public static RequestPostProcessor csrfMismatch(String cookieToken, String headerToken) {
        return request -> {
            request.setCookies(new Cookie(CSRF_COOKIE, cookieToken));
            request.removeHeader(CSRF_HEADER);
            request.addHeader(CSRF_HEADER, headerToken);
            return request;
        };
    }

    private static void addCsrf(MockHttpServletRequest request, String token) {
        boolean hasCookie = false;
        List<Cookie> cookies = new ArrayList<>();
        if (request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                cookies.add(c);
                hasCookie |= CSRF_COOKIE.equals(c.getName());
            }
        }
        if (!hasCookie) {
            cookies.add(new Cookie(CSRF_COOKIE, token));
            request.setCookies(cookies.toArray(Cookie[]::new));
        }
        if (request.getHeader(CSRF_HEADER) == null) {
            request.addHeader(CSRF_HEADER, token);
        }
    }
}
