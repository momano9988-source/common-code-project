package com.ccm.account.service;

import com.ccm.account.domain.Account;
import com.ccm.account.dto.AccountCreateRequest;
import com.ccm.account.dto.AccountListResponse;
import com.ccm.account.dto.AccountPasswordChangeRequest;
import com.ccm.account.dto.AccountResponse;
import com.ccm.account.repository.AccountRepository;
import com.ccm.common.audit.AuditLogger;
import com.ccm.common.error.BusinessException;
import com.ccm.common.error.ErrorCode;
import com.ccm.common.error.FieldValidationException;
import com.ccm.common.error.ValidationMessages;
import com.ccm.common.security.SessionUser;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 계정 관리 (API-19~22, ARCHITECTURE 5.4~5.6, 6.7). API 1회 = 트랜잭션 1개. 등록자·수정자 등 수행자는
 * 컨트롤러가 {@code CurrentUser}에서 얻어 넘긴다. 비밀번호·해시는 로그에 남기지 않는다(8.4).
 */
@Service
public class AccountService {

    private static final String UNIQUE_VIOLATION = "23505";
    /** BCrypt는 72바이트까지만 처리한다. 초과 입력은 불일치로 취급한다. */
    private static final int BCRYPT_MAX_BYTES = 72;

    /** API-21 처리 결과. 본인 변경이면 호출자가 {@code credentialVersion}을 본인 세션에 반영한다. */
    public record PasswordChangeResult(AccountResponse account, boolean self, int credentialVersion) {}

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final AuditLogger audit;

    public AccountService(
            AccountRepository accountRepository, PasswordEncoder passwordEncoder, Clock clock, AuditLogger audit) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.audit = audit;
    }

    /** API-19 목록: 아이디 오름차순, 페이징 없음. */
    @Transactional(readOnly = true)
    public AccountListResponse list(String currentLoginId) {
        List<AccountResponse> items = accountRepository.findAllByOrderByLoginIdAsc().stream()
                .map(a -> AccountResponse.of(a, currentLoginId))
                .toList();
        return new AccountListResponse(items);
    }

    /** API-20 등록: 항상 비밀번호 변경 필요(Y). 동시 등록의 UNIQUE 위반도 409로 변환한다. */
    @Transactional
    public AccountResponse create(AccountCreateRequest request, String actor) {
        if (accountRepository.findByLoginId(request.loginId()).isPresent()) {
            throw new BusinessException(ErrorCode.ACCOUNT_ID_DUPLICATE);
        }
        Account account = Account.create(request.loginId(), passwordEncoder.encode(request.password()), actor, now());
        try {
            accountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException e) {
            if (isUniqueViolation(e)) {
                throw new BusinessException(ErrorCode.ACCOUNT_ID_DUPLICATE);
            }
            throw e;
        }
        audit.info("ACCOUNT_CREATED", "actor", actor, "target", account.getLoginId());
        return AccountResponse.of(account, actor);
    }

    /**
     * API-21 비밀번호 변경. 처리 순서: 대상 잠금 조회(404) → [본인] 현재 비밀번호 필수·일치 → 규칙 → 현재와 동일 불허 → 저장.
     *
     * @param pathLoginId 경로 {@code {loginId}}(정규화는 여기서 한다)
     */
    @Transactional
    public PasswordChangeResult changePassword(SessionUser actor, String pathLoginId, AccountPasswordChangeRequest request) {
        String targetLoginId = LoginIdPolicy.normalize(pathLoginId);
        Account target = accountRepository
                .findByLoginIdForUpdate(targetLoginId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND));
        boolean self = target.getId().equals(actor.accountId());

        if (self) {
            String current = request.currentPassword();
            if (current == null || current.isEmpty()) {
                throw new FieldValidationException("currentPassword", ValidationMessages.REQUIRED);
            }
            if (!matches(current, target.getPasswordHash())) {
                throw new BusinessException(ErrorCode.AUTH_CURRENT_PASSWORD_MISMATCH);
            }
        }
        if (!PasswordPolicy.isSatisfiedBy(request.newPassword())) {
            throw new FieldValidationException("newPassword", PasswordPolicy.VIOLATION_REASON);
        }
        if (matches(request.newPassword(), target.getPasswordHash())) {
            throw new BusinessException(ErrorCode.AUTH_PASSWORD_SAME_AS_CURRENT);
        }

        boolean wasForced = target.isPasswordChangeRequired();
        String newHash = passwordEncoder.encode(request.newPassword());
        OffsetDateTime now = now();
        if (self) {
            target.changePasswordBySelf(newHash, now);
        } else {
            target.changePasswordByOther(newHash, actor.loginId(), now);
        }
        accountRepository.flush();
        audit.info(
                "PASSWORD_CHANGED", "actor", actor.loginId(), "target", target.getLoginId(), "scope",
                self ? "SELF" : "OTHER");
        if (self && wasForced) {
            audit.info("PASSWORD_FORCED_CHANGE_COMPLETED", "loginId", target.getLoginId());
        }
        return new PasswordChangeResult(
                AccountResponse.of(target, actor.loginId()), self, target.getCredentialVersion());
    }

    /**
     * API-22 삭제(물리). 계정 행 전체를 잠근 뒤 404 → 본인 409 → 마지막 1개 409 순으로 검사한다(6.7).
     */
    @Transactional
    public void delete(SessionUser actor, String pathLoginId) {
        String targetLoginId = LoginIdPolicy.normalize(pathLoginId);
        List<Account> all = accountRepository.findAllForUpdate();
        Account target = all.stream()
                .filter(a -> a.getLoginId().equals(targetLoginId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND));
        if (target.getId().equals(actor.accountId())) {
            throw new BusinessException(ErrorCode.ACCOUNT_DELETE_SELF);
        }
        if (all.size() <= 1) {
            throw new BusinessException(ErrorCode.ACCOUNT_DELETE_LAST);
        }
        accountRepository.delete(target);
        accountRepository.flush();
        audit.info("ACCOUNT_DELETED", "actor", actor.loginId(), "target", target.getLoginId());
    }

    private boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null || rawPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            return false;
        }
        return passwordEncoder.matches(rawPassword, storedHash);
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    private static boolean isUniqueViolation(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && UNIQUE_VIOLATION.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
