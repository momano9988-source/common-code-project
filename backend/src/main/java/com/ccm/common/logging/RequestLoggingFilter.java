package com.ccm.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 요청마다 MDC {@code traceId}·{@code loginId}를 설정하고 {@code /api/**} 요청을 1건 1줄로 기록한다
 * (ARCHITECTURE 8.1). 정적 리소스는 기록하지 않으며 요청 본문은 절대 기록하지 않는다.
 *
 * <p>보안 필터(TASK-005)보다 먼저 실행되도록 최우선 순서로 둔다. 로그인 사용자 아이디는 이후 필터가
 * {@link MdcKeys#LOGIN_ID}를 덮어쓴다.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        MDC.put(MdcKeys.TRACE_ID, TraceIds.newId());
        MDC.put(MdcKeys.LOGIN_ID, MdcKeys.NO_LOGIN);
        long start = System.nanoTime();
        boolean failed = false;
        try {
            chain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException e) {
            failed = true;
            throw e;
        } finally {
            if (isApiRequest(request)) {
                long elapsedMs = (System.nanoTime() - start) / 1_000_000;
                int status = failed ? HttpServletResponse.SC_INTERNAL_SERVER_ERROR : response.getStatus();
                log.info("{} {} {} {}ms", request.getMethod(), uriWithQuery(request), status, elapsedMs);
            }
            MDC.remove(MdcKeys.TRACE_ID);
            MDC.remove(MdcKeys.LOGIN_ID);
        }
    }

    private static boolean isApiRequest(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return path.equals("/api") || path.startsWith("/api/");
    }

    private static String uriWithQuery(HttpServletRequest request) {
        String query = request.getQueryString();
        return query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;
    }
}
