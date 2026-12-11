package com.ccm.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import com.ccm.account.domain.Account;
import com.ccm.account.repository.AccountRepository;
import com.ccm.account.service.InitialAdminInitializer.InitialAdminException;
import com.ccm.common.audit.AuditLogger;
import com.ccm.common.support.LogCapture;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

/** InitialAdminInitializer 규칙 단위 테스트(저장소는 모의). 실제 기동·DB 검증은 InitialAdminStartupTest. */
class InitialAdminInitializerTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-11T00:00:00Z"), ZoneId.of("Asia/Seoul"));

    private final AccountRepository repository = mock(AccountRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);

    private InitialAdminInitializer initializer(String password) {
        MockEnvironment env = new MockEnvironment();
        if (password != null) {
            env.setProperty(InitialAdminInitializer.PROPERTY, password);
        }
        when(txManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(encoder.encode(any())).thenReturn("{bcrypt}hash-for-test");
        return new InitialAdminInitializer(repository, encoder, CLOCK, new AuditLogger(), env, txManager);
    }

    /** 정책을 만족하는 실행 시 생성 값. */
    private static String validPassword() {
        return "a1" + UUID.randomUUID().toString().replace("-", "");
    }

    @Test
    @DisplayName("REQ-011 REQ-012 계정 0건 + 유효한 값 → admin 1건 저장(변경 필요 Y, 버전 0, 감사 #SYSTEM, 해시만 저장)")
    void 계정이_없고_값이_유효하면_admin을_만든다() {
        when(repository.count()).thenReturn(0L);
        String password = validPassword();

        initializer(password).initialize();

        ArgumentCaptor<Account> saved = ArgumentCaptor.forClass(Account.class);
        verify(repository).saveAndFlush(saved.capture());
        Account admin = saved.getValue();
        assertThat(admin.getLoginId()).isEqualTo("admin");
        assertThat(admin.isPasswordChangeRequired()).isTrue();
        assertThat(admin.getCredentialVersion()).isZero();
        assertThat(admin.getCreatedBy()).isEqualTo("#SYSTEM");
        assertThat(admin.getUpdatedBy()).isEqualTo("#SYSTEM");
        assertThat(admin.getPasswordHash()).isEqualTo("{bcrypt}hash-for-test").doesNotContain(password);
        verify(encoder).encode(password);
    }

    @Test
    @DisplayName("REQ-011 REQ-012 계정 0건 + 값 미지정(null·빈 값) → 기동 중단, 저장 없음")
    void 값이_없으면_기동을_중단한다() {
        when(repository.count()).thenReturn(0L);

        assertThatThrownBy(() -> initializer(null).initialize())
                .isInstanceOf(InitialAdminException.class)
                .hasMessageContaining("지정되지 않았습니다");
        assertThatThrownBy(() -> initializer("").initialize()).isInstanceOf(InitialAdminException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    /** 규칙 위반 값(실행 시 생성). 유효 값 u(영문·숫자 34자)에서 한 가지씩만 어긋나게 만든다. */
    static Stream<String> violations() {
        String u = validPassword();
        return Stream.of(
                u.substring(0, 7), // 7자
                "x".repeat(65), // 65자 + 숫자 없음
                "a1" + "b".repeat(63), // 65자
                "a".repeat(12), // 숫자 없음
                "1".repeat(12), // 영문 없음
                u + " " + u, // 공백
                " " + u, // 앞 공백(정규화 안 함)
                u + "\t", // 탭
                u + "\n", // 줄바꿈
                u + "가나다", // 한글(DEC-043)
                u + "\uD83D\uDE00", // 이모지
                "가".repeat(30) + "a1"); // 한글 62자 + a1 (BCrypt 72바이트 초과 사례)
    }

    @ParameterizedTest
    @MethodSource("violations")
    @DisplayName("REQ-011 REQ-012 DEC-043 계정 0건 + 규칙 위반 값 → 기동 중단, 저장·인코딩 없음, 메시지에 값 없음")
    void 규칙_위반이면_기동을_중단한다(String bad) {
        when(repository.count()).thenReturn(0L);

        assertThatThrownBy(() -> initializer(bad).initialize())
                .isInstanceOf(InitialAdminException.class)
                .hasMessageContaining("규칙")
                .satisfies(e -> assertThat(e.getMessage()).doesNotContain(bad));
        verify(repository, never()).saveAndFlush(any());
        verify(encoder, never()).encode(any());
    }

    @Test
    @DisplayName("REQ-011 계정이 있고 값이 없으면 아무것도 하지 않는다(경고·감사 로그 없음)")
    void 계정이_있으면_아무것도_하지_않는다() {
        when(repository.count()).thenReturn(1L);

        try (LogCapture capture = new LogCapture()) {
            initializer(null).initialize();
            initializer("").initialize();

            assertThat(capture.events().stream().map(ILoggingEvent::getFormattedMessage))
                    .doesNotContain("초기 admin 비밀번호 환경변수가 남아 있습니다. 제거하세요.")
                    .noneMatch(m -> m.contains("[AUDIT]"));
        }
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("REQ-011 계정이 있고 값이 남아 있으면 WARN 1회, 값은 로그에 없다")
    void 계정이_있고_값이_남아_있으면_경고한다() {
        when(repository.count()).thenReturn(2L);
        String password = validPassword();

        try (LogCapture capture = new LogCapture()) {
            initializer(password).initialize();

            var warnings = capture.events().stream()
                    .filter(e -> e.getLevel() == Level.WARN)
                    .toList();
            assertThat(warnings).hasSize(1);
            assertThat(warnings.getFirst().getFormattedMessage())
                    .isEqualTo("초기 admin 비밀번호 환경변수가 남아 있습니다. 제거하세요.");
            assertThat(capture.allMessages()).doesNotContain(password);
        }
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("REQ-011 감사 로그: 생성 성공은 WARN, #SYSTEM, 결과 포함, 값·해시 미출력")
    void 생성_감사_로그() {
        when(repository.count()).thenReturn(0L);
        String password = validPassword();

        try (LogCapture capture = new LogCapture()) {
            initializer(password).initialize();

            var audits = capture.events().stream()
                    .filter(e -> e.getFormattedMessage().startsWith("[AUDIT]"))
                    .toList();
            assertThat(audits).hasSize(1);
            assertThat(audits.getFirst().getLevel()).isEqualTo(Level.WARN);
            assertThat(audits.getFirst().getFormattedMessage())
                    .isEqualTo("[AUDIT] INITIAL_ADMIN_CREATED actor=#SYSTEM loginId=admin result=SUCCESS");
            assertThat(capture.allMessages()).doesNotContain(password).doesNotContain("hash-for-test");
        }
    }

    @Test
    @DisplayName("REQ-011 감사 로그: 규칙 위반 실패도 WARN으로 #SYSTEM·결과를 남기고 값은 출력하지 않는다")
    void 실패_감사_로그() {
        when(repository.count()).thenReturn(0L);
        String bad = "a1 " + UUID.randomUUID();

        try (LogCapture capture = new LogCapture()) {
            assertThatThrownBy(() -> initializer(bad).initialize()).isInstanceOf(InitialAdminException.class);

            assertThat(capture.allMessages())
                    .contains("[AUDIT] INITIAL_ADMIN_CREATED actor=#SYSTEM loginId=admin result=FAILED reason=POLICY_VIOLATION")
                    .doesNotContain(bad)
                    .doesNotContain(bad.substring(3));
        }
    }

    @Test
    @DisplayName("REQ-011 환경변수 CCM_INITIAL_ADMIN_PASSWORD가 속성 ccm.initial-admin.password로 매핑된다")
    void 환경변수_이름_매핑() {
        StandardEnvironment env = new StandardEnvironment();
        env.getPropertySources().replace(
                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                new SystemEnvironmentPropertySource(
                        StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                        Map.of(InitialAdminInitializer.ENV_NAME, "mapped-value")));
        env.getPropertySources().addLast(new MapPropertySource("empty", Map.of()));

        assertThat(env.getProperty(InitialAdminInitializer.PROPERTY)).isEqualTo("mapped-value");
    }
}
