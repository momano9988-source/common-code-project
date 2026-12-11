package com.ccm.common.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import com.ccm.common.support.LogCapture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuditLoggerTest {

    @Test
    @DisplayName("REQ-008 감사 로그는 '[AUDIT] EVENT key=value' 고정 형식이다")
    void 고정_형식이다() {
        assertThat(AuditLogger.format("LOGIN_SUCCESS", "loginId", "admin", "ip", "10.0.0.1"))
                .isEqualTo("[AUDIT] LOGIN_SUCCESS loginId=admin ip=10.0.0.1");
        assertThat(AuditLogger.format("NO_ARGS")).isEqualTo("[AUDIT] NO_ARGS");
    }

    @Test
    @DisplayName("REQ-008 값에 공백·따옴표·줄바꿈이 있어도 한 줄이며 null은 '-'다")
    void 특수문자는_한_줄로_정리된다() {
        String line = AuditLogger.format(
                "X", "reason", "계정 삭제", "q", "a\"b", "n", null, "e", "", "c", "a\nb\r\n[AUDIT] FAKE");

        assertThat(line).doesNotContain("\n").doesNotContain("\r");
        assertThat(line).contains("reason=\"계정 삭제\"").contains("q=\"a\\\"b\"").contains("n=-").contains("e=\"\"");
        assertThat(line).contains("c=\"a b  [AUDIT] FAKE\"");
    }

    @Test
    @DisplayName("REQ-008 키·값이 쌍이 아니면 예외다")
    void 쌍이_아니면_예외다() {
        assertThatThrownBy(() -> AuditLogger.format("X", "only-key")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("REQ-008 info·warn·error 메서드는 해당 레벨로 기록한다")
    void 레벨별로_기록한다() {
        AuditLogger audit = new AuditLogger();
        try (LogCapture capture = new LogCapture()) {
            audit.info("A", "k", "v");
            audit.warn("B", "k", "v");
            audit.error("C", "k", "v");

            assertThat(capture.events()).extracting(ILoggingEvent::getLevel)
                    .containsExactly(Level.INFO, Level.WARN, Level.ERROR);
            assertThat(capture.events()).extracting(ILoggingEvent::getFormattedMessage)
                    .containsExactly("[AUDIT] A k=v", "[AUDIT] B k=v", "[AUDIT] C k=v");
        }
    }
}
