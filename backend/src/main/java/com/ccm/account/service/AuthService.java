package com.ccm.account.service;

import com.ccm.account.domain.Account;
import com.ccm.account.repository.AccountRepository;
import com.ccm.common.audit.AuditLogger;
import com.ccm.common.error.BusinessException;
import com.ccm.common.error.ErrorCode;
import com.ccm.common.error.FieldValidationException;
import com.ccm.common.security.SessionUser;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 인증·본인 비밀번호 변경 (ARCHITECTURE 5.2, 5.4). 세션 처리는 컨트롤러가 한다.
 * 비밀번호·해시는 로그에 남기지 않는다(8.4).
 */
@Service
public class AuthService {

    /** BCrypt는 72바이트까지만 처리한다. 초과 입력은 인코더가 예외를 던지므로 불일치로 취급한다. */
    private static final int BCRYPT_MAX_BYTES = 72;

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final AuditLogger audit;
    /** 없는 아이디도 해시 비교를 한 번 수행해 응답 시간으로 아이디 존재를 알 수 없게 한다. */
    private final String dummyHash;

    public AuthService(
            AccountRepository accountRepository, PasswordEncoder passwordEncoder, Clock clock, AuditLogger audit) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.audit = audit;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /**
     * API-15 인증. 아이디 존재 여부와 무관하게 실패는 같은 오류다.
     *
     * @param normalizedLoginId 정규화(앞뒤 공백 제거·소문자)된 아이디
     */
    @Transactional(readOnly = true)
    public Account authenticate(String normalizedLoginId, String password, String clientIp) {
        Account account = accountRepository.findByLoginId(normalizedLoginId).orElse(null);
        boolean matched = matches(password, account != null ? account.getPasswordHash() : dummyHash);
        if (account == null || !matched) {
            audit.warn("LOGIN_FAILED", "loginId", normalizedLoginId, "ip", clientIp);
            throw new BusinessException(ErrorCode.AUTH_LOGIN_FAILED);
        }
        audit.info("LOGIN_SUCCESS", "loginId", account.getLoginId(), "ip", clientIp);
        return account;
    }

    /**
     * API-18 본인 비밀번호 변경. 처리 순서: 현재 비밀번호 확인 → 규칙 검증 → 현재와 동일 불허 → 저장.
     *
     * @return 변경 후 {@code credential_version}(호출자가 본인 세션에 반영한다)
     */
    @Transactional
    public int changeOwnPassword(SessionUser user, String currentPassword, String newPassword) {
        Account account = accountRepository
                .findByLoginIdForUpdate(user.loginId())
                .filter(a -> a.getId().equals(user.accountId()) && a.getCredentialVersion() == user.credentialVersion())
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_UNAUTHENTICATED));

        if (!matches(currentPassword, account.getPasswordHash())) {
            throw new BusinessException(ErrorCode.AUTH_CURRENT_PASSWORD_MISMATCH);
        }
        if (!PasswordPolicy.isSatisfiedBy(newPassword)) {
            throw new FieldValidationException("newPassword", PasswordPolicy.VIOLATION_REASON);
        }
        if (matches(newPassword, account.getPasswordHash())) {
            throw new BusinessException(ErrorCode.AUTH_PASSWORD_SAME_AS_CURRENT);
        }

        boolean wasForced = account.isPasswordChangeRequired();
        account.changePasswordBySelf(passwordEncoder.encode(newPassword), OffsetDateTime.now(clock));
        audit.info("PASSWORD_CHANGED", "actor", account.getLoginId(), "target", account.getLoginId(), "scope", "SELF");
        if (wasForced) {
            audit.info("PASSWORD_FORCED_CHANGE_COMPLETED", "loginId", account.getLoginId());
        }
        return account.getCredentialVersion();
    }

    private boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null || rawPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            return false;
        }
        return passwordEncoder.matches(rawPassword, storedHash);
    }
}
