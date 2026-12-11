package com.ccm.common.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import com.ccm.common.support.CommonWebTestSupport;
import com.ccm.common.support.LogCapture;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class GlobalExceptionHandlerTest extends CommonWebTestSupport {

    private final JsonMapper json = JsonMapper.builder().build();

    private JsonNode errorOf(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).get("error");
    }

    @Test
    @DisplayName("REQ-008 BusinessException은 오류 응답 필드 5개를 모두 출력하고 해당 없는 값은 null이다")
    void 업무_오류는_5개_필드를_null과_함께_출력한다() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/test/business"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("GROUP_NOT_FOUND"))
                .andExpect(jsonPath("$.error.message").value("그룹코드를 찾을 수 없습니다."))
                .andReturn();

        JsonNode error = errorOf(result);
        assertThat(error.propertyNames())
                .containsExactlyInAnyOrder("code", "message", "fieldErrors", "details", "traceId");
        assertThat(error.get("fieldErrors").isNull()).isTrue();
        assertThat(error.get("details").isNull()).isTrue();
        assertThat(error.get("traceId").isNull()).isTrue();
        assertThat(result.getResponse().getContentType()).startsWith(MediaType.APPLICATION_JSON_VALUE);
    }

    @Test
    @DisplayName("REQ-013 details가 있는 BusinessException은 details를 응답한다")
    void 업무_오류_details를_응답한다() throws Exception {
        mockMvc.perform(get("/api/test/business-details"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("RESTORE_TARGET_INVALID"))
                .andExpect(jsonPath("$.error.details[0].groupCode").value("A_GROUP"))
                .andExpect(jsonPath("$.error.details[0].reason").value("이미 복원되었거나 존재하지 않습니다."))
                .andExpect(jsonPath("$.error.fieldErrors").value((Object) null))
                .andExpect(jsonPath("$.error.traceId").value((Object) null));
    }

    @Test
    @DisplayName("REQ-008 Bean Validation 실패는 400 VALIDATION_FAILED와 fieldErrors(field, reason)를 응답한다")
    void 검증_실패는_fieldErrors를_응답한다() throws Exception {
        String body = "{\"code\":\"abc-1\",\"name\":\"   \",\"description\":\"x\",\"sortOrder\":1}";

        MvcResult result = mockMvc.perform(post("/api/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.message").value("입력값을 확인하세요."))
                .andExpect(jsonPath("$.error.details").value((Object) null))
                .andExpect(jsonPath("$.error.traceId").value((Object) null))
                .andReturn();

        JsonNode fieldErrors = errorOf(result).get("fieldErrors");
        assertThat(fieldErrors).hasSize(2);
        List<String> pairs = fieldErrors.valueStream()
                .map(n -> n.get("field").asString() + "|" + n.get("reason").asString())
                .toList();
        assertThat(pairs).containsExactlyInAnyOrder(
                "code|영문 대문자, 숫자, 밑줄(_)만 20자 이내로 입력할 수 있습니다.", "name|필수 입력 항목입니다.");
    }

    @Test
    @DisplayName("REQ-008 탭·줄바꿈만 입력한 이름은 정규화 후 거부된다 (RV-001-4)")
    void 탭_줄바꿈만_있는_이름은_거부된다() throws Exception {
        String body = "{\"code\":\"A\",\"name\":\"\\t\\n \\r\",\"sortOrder\":1}";

        mockMvc.perform(post("/api/test/validate").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("name"))
                .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("필수 입력 항목입니다."));
    }

    @Test
    @DisplayName("REQ-008 정규화된 요청은 소문자 코드값을 대문자로, 빈 설명을 null로 처리한다")
    void 정상_요청은_정규화되어_성공한다() throws Exception {
        String body = "{\"code\":\"  ab_1 \",\"name\":\"  이름 \",\"description\":\"   \",\"sortOrder\":3}";

        mockMvc.perform(post("/api/test/validate").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("AB_1"))
                .andExpect(jsonPath("$.data.name").value("이름"))
                .andExpect(jsonPath("$.data.description").value((Object) null))
                .andExpect(jsonPath("$.message").value("저장되었습니다."));
    }

    @Test
    @DisplayName("REQ-008 성공 응답은 message가 없으면 message 키를 출력하지 않는다")
    void message가_없으면_키를_출력하지_않는다() throws Exception {
        mockMvc.perform(get("/api/test/plain"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.k").value("v"))
                .andExpect(content().string(Matchers.not(Matchers.containsString("message"))));
    }

    @Test
    @DisplayName("REQ-008 잘못된 JSON 본문은 400 BAD_REQUEST다")
    void 잘못된_JSON은_BAD_REQUEST다() throws Exception {
        mockMvc.perform(post("/api/test/validate").contentType(MediaType.APPLICATION_JSON).content("{\"code\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.error.message").value("잘못된 요청입니다."))
                .andExpect(jsonPath("$.error.fieldErrors").value((Object) null));
    }

    @Test
    @DisplayName("REQ-008 본문 필드의 타입 불일치(정렬순서에 문자열)는 400 BAD_REQUEST다")
    void 본문_타입_불일치는_BAD_REQUEST다() throws Exception {
        String body = "{\"code\":\"A\",\"name\":\"n\",\"sortOrder\":\"abc\"}";

        mockMvc.perform(post("/api/test/validate").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    @Test
    @DisplayName("REQ-008 쿼리 파라미터 타입 불일치는 400 BAD_REQUEST다")
    void 쿼리_타입_불일치는_BAD_REQUEST다() throws Exception {
        mockMvc.perform(get("/api/test/number").param("n", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    @Test
    @DisplayName("REQ-008 파라미터 제약 위반은 400 VALIDATION_FAILED와 파라미터 이름의 fieldErrors다")
    void 파라미터_제약_위반은_VALIDATION_FAILED다() throws Exception {
        mockMvc.perform(get("/api/test/param").param("q", "abcd"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("q"))
                .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("3자 이내로 입력하세요."));
    }

    @Test
    @DisplayName("REQ-008 예기치 못한 예외는 500 INTERNAL_ERROR, traceId 응답과 ERROR 로그가 일치하고 내부 정보는 없다")
    void 예기치_못한_예외는_500과_traceId다() throws Exception {
        try (LogCapture capture = new LogCapture()) {
            MvcResult result = mockMvc.perform(get("/api/test/boom"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.error.code").value("INTERNAL_ERROR"))
                    .andExpect(jsonPath("$.error.message").value("처리 중 오류가 발생했습니다."))
                    .andExpect(jsonPath("$.error.fieldErrors").value((Object) null))
                    .andExpect(jsonPath("$.error.details").value((Object) null))
                    .andReturn();

            String responseBody = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
            String traceId = errorOf(result).get("traceId").asString();
            assertThat(traceId).isNotBlank();
            assertThat(responseBody).doesNotContain("secret_table", "IllegalStateException", "com.ccm");

            List<ILoggingEvent> errors = capture.events().stream()
                    .filter(e -> e.getLevel() == Level.ERROR)
                    .toList();
            assertThat(errors).hasSize(1);
            assertThat(errors.getFirst().getFormattedMessage()).contains(traceId);
            assertThat(errors.getFirst().getMDCPropertyMap()).containsEntry("traceId", traceId);
            assertThat(errors.getFirst().getThrowableProxy().getMessage()).contains("secret_table");
        }
    }

    @Test
    @DisplayName("REQ-008 오류 코드가 없는 프레임워크 오류(없는 API 경로)는 404를 유지한다")
    void 없는_API_경로는_404다() throws Exception {
        mockMvc.perform(get("/api/test/not-exist")).andExpect(status().isNotFound());
    }
}
