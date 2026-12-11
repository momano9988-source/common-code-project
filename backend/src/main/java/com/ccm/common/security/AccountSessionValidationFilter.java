package com.ccm.common.security;

import com.ccm.account.domain.Account;
import com.ccm.account.repository.AccountRepository;
import com.ccm.common.audit.AuditLogger;
import com.ccm.common.error.ErrorCode;
import com.ccm.common.logging.MdcKeys;
import com.ccm.common.util.RequestPaths;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.slf4j.MDC;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 세션 검증 (ARCHITECTURE 5.5). {@code /api/**} 요청마다 세션의 {@code accountId}로 계정을 조회한다.
 * 계정이 없거나(삭제) {@code credential_version}이 세션 값과 다르면(다른 관리자의 변경, 복구 재지정)
 * 세션을 무효화하고 401 {@code AUTH_UNAUTHENTICATED}를 응답한다. 유효하면 인증 정보(보안 컨텍스트)와
 * MDC {@code loginId}를 설정한다.
 *
 * <p>로그인·로그아웃 요청은 검증하지 않는다(만료된 세션 쿠키가 남아 있어도 로그인할 수 있어야 한다).
 * 필터 순서: CSRF → 이 필터 → {@link PasswordChangeRequiredFilter}.
 */
public class AccountSessionValidationFilter extends OncePerRequestFilter {

    private final AccountRepository accountRepository;
    private final SecurityErrorResponder errorResponder;
    private final AuditLogger audit;

    public AccountSessionValidationFilter(
            AccountRepository accountRepository, SecurityErrorResponder errorResponder, AuditLogger audit) {
        this.accountRepository = accountRepository;
        this.errorResponder = errorResponder;
        this.audit = audit;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !RequestPaths.isApi(request)
                || RequestPaths.is(request, "POST", "/api/auth/login")
                || RequestPaths.is(request, "POST", "/api/auth/logout");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        SessionUser user = SessionUser.read(session);
        if (user == null) {
            chain.doFilter(request, response);
            return;
        }

        Optional<Account> account = accountRepository.findById(user.accountId());
        String reason = null;
        if (account.isEmpty()) {
            reason = "ACCOUNT_DELETED";
        } else if (account.get().getCredentialVersion() != user.credentialVersion()) {
            reason = "CREDENTIAL_CHANGED";
        }
        if (reason != null) {
            session.invalidate();
            audit.info("SESSION_INVALIDATED", "loginId", user.loginId(), "reason", reason);
            errorResponder.write(response, ErrorCode.AUTH_UNAUTHENTICATED);
            return;
        }

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user, null, List.of()));
        SecurityContextHolder.setContext(context);
        MDC.put(MdcKeys.LOGIN_ID, user.loginId());
        chain.doFilter(request, response);
    }
}
