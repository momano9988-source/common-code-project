package com.ccm.common.security;

import com.ccm.account.repository.AccountRepository;
import com.ccm.common.audit.AuditLogger;
import com.ccm.common.error.ErrorCode;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderNotFoundException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;

/**
 * 보안 설정 (ARCHITECTURE 5.1~5.5, API_SPEC 1.5).
 *
 * <ul>
 *   <li>접근 규칙: 정적 리소스·SPA 경로·로그인·로그아웃 허용, 그 외 {@code /api/**}는 로그인 필요.
 *       변경 강제 검사는 {@link PasswordChangeRequiredFilter}.
 *   <li>미인증 401 {@code AUTH_UNAUTHENTICATED}, CSRF 오류 403 {@code AUTH_CSRF_INVALID} - 모두 JSON.
 *       리다이렉트·로그인 폼·HTTP Basic은 쓰지 않는다.
 *   <li>CSRF: 쿠키 {@code XSRF-TOKEN}(HttpOnly 아님) 값을 그대로 헤더 {@code X-XSRF-TOKEN}에 넣는 방식
 *       (BREACH용 XOR 인코딩을 쓰지 않는 평문 핸들러).
 *   <li>인증 정보는 보안 컨텍스트를 세션에 저장하지 않고, 세션의 4개 속성({@link SessionUser})에서 매 요청
 *       {@link AccountSessionValidationFilter}가 만든다. 요청 캐시(세션 생성)는 끈다.
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public CsrfTokenRepository csrfTokenRepository() {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookieCustomizer(cookie -> cookie.sameSite("Lax"));
        return repository;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CsrfTokenRepository csrfTokenRepository,
            AccountRepository accountRepository,
            SecurityErrorResponder errorResponder,
            AuditLogger audit)
            throws Exception {
        CsrfCookieFilter csrfCookieFilter = new CsrfCookieFilter();
        AccountSessionValidationFilter sessionFilter =
                new AccountSessionValidationFilter(accountRepository, errorResponder, audit);
        PasswordChangeRequiredFilter changeRequiredFilter = new PasswordChangeRequiredFilter(errorResponder);

        http.httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .logout(logout -> logout.disable())
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                .securityContext(context ->
                        context.securityContextRepository(new RequestAttributeSecurityContextRepository()))
                .csrf(csrf -> csrf.csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/logout").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll())
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint((request, response, e) ->
                                errorResponder.write(response, ErrorCode.AUTH_UNAUTHENTICATED))
                        .accessDeniedHandler((request, response, e) -> errorResponder.write(
                                response,
                                e instanceof CsrfException
                                        ? ErrorCode.AUTH_CSRF_INVALID
                                        : ErrorCode.AUTH_UNAUTHENTICATED)))
                .addFilterAfter(csrfCookieFilter, CsrfFilter.class)
                .addFilterAfter(sessionFilter, CsrfCookieFilter.class)
                .addFilterAfter(changeRequiredFilter, AccountSessionValidationFilter.class);
        return http.build();
    }

    /**
     * 로그인은 {@code AuthService}가 처리하고 필터 기반 인증은 쓰지 않는다. 이 빈이 없으면 Spring Boot가
     * 임시 사용자와 임시 비밀번호(로그 출력)를 만들므로, 항상 실패하는 관리자로 대체한다.
     */
    @Bean
    public AuthenticationManager authenticationManager() {
        return authentication -> {
            throw new ProviderNotFoundException("필터 기반 인증을 사용하지 않습니다.");
        };
    }
}
