package com.ccm.common.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.spi.ILoggingEvent;
import com.ccm.common.support.CommonWebTestSupport;
import com.ccm.common.support.LogCapture;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.MediaType;

class RequestLoggingFilterTest extends CommonWebTestSupport {

    private static List<ILoggingEvent> requestLogs(LogCapture capture) {
        return capture.events().stream()
                .filter(e -> e.getLoggerName().equals(RequestLoggingFilter.class.getName()))
                .toList();
    }

    @Test
    @DisplayName("REQ-008 /api/** 요청은 '메서드 URI?쿼리 상태 ms' 1줄로 기록하고 MDC에 traceId·로그인 아이디가 있다")
    void API_요청은_한_줄로_기록된다() throws Exception {
        try (LogCapture capture = new LogCapture()) {
            mockMvc.perform(get("/api/test/plain?x=1")).andExpect(status().isOk());

            List<ILoggingEvent> logs = requestLogs(capture);
            assertThat(logs).hasSize(1);
            assertThat(logs.getFirst().getFormattedMessage()).matches("GET /api/test/plain\\?x=1 200 \\d+ms");
            assertThat(logs.getFirst().getMDCPropertyMap().get("traceId")).hasSize(16);
            assertThat(logs.getFirst().getMDCPropertyMap()).containsEntry("loginId", defaultAccount.loginId());
        }
    }

    @Test
    @DisplayName("REQ-008 오류 응답의 상태도 요청 로그에 기록된다")
    void 오류_상태도_기록된다() throws Exception {
        try (LogCapture capture = new LogCapture()) {
            mockMvc.perform(get("/api/test/business")).andExpect(status().isNotFound());

            assertThat(requestLogs(capture)).singleElement()
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .asString()
                    .matches("GET /api/test/business 404 \\d+ms");
        }
    }

    @Test
    @DisplayName("REQ-008 요청 본문은 로그에 기록하지 않는다")
    void 요청_본문은_기록하지_않는다() throws Exception {
        String marker = "BODY_MARKER_" + System.nanoTime();
        try (LogCapture capture = new LogCapture()) {
            mockMvc.perform(post("/api/test/echo-body")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"secret\":\"" + marker + "\"}"))
                    .andExpect(status().isOk());

            assertThat(requestLogs(capture)).hasSize(1);
            assertThat(capture.allMessages()).doesNotContain(marker);
        }
    }

    @Test
    @DisplayName("REQ-008 정적 리소스와 SPA 경로 요청은 기록하지 않는다")
    void 정적_리소스는_기록하지_않는다() throws Exception {
        try (LogCapture capture = new LogCapture()) {
            mockMvc.perform(get("/assets/existing.js"));
            mockMvc.perform(get("/codes"));
            mockMvc.perform(get("/"));

            assertThat(requestLogs(capture)).isEmpty();
        }
    }

    @Test
    @DisplayName("REQ-008 요청이 끝나면 MDC가 정리되고 요청마다 traceId가 다르다")
    void MDC는_요청마다_정리된다() throws Exception {
        try (LogCapture capture = new LogCapture()) {
            mockMvc.perform(get("/api/test/plain"));
            mockMvc.perform(get("/api/test/plain"));

            List<ILoggingEvent> logs = requestLogs(capture);
            assertThat(logs).hasSize(2);
            assertThat(logs.get(0).getMDCPropertyMap().get("traceId"))
                    .isNotEqualTo(logs.get(1).getMDCPropertyMap().get("traceId"));
        }
        assertThat(MDC.get("traceId")).isNull();
        assertThat(MDC.get("loginId")).isNull();
    }
}
