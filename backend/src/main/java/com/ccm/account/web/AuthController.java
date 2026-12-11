package com.ccm.account.web;

import com.ccm.account.domain.Account;
import com.ccm.account.dto.AuthUserResponse;
import com.ccm.account.dto.LoginRequest;
import com.ccm.account.dto.PasswordChangeRequest;
import com.ccm.account.service.AuthService;
import com.ccm.common.api.ApiResponse;
import com.ccm.common.api.ErrorResponse.FieldErrorItem;
import com.ccm.common.audit.AuditLogger;
import com.ccm.common.error.FieldValidationException;
import com.ccm.common.error.ValidationMessages;
import com.ccm.common.logging.MdcKeys;
import com.ccm.common.security.CurrentUser;
import com.ccm.common.security.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 인증 API (API-15~18, API_SPEC 6절). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CurrentUser currentUser;
    private final CsrfTokenRepository csrfTokenRepository;
    private final AuditLogger audit;

    public AuthController(
            AuthService authService,
            CurrentUser currentUser,
            CsrfTokenRepository csrfTokenRepository,
            AuditLogger audit) {
        this.authService = authService;
        this.currentUser = currentUser;
        this.csrfTokenRepository = csrfTokenRepository;
        this.audit = audit;
    }

    /**
     * API-15 로그인. 아이디·비밀번호 중 <b>하나라도</b> 빈 값이면 계정 조회 전에 400 {@code VALIDATION_FAILED}
     * (빈 필드만 fieldErrors, DEC-045·API_SPEC 6.1). 공백뿐인 비밀번호는 빈 값이 아니라 401 {@code AUTH_LOGIN_FAILED}가 된다.
     * 이미 로그인 상태이면 기존 세션을 버리고 새 세션(새 세션 ID)으로 로그인한다.
     */
    @PostMapping("/login")
    public ApiResponse<AuthUserResponse> login(
            @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        if (body.isLoginIdBlank() || body.isPasswordBlank()) {
            List<FieldErrorItem> items = new ArrayList<>();
            if (body.isLoginIdBlank()) {
                items.add(new FieldErrorItem("loginId", ValidationMessages.REQUIRED));
            }
            if (body.isPasswordBlank()) {
                items.add(new FieldErrorItem("password", ValidationMessages.REQUIRED));
            }
            throw new FieldValidationException(items);
        }
        Account account = authService.authenticate(
                body.loginId(), body.password() == null ? "" : body.password(), request.getRemoteAddr());

        HttpSession previous = request.getSession(false);
        if (previous != null) {
            previous.invalidate();
        }
        HttpSession session = request.getSession(true);
        SessionUser user = SessionUser.of(account);
        user.writeTo(session);
        rotateCsrfToken(request, response);
        MDC.put(MdcKeys.LOGIN_ID, user.loginId());
        return ApiResponse.of(new AuthUserResponse(user.loginId(), user.passwordChangeRequired()));
    }

    /** API-16 로그아웃. 비로그인 상태에서도 204. */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            SessionUser user = SessionUser.read(session);
            session.invalidate();
            if (user != null) {
                audit.info("LOGOUT", "loginId", user.loginId(), "reason", "LOGOUT");
            }
        }
        response.addHeader(HttpHeaders.SET_COOKIE, expiredSessionCookie(request).toString());
        rotateCsrfToken(request, response);
        return ResponseEntity.noContent().build();
    }

    /** API-17 로그인 사용자 조회. 비로그인 401은 보안 필터가 응답한다. */
    @GetMapping("/me")
    public ApiResponse<AuthUserResponse> me() {
        SessionUser user = currentUser.require();
        return ApiResponse.of(new AuthUserResponse(user.loginId(), user.passwordChangeRequired()));
    }

    /** API-18 본인 비밀번호 변경. 본인 세션은 유지하고 플래그·버전을 갱신한다(다른 세션은 버전 불일치로 무효). */
    @PutMapping("/password")
    public ApiResponse<AuthUserResponse> changePassword(
            @Valid @RequestBody PasswordChangeRequest body, HttpServletRequest request) {
        SessionUser user = currentUser.require();
        int newVersion = authService.changeOwnPassword(user, body.currentPassword(), body.newPassword());
        SessionUser.applySelfPasswordChange(request.getSession(false), newVersion);
        return ApiResponse.of(new AuthUserResponse(user.loginId(), false), "비밀번호가 변경되었습니다.");
    }

    /** 로그인·로그아웃 시 CSRF 토큰을 재발급한다(API_SPEC 1.5-3). 프론트는 요청마다 쿠키에서 읽는다. */
    private void rotateCsrfToken(HttpServletRequest request, HttpServletResponse response) {
        CsrfToken token = csrfTokenRepository.generateToken(request);
        csrfTokenRepository.saveToken(token, request, response);
    }

    private static ResponseCookie expiredSessionCookie(HttpServletRequest request) {
        var config = request.getServletContext().getSessionCookieConfig();
        String path = config.getPath() != null ? config.getPath()
                : (request.getContextPath().isEmpty() ? "/" : request.getContextPath());
        return ResponseCookie.from(config.getName() != null ? config.getName() : "JSESSIONID", "")
                .path(path)
                .maxAge(0)
                .httpOnly(true)
                .secure(config.isSecure() || request.isSecure())
                .sameSite("Lax")
                .build();
    }
}
