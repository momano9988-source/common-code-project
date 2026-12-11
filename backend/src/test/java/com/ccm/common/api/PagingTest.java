package com.ccm.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ccm.common.support.CommonWebTestSupport;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class PagingTest extends CommonWebTestSupport {

    @Test
    @DisplayName("REQ-007 page·size를 생략하면 page=1, size=20이다")
    void 기본값은_1페이지_20건이다() throws Exception {
        mockMvc.perform(get("/api/test/page").param("total", "135"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(20))
                .andExpect(jsonPath("$.data.totalElements").value(135))
                .andExpect(jsonPath("$.data.totalPages").value(7))
                .andExpect(jsonPath("$.data.items.length()").value(20));
    }

    @ParameterizedTest(name = "size={0} 허용")
    @CsvSource({"10", "20", "50"})
    @DisplayName("REQ-007 size는 10·20·50만 허용한다")
    void 허용_size는_통과한다(String size) throws Exception {
        mockMvc.perform(get("/api/test/page").param("size", size).param("total", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.size").value(Integer.parseInt(size)));
    }

    @ParameterizedTest(name = "{0}={1} 거부")
    @CsvSource({"page,0", "page,-1", "size,15", "size,0", "size,100", "page,abc", "size,abc", "page,1.5"})
    @DisplayName("REQ-007 page 0·음수·문자열, 허용되지 않은 size는 400 VALIDATION_FAILED(해당 필드)다")
    void 잘못된_값은_VALIDATION_FAILED다(String name, String value) throws Exception {
        mockMvc.perform(get("/api/test/page").param(name, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value(name))
                .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("허용되지 않은 값입니다."));
    }

    @Test
    @DisplayName("REQ-007 page와 size가 모두 잘못되면 두 필드 모두 fieldErrors에 담는다")
    void 두_필드_모두_오류를_응답한다() throws Exception {
        mockMvc.perform(get("/api/test/page").param("page", "0").param("size", "15"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fieldErrors.length()").value(2));
    }

    @Test
    @DisplayName("REQ-007 마지막 페이지를 넘는 page는 200과 빈 items다")
    void 초과_페이지는_빈_목록이다() throws Exception {
        mockMvc.perform(get("/api/test/page").param("page", "99").param("total", "135"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0))
                .andExpect(jsonPath("$.data.page").value(99))
                .andExpect(jsonPath("$.data.totalElements").value(135))
                .andExpect(jsonPath("$.data.totalPages").value(7));
    }

    @Test
    @DisplayName("REQ-007 0건이면 totalElements=0, totalPages=0이다")
    void 건수_0이면_totalPages_0이다() throws Exception {
        mockMvc.perform(get("/api/test/page").param("total", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0))
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.data.totalPages").value(0));
    }

    @Test
    @DisplayName("REQ-007 PageResponse 계산: 경계 건수와 Spring Data Page 변환")
    void PageResponse_계산() {
        assertThat(PageResponse.of(List.of(), 1, 20, 20).totalPages()).isEqualTo(1);
        assertThat(PageResponse.of(List.of(), 1, 20, 21).totalPages()).isEqualTo(2);
        assertThat(PageResponse.of(List.of(), 1, 10, 0).totalPages()).isZero();

        PageResponse<String> converted =
                PageResponse.from(new PageImpl<>(List.of("a"), PageRequest.of(2, 10), 21));
        assertThat(converted.page()).isEqualTo(3);
        assertThat(converted.size()).isEqualTo(10);
        assertThat(converted.totalElements()).isEqualTo(21);
        assertThat(converted.totalPages()).isEqualTo(3);

        assertThat(new PageQuery(3, 50).toPageable().getOffset()).isEqualTo(100);
    }
}
