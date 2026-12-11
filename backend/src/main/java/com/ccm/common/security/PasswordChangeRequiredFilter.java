package com.ccm.common.security;

import com.ccm.common.error.ErrorCode;
import com.ccm.common.util.RequestPaths;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 비밀번호 변경 강제 (ARCHITECTURE 5.4). 세션 플래그가 변경 필요(Y)이면 5.1 표의 허용 API
 * (로그인·me·password·로그아웃) 외 모든 {@code /api/**}에 403 {@code AUTH_PASSWORD_CHANGE_REQUIRED}를 응답한다.
 * {@link AccountSessionValidationFilter} 다음에 실행되어야 한다.
 */
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {

    private final SecurityErrorResponder errorResponder;

    public PasswordChangeRequiredFilter(SecurityErrorResponder errorResponder) {
        this.errorResponder = errorResponder;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !RequestPaths.isApi(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.getPrincipal() instanceof SessionUser user
                && user.passwordChangeRequired()
                && !isAllowed(request)) {
            errorResponder.write(response, ErrorCode.AUTH_PASSWORD_CHANGE_REQUIRED);
            return;
        }
        chain.doFilter(request, response);
    }

    private static boolean isAllowed(HttpServletRequest request) {
        return RequestPaths.is(request, "GET", "/api/auth/me")
                || RequestPaths.is(request, "PUT", "/api/auth/password")
                || RequestPaths.is(request, "POST", "/api/auth/logout")
                || RequestPaths.is(request, "POST", "/api/auth/login");
    }
}
