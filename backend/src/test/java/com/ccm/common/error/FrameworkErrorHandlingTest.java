package com.ccm.common.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ccm.common.support.CommonWebTestSupport;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** DEC-044: /api/** 프레임워크 오류(404·405·406·415)를 공통 error 형식으로 응답한다. */
class FrameworkErrorHandlingTest extends CommonWebTestSupport {

    private final JsonMapper json = JsonMapper.builder().build();

    /** 공통 형식 검증: 5개 필드, fieldErrors·details·traceId는 null, 본문은 JSON. */
    private void assertCommonError(ResultActions actions, int status, String code, String message) throws Exception {
        MvcResult result = actions.andExpect(status().is(status))
                .andExpect(jsonPath("$.error.code").value(code))
                .andExpect(jsonPath("$.error.message").value(message))
                .andReturn();
        assertThat(result.getResponse().getContentType()).startsWith(MediaType.APPLICATION_JSON_VALUE);
        JsonNode error = json.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .get("error");
        assertThat(error.propertyNames())
                .containsExactlyInAnyOrder("code", "message", "fieldErrors", "details", "traceId");
        assertThat(error.get("fieldErrors").isNull()).isTrue();
        assertThat(error.get("details").isNull()).isTrue();
        assertThat(error.get("traceId").isNull()).isTrue();
    }

    @Test
    @DisplayName("REQ-008 없는 /api 경로(GET)는 404 API_NOT_FOUND 공통 형식이다 (DEC-044)")
    void 없는_API_경로_GET은_404다() throws Exception {
        assertCommonError(mockMvc.perform(get("/api/nothing/here")), 404, "API_NOT_FOUND", "요청한 기능을 찾을 수 없습니다.");
        assertCommonError(mockMvc.perform(get("/api")), 404, "API_NOT_FOUND", "요청한 기능을 찾을 수 없습니다.");
    }

    @Test
    @DisplayName("REQ-008 없는 /api 경로는 Accept가 HTML이어도 본문은 JSON이다 (DEC-044)")
    void 없는_API_경로는_Accept와_무관하게_JSON이다() throws Exception {
        assertCommonError(
                mockMvc.perform(get("/api/nothing").accept(MediaType.TEXT_HTML)),
                404, "API_NOT_FOUND", "요청한 기능을 찾을 수 없습니다.");
    }

    @Test
    @DisplayName("REQ-008 없는 /api 경로에 POST·PUT·DELETE를 보내도 405가 아니라 404 API_NOT_FOUND다 (DEC-044)")
    void 없는_API_경로의_쓰기_메서드는_404다() throws Exception {
        assertCommonError(mockMvc.perform(post("/api/nothing")), 404, "API_NOT_FOUND", "요청한 기능을 찾을 수 없습니다.");
        assertCommonError(mockMvc.perform(put("/api/nothing")), 404, "API_NOT_FOUND", "요청한 기능을 찾을 수 없습니다.");
        assertCommonError(mockMvc.perform(delete("/api/nothing")), 404, "API_NOT_FOUND", "요청한 기능을 찾을 수 없습니다.");
    }

    @Test
    @DisplayName("REQ-008 경로는 있으나 지원하지 않는 메서드는 405 METHOD_NOT_ALLOWED다 (DEC-044)")
    void 미지원_메서드는_405다() throws Exception {
        assertCommonError(
                mockMvc.perform(put("/api/test/plain")),
                405, "METHOD_NOT_ALLOWED", "지원하지 않는 요청 방식입니다.");
    }

    @Test
    @DisplayName("REQ-008 405 응답은 Allow 헤더를 유지한다 (DEC-044)")
    void 미지원_메서드는_Allow_헤더를_유지한다() throws Exception {
        mockMvc.perform(put("/api/test/plain")).andExpect(status().isMethodNotAllowed());
        MvcResult result = mockMvc.perform(put("/api/test/plain")).andReturn();
        assertThat(result.getResponse().getHeader("Allow")).contains("GET");
    }

    @Test
    @DisplayName("REQ-008 JSON을 허용하지 않는 Accept는 406 NOT_ACCEPTABLE이며 본문은 JSON이다 (DEC-044)")
    void Accept_불일치는_406이고_본문은_JSON이다() throws Exception {
        assertCommonError(
                mockMvc.perform(get("/api/test/plain").accept(MediaType.TEXT_HTML)),
                406, "NOT_ACCEPTABLE", "지원하지 않는 응답 형식입니다.");
        assertCommonError(
                mockMvc.perform(get("/api/test/plain").accept(MediaType.APPLICATION_XML)),
                406, "NOT_ACCEPTABLE", "지원하지 않는 응답 형식입니다.");
    }

    @Test
    @DisplayName("REQ-008 JSON이 아닌 Content-Type은 415 UNSUPPORTED_MEDIA_TYPE이다 (DEC-044)")
    void Content_Type_불일치는_415다() throws Exception {
        assertCommonError(
                mockMvc.perform(post("/api/test/echo-body").contentType(MediaType.TEXT_PLAIN).content("x")),
                415, "UNSUPPORTED_MEDIA_TYPE", "지원하지 않는 요청 형식입니다.");
    }

    @Test
    @DisplayName("REQ-008 Content-Type이 없는 본문 요청도 415 UNSUPPORTED_MEDIA_TYPE이다 (DEC-044)")
    void Content_Type_없음은_415다() throws Exception {
        assertCommonError(
                mockMvc.perform(post("/api/test/echo-body").content("{}")),
                415, "UNSUPPORTED_MEDIA_TYPE", "지원하지 않는 요청 형식입니다.");
    }

    @Test
    @DisplayName("REQ-005 /api가 아닌 경로는 공통 error 형식이 아니다 - SPA 경로는 index.html, 없는 정적 파일은 404 (DEC-044)")
    void API_외_경로는_기존_처리를_유지한다() throws Exception {
        mockMvc.perform(get("/codes")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ccm-test-index")));
        MvcResult notFound = mockMvc.perform(get("/assets/none.js")).andExpect(status().isNotFound()).andReturn();
        assertThat(notFound.getResponse().getContentAsString(StandardCharsets.UTF_8)).doesNotContain("API_NOT_FOUND");
    }

    @Test
    @DisplayName("REQ-008 기존 오류 처리는 영향이 없다 - 잘못된 JSON은 BAD_REQUEST, 업무 오류는 그대로 (DEC-044 회귀)")
    void 기존_오류_처리는_유지된다() throws Exception {
        mockMvc.perform(post("/api/test/validate").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
        mockMvc.perform(get("/api/test/business"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("GROUP_NOT_FOUND"));
    }

    @Test
    @DisplayName("REQ-008 검색 조건의 비문자열 필드 타입 변환 실패는 BAD_REQUEST, page 변환 실패는 VALIDATION_FAILED다 (RV-004-2)")
    void 바인딩_실패_코드_구분() throws Exception {
        mockMvc.perform(get("/api/test/search").param("num", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
        mockMvc.perform(get("/api/test/search").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("page"))
                .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("허용되지 않은 값입니다."));
        mockMvc.perform(get("/api/test/search").param("name", "x").param("num", "5"))
                .andExpect(status().isOk());
    }
}
