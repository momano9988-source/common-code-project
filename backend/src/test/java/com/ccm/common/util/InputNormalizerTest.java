package com.ccm.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InputNormalizerTest {

    @Test
    @DisplayName("REQ-001-1 코드값은 앞뒤 공백 제거 후 대문자로 변환한다")
    void 코드값_정규화() {
        assertThat(InputNormalizer.code("  ab_c1 ")).isEqualTo("AB_C1");
        assertThat(InputNormalizer.code("\tabc\n")).isEqualTo("ABC");
        assertThat(InputNormalizer.code("ABC")).isEqualTo("ABC");
        assertThat(InputNormalizer.code(null)).isNull();
    }

    @Test
    @DisplayName("REQ-001-1 코드명은 앞뒤 공백(탭·줄바꿈 포함)만 제거한다")
    void 코드명_정규화() {
        assertThat(InputNormalizer.text("  이름 값 ")).isEqualTo("이름 값");
        assertThat(InputNormalizer.text("\t\n ")).isEmpty();
        assertThat(InputNormalizer.text(null)).isNull();
    }

    @Test
    @DisplayName("REQ-001-1 설명·비고는 공백 제거 후 빈 문자열이면 null이다")
    void 설명_비고_정규화() {
        assertThat(InputNormalizer.optionalText("  설명 ")).isEqualTo("설명");
        assertThat(InputNormalizer.optionalText("")).isNull();
        assertThat(InputNormalizer.optionalText("  \t ")).isNull();
        assertThat(InputNormalizer.optionalText(null)).isNull();
    }
}
