package com.ccm.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import com.ccm.CommonCodeApplication;
import com.ccm.account.service.InitialAdminInitializer.InitialAdminException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.Banner;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.context.event.ApplicationPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * 실제 기동 경로 검증(TASK-006): 계정 0건 기동에서 환경변수 값에 따른 성공·중단, 재기동 동작.
 * 다른 테스트와 계정 행이 섞이지 않도록 이 클래스 전용 PostgreSQL 컨테이너를 쓰고, 테스트마다 계정을 비운다.
 * 비밀번호 값은 모두 실행 시 생성한다.
 */
class InitialAdminStartupTest {

    private static final String WARNING = InitialAdminInitializer.REMAINING_ENV_WARNING;
    private static final PostgreSQLContainer DB =
            new PostgreSQLContainer("postgres:18.7").withPassword(UUID.randomUUID().toString());

    private static JdbcTemplate jdbc;

    @BeforeAll
    static void startDatabase() {
        DB.start();
        DriverManagerDataSource ds =
                new DriverManagerDataSource(DB.getJdbcUrl(), DB.getUsername(), DB.getPassword());
        jdbc = new JdbcTemplate(ds);
    }

    @AfterAll
    static void stopDatabase() {
        DB.stop();
    }

    @BeforeEach
    void emptyAccounts() {
        // 첫 기동 전에는 테이블이 없을 수 있다.
        Boolean exists = jdbc.queryForObject("SELECT to_regclass('public.account') IS NOT NULL", Boolean.class);
        if (Boolean.TRUE.equals(exists)) {
            jdbc.update("DELETE FROM account");
        }
    }

    /**
     * 앱을 기동하기 전에는 어펜더를 붙일 수 없다. Spring Boot는 컨텍스트가 닫힐 때마다 로깅 시스템을 해제하고 다음
     * 기동에서 다시 초기화하면서 기존 어펜더를 지우기 때문이다. 그래서 로깅 초기화가 끝난 뒤(ApplicationPreparedEvent,
     * 빈 생성 전) 어펜더를 붙인다.
     */
    static final class LateLogCapture implements ApplicationListener<ApplicationPreparedEvent>, AutoCloseable {
        private final Logger root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
        private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

        @Override
        public void onApplicationEvent(ApplicationPreparedEvent event) {
            if (!appender.isStarted()) {
                appender.start();
            }
            if (!root.isAttached(appender)) {
                root.addAppender(appender);
            }
        }

        List<ILoggingEvent> events() {
            return List.copyOf(appender.list);
        }

        String allMessages() {
            StringBuilder sb = new StringBuilder();
            events().forEach(e -> sb.append(e.getFormattedMessage()).append('\n'));
            return sb.toString();
        }

        @Override
        public void close() {
            root.detachAppender(appender);
            appender.stop();
        }
    }

    private static String validPassword() {
        return "a1" + UUID.randomUUID().toString().replace("-", "");
    }

    /** 앱 전체를 기동한다(웹 서버는 임의 포트). {@code password}가 null이면 값 없이 기동한다. */
    private static ConfigurableApplicationContext start(String password, LateLogCapture capture) {
        return new SpringApplicationBuilder(CommonCodeApplication.class)
                .listeners(capture)
                .web(WebApplicationType.SERVLET)
                .bannerMode(Banner.Mode.OFF)
                .run(
                        "--server.port=0",
                        "--spring.datasource.url=" + DB.getJdbcUrl(),
                        "--spring.datasource.username=" + DB.getUsername(),
                        "--spring.datasource.password=" + DB.getPassword(),
                        // 명령행 인자가 환경변수보다 우선하므로 작업 PC의 CCM_INITIAL_ADMIN_PASSWORD와 무관하다.
                        "--ccm.initial-admin.password=" + (password == null ? "" : password));
    }

    private static long accountCount() {
        return jdbc.queryForObject("SELECT count(*) FROM account", Long.class);
    }

    /** 예외 연쇄의 메시지와 로그 이벤트(메시지·예외)를 모두 이어 붙인 문자열. */
    private static String everythingLogged(LateLogCapture capture) {
        StringBuilder sb = new StringBuilder(capture.allMessages());
        for (ILoggingEvent e : capture.events()) {
            for (IThrowableProxy t = e.getThrowableProxy(); t != null; t = t.getCause()) {
                sb.append(t.getClassName()).append(' ').append(t.getMessage()).append('\n');
            }
        }
        return sb.toString();
    }

    private static boolean hasCause(Throwable e, Class<? extends Throwable> type) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (type.isInstance(t)) {
                return true;
            }
        }
        return false;
    }

    @Test
    @DisplayName("REQ-011 REQ-012 계정 0건 + 값 미지정 → 기동 실패, 계정 0건, 로그·예외에 원인만")
    void 값이_없으면_기동에_실패한다() {
        try (LateLogCapture capture = new LateLogCapture()) {
            assertThatThrownBy(() -> start(null, capture)).matches(e -> hasCause(e, InitialAdminException.class));

            assertThat(accountCount()).isZero();
            assertThat(everythingLogged(capture)).contains("지정되지 않았습니다").contains("CCM_INITIAL_ADMIN_PASSWORD");
        }
    }

    @Test
    @DisplayName("REQ-011 REQ-012 DEC-043 계정 0건 + 규칙 위반(공백·한글) → 기동 실패, 계정 0건, 로그·예외에 값 없음")
    void 규칙_위반이면_기동에_실패한다() {
        for (String bad : List.of("a1 " + UUID.randomUUID().toString().replace("-", ""),
                "a1" + UUID.randomUUID().toString().replace("-", "") + "가나다")) {
            try (LateLogCapture capture = new LateLogCapture()) {
                assertThatThrownBy(() -> start(bad, capture)).matches(e -> hasCause(e, InitialAdminException.class));

                assertThat(accountCount()).isZero();
                String logged = everythingLogged(capture);
                assertThat(logged).contains("규칙을 만족하지 않습니다");
                assertThat(logged).doesNotContain(bad).doesNotContain(bad.substring(3, 20));
            }
        }
    }

    @Test
    @DisplayName("REQ-011 REQ-012 계정 0건 + 유효한 값 → admin 1건(3.3.1 컬럼 값, {bcrypt} 해시, #SYSTEM), 값은 로그에 없음")
    void 유효한_값이면_admin이_만들어진다() {
        String password = validPassword();
        try (LateLogCapture capture = new LateLogCapture()) {
            try (ConfigurableApplicationContext context = start(password, capture)) {
                assertThat(accountCount()).isEqualTo(1);
                Map<String, Object> row = jdbc.queryForMap("SELECT * FROM account");
                assertThat(row.get("login_id")).isEqualTo("admin");
                assertThat(row.get("pw_change_required")).isEqualTo("Y");
                assertThat(row.get("credential_version")).isEqualTo(0);
                assertThat(row.get("created_by")).isEqualTo("#SYSTEM");
                assertThat(row.get("updated_by")).isEqualTo("#SYSTEM");
                assertThat(row.get("pw_changed_at")).isNotNull();
                assertThat(row.get("created_at")).isEqualTo(row.get("updated_at")).isInstanceOf(Timestamp.class);
                String hash = (String) row.get("password_hash");
                assertThat(hash).startsWith("{bcrypt}").doesNotContain(password);
                assertThat(context.getBean(PasswordEncoder.class).matches(password, hash)).isTrue();
            }

            List<ILoggingEvent> audits = capture.events().stream()
                    .filter(e -> e.getFormattedMessage().startsWith("[AUDIT] INITIAL_ADMIN_CREATED"))
                    .toList();
            assertThat(audits).hasSize(1);
            assertThat(audits.getFirst().getLevel()).isEqualTo(Level.WARN);
            assertThat(audits.getFirst().getFormattedMessage()).contains("actor=#SYSTEM").contains("result=SUCCESS");
            assertThat(everythingLogged(capture)).doesNotContain(password);
        }
    }

    @Test
    @DisplayName("REQ-011 계정 있음 + 값 없음 → 아무것도 하지 않고 기동 성공, WARN 없음")
    void 계정이_있고_값이_없으면_그냥_기동한다() {
        insertAccount("exist001");
        try (LateLogCapture capture = new LateLogCapture()) {
            try (ConfigurableApplicationContext context = start(null, capture)) {
                assertThat(context.isActive()).isTrue();
            }
            assertThat(accountCount()).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT login_id FROM account", String.class)).isEqualTo("exist001");
            assertThat(capture.allMessages()).doesNotContain(WARNING);
        }
    }

    @Test
    @DisplayName("REQ-011 계정 있음 + 값 남아 있음 → 계정 변경 없이 WARN 1회, 값은 출력하지 않는다(규칙 위반 값이어도 검증 안 함)")
    void 계정이_있고_값이_남아_있으면_경고만_한다() {
        insertAccount("exist002");
        String leftover = "a1 " + UUID.randomUUID().toString().replace("-", "");
        try (LateLogCapture capture = new LateLogCapture()) {
            try (ConfigurableApplicationContext context = start(leftover, capture)) {
                assertThat(context.isActive()).isTrue();
            }
            assertThat(accountCount()).isEqualTo(1);
            assertThat(capture.events().stream()
                            .filter(e -> e.getLevel() == Level.WARN && e.getFormattedMessage().equals(WARNING)))
                    .hasSize(1);
            assertThat(everythingLogged(capture)).doesNotContain(leftover.substring(3));
        }
    }

    @Test
    @DisplayName("REQ-011 admin 삭제 후(다른 계정 존재) 재기동해도 admin을 다시 만들지 않는다")
    void 삭제_후_재기동해도_재생성하지_않는다() {
        String password = validPassword();
        try (ConfigurableApplicationContext first = start(password, new LateLogCapture())) {
            assertThat(accountCount()).isEqualTo(1);
        }
        insertAccount("other001");
        jdbc.update("DELETE FROM account WHERE login_id = 'admin'");

        try (ConfigurableApplicationContext second = start(password, new LateLogCapture())) {
            assertThat(second.isActive()).isTrue();
        }

        assertThat(jdbc.queryForList("SELECT login_id FROM account", String.class)).containsExactly("other001");
    }

    @Test
    @DisplayName("REQ-011 admin 생성 후 같은 값으로 재기동하면 계정은 그대로 1건이고 WARN이 남는다")
    void 생성_후_재기동은_변경이_없다() {
        String password = validPassword();
        try (ConfigurableApplicationContext first = start(password, new LateLogCapture())) {
            assertThat(accountCount()).isEqualTo(1);
        }
        String hashBefore = jdbc.queryForObject("SELECT password_hash FROM account", String.class);

        try (LateLogCapture capture = new LateLogCapture()) {
            try (ConfigurableApplicationContext second = start(password, capture)) {
                assertThat(second.isActive()).isTrue();
            }
            assertThat(capture.allMessages()).contains(WARNING);
        }

        assertThat(accountCount()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT password_hash FROM account", String.class)).isEqualTo(hashBefore);
    }

    private static void insertAccount(String loginId) {
        // 실행 시 생성한 임의 값을 인코딩한 해시(고정 해시 문자열 없음).
        String hash = "{bcrypt}" + new BCryptPasswordEncoder().encode(UUID.randomUUID().toString());
        jdbc.update(
                "INSERT INTO account (login_id, password_hash, pw_change_required, created_by, updated_by)"
                        + " VALUES (?, ?, 'N', 'tester', 'tester')",
                loginId, hash);
    }

}
