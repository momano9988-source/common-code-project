package com.ccm.common.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.ccm.IntegrationTestSupport;
import com.ccm.account.domain.Account;
import com.ccm.account.repository.AccountRepository;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

/**
 * MockMvc 기반 통합 테스트 공통 부모(테스트용 컨트롤러 포함). 보안이 켜져 있으므로 기본 요청은
 * 테스트마다 만든 계정으로 로그인된 세션과 CSRF 쿠키·헤더를 가진다. 비로그인 요청은
 * {@link TestAuth#anonymous()}를 쓴다. 계정과 비밀번호는 실행 시 생성한 임의 값이다.
 */
@AutoConfigureMockMvc
@Import({CommonTestController.class, CommonWebTestSupport.TestAuthConfig.class})
public abstract class CommonWebTestSupport extends IntegrationTestSupport {

    /** 테스트가 만든 계정(평문 비밀번호는 테스트 메모리에만 존재). */
    public record TestAccount(Long id, String loginId, String password) {}

    @TestConfiguration
    static class TestAuthConfig {
        @Bean
        TestAuth testAuth() {
            return new TestAuth();
        }

        @Bean
        MockMvcBuilderCustomizer testAuthCustomizer(TestAuth testAuth) {
            return builder -> builder.defaultRequest(get("/").with(testAuth));
        }
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected TestAuth testAuth;

    @Autowired
    protected AccountRepository accountRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected Clock clock;

    /** 기본 요청의 로그인 계정(비밀번호 변경 불필요 상태). */
    protected TestAccount defaultAccount;

    private final List<Long> createdAccountIds = new ArrayList<>();

    @BeforeEach
    void setUpDefaultUser() {
        defaultAccount = createAccount(false);
        testAuth.use(sessionFor(defaultAccount));
    }

    @AfterEach
    void cleanUpAccounts() {
        accountRepository.deleteAllById(createdAccountIds);
        createdAccountIds.clear();
    }

    /** 임의 아이디·임의 비밀번호의 계정을 만든다. {@code passwordChangeRequired}가 true이면 생성 직후 상태(Y, 버전 0). */
    protected TestAccount createAccount(boolean passwordChangeRequired) {
        String loginId = "t" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String password = "a1" + UUID.randomUUID().toString().replace("-", "");
        OffsetDateTime now = OffsetDateTime.now(clock);
        Account account = Account.create(loginId, passwordEncoder.encode(password), "tester", now);
        if (!passwordChangeRequired) {
            account.changePasswordBySelf(passwordEncoder.encode(password), now);
        }
        account = accountRepository.save(account);
        createdAccountIds.add(account.getId());
        return new TestAccount(account.getId(), loginId, password);
    }

    /** 계정의 현재 DB 상태와 일치하는 로그인 세션을 만든다. */
    protected MockHttpSession sessionFor(TestAccount testAccount) {
        Account account = accountRepository.findById(testAccount.id()).orElseThrow();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("accountId", account.getId());
        session.setAttribute("loginId", account.getLoginId());
        session.setAttribute("passwordChangeRequired", account.isPasswordChangeRequired());
        session.setAttribute("credentialVersion", account.getCredentialVersion());
        return session;
    }
}
