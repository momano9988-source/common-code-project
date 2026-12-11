package com.ccm.account.service;

import com.ccm.account.domain.Account;
import com.ccm.account.repository.AccountRepository;
import com.ccm.common.audit.AuditLogger;
import com.ccm.common.audit.SystemUser;
import java.time.Clock;
import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 초기 admin 계정 생성 (ARCHITECTURE 5.3, REQ-011, REQ-012).
 *
 * <ul>
 *   <li>account 테이블에 계정이 1건도 없을 때만 동작한다. 계정이 있으면(admin이 삭제된 뒤여도) 아무것도 만들지 않는다.
 *   <li>환경변수 {@code CCM_INITIAL_ADMIN_PASSWORD}(속성 {@code ccm.initial-admin.password})를 읽어
 *       {@link PasswordPolicy}(DEC-022·DEC-043)를 통과하면 {@code admin}을 만든다. 컬럼 값은 DB_DESIGN 3.3.1
 *       (변경 필요 Y, 버전 0, 감사 {@code #SYSTEM}).
 *   <li>미지정·규칙 위반이면 예외로 컨텍스트 기동을 중단한다. 로그·예외 메시지에는 원인만 남기고 값은 출력하지 않는다.
 *   <li>계정이 있는데 환경변수가 남아 있으면 WARN만 남긴다(동작 영향 없음).
 * </ul>
 *
 * <p>모든 빈이 만들어진 뒤(Flyway·JPA 준비 후)이고 웹 서버가 요청을 받기 전에 실행되도록
 * {@link SmartInitializingSingleton}으로 구현했다. 복구 기동 모드(TASK-008, 5.7)에서는 실행하지 않아야 하며,
 * 그 분기는 TASK-008에서 이 빈의 등록 조건으로 연결한다.
 */
@Component
public class InitialAdminInitializer implements SmartInitializingSingleton {

    /** 환경변수 {@code CCM_INITIAL_ADMIN_PASSWORD}에 대응하는 속성 이름(Spring 환경변수 매핑 규칙). */
    public static final String PROPERTY = "ccm.initial-admin.password";

    public static final String ENV_NAME = "CCM_INITIAL_ADMIN_PASSWORD";
    public static final String ADMIN_LOGIN_ID = "admin";
    public static final String REMAINING_ENV_WARNING = "초기 admin 비밀번호 환경변수가 남아 있습니다. 제거하세요.";

    private static final Logger log = LoggerFactory.getLogger(InitialAdminInitializer.class);
    private static final String AUDIT_EVENT = "INITIAL_ADMIN_CREATED";

    /** 기동 중단 사유. 메시지에는 원인만 담고 환경변수 값은 담지 않는다. */
    public static class InitialAdminException extends IllegalStateException {
        public InitialAdminException(String message) {
            super(message);
        }
    }

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final AuditLogger audit;
    private final Environment environment;
    private final TransactionTemplate tx;

    public InitialAdminInitializer(
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            Clock clock,
            AuditLogger audit,
            Environment environment,
            PlatformTransactionManager transactionManager) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.audit = audit;
        this.environment = environment;
        this.tx = new TransactionTemplate(transactionManager);
    }

    @Override
    public void afterSingletonsInstantiated() {
        initialize();
    }

    /** 계정 0건이면 admin을 만든다. 규칙을 지키지 못하면 {@link InitialAdminException}을 던진다. */
    public void initialize() {
        String password = environment.getProperty(PROPERTY);
        tx.executeWithoutResult(status -> {
            if (accountRepository.count() > 0) {
                if (password != null && !password.isEmpty()) {
                    log.warn(REMAINING_ENV_WARNING);
                }
                return;
            }
            createAdmin(password);
        });
    }

    private void createAdmin(String password) {
        if (password == null || password.isEmpty()) {
            throw fail("NOT_SET", "계정이 없는 상태에서 초기 admin 비밀번호 환경변수(" + ENV_NAME + ")가 지정되지 않았습니다.");
        }
        if (!PasswordPolicy.isSatisfiedBy(password)) {
            throw fail(
                    "POLICY_VIOLATION",
                    "초기 admin 비밀번호 환경변수(" + ENV_NAME + ") 값이 비밀번호 규칙을 만족하지 않습니다. "
                            + "(영문·숫자를 포함한 8~64자, 영문·숫자·특수문자만 사용, 공백 불가)");
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        accountRepository.saveAndFlush(
                Account.create(ADMIN_LOGIN_ID, passwordEncoder.encode(password), SystemUser.ID, now));
        audit.warn(AUDIT_EVENT, "actor", SystemUser.ID, "loginId", ADMIN_LOGIN_ID, "result", "SUCCESS");
    }

    private InitialAdminException fail(String reasonCode, String message) {
        audit.warn(AUDIT_EVENT, "actor", SystemUser.ID, "loginId", ADMIN_LOGIN_ID, "result", "FAILED", "reason", reasonCode);
        log.error("{} 기동을 중단합니다.", message);
        return new InitialAdminException(message);
    }
}
