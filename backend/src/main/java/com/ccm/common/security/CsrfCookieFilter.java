package com.ccm.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * CSRF 토큰 쿠키({@code XSRF-TOKEN}) 발급 (API_SPEC 1.5-1). Spring Security의 토큰은 지연 로딩이라 읽지 않으면
 * 쿠키가 쓰이지 않는다. 응답 상태(200/401)와 무관하게 쿠키가 없으면 발급되도록 매 요청 토큰을 한 번 읽는다.
 * 쿠키가 이미 있으면 새로 쓰지 않는다.
 */
public class CsrfCookieFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Object token = request.getAttribute(CsrfToken.class.getName());
        if (token instanceof CsrfToken csrfToken) {
            csrfToken.getToken();
        }
        chain.doFilter(request, response);
    }
}
