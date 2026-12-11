package com.ccm.common.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ccm.common.support.CommonWebTestSupport;
import java.time.Clock;
import java.time.ZoneId;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class JsonTimeAndSpaTest extends CommonWebTestSupport {

    @Autowired
    private Clock clock;

    @Test
    @DisplayName("REQ-008 OffsetDateTime은 Asia/Seoul 기준 ISO-8601 오프셋(+09:00) 문자열로 직렬화된다")
    void 시각은_서울_오프셋으로_직렬화된다() throws Exception {
        // 컨트롤러는 UTC 값(05:03Z)을 반환한다.
        mockMvc.perform(get("/api/test/time"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.at").value("2026-12-10T14:03:00+09:00"));
    }

    @Test
    @DisplayName("REQ-008 Clock 빈은 Asia/Seoul 기준이다(테스트에서 대체 가능한 빈)")
    void Clock은_서울_기준이다() {
        assertThat(clock.getZone()).isEqualTo(ZoneId.of("Asia/Seoul"));
    }

    @Test
    @DisplayName("REQ-005 SPA 경로(/codes, /accounts/new)는 index.html을, /는 index.html 포워드를 응답한다")
    void SPA_경로는_index를_응답한다() throws Exception {
        for (String path : new String[] {"/codes", "/accounts/new", "/login"}) {
            mockMvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(content().string(Matchers.containsString("ccm-test-index")));
        }
        // MockMvc는 forward를 따라가지 않으므로 포워드 대상만 확인한다.
        mockMvc.perform(get("/")).andExpect(forwardedUrl("/index.html"));
    }

    @Test
    @DisplayName("REQ-005 정적 파일은 그대로 제공하고, 없는 정적 파일·/api/** 는 index.html로 포워드하지 않는다")
    void 정적_파일과_API는_포워드하지_않는다() throws Exception {
        mockMvc.perform(get("/assets/existing.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("existing")));
        mockMvc.perform(get("/assets/a.js")).andExpect(status().isNotFound());
        mockMvc.perform(get("/favicon.ico")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/x").accept(MediaType.ALL)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/x/y")).andExpect(status().isNotFound());
    }
}
