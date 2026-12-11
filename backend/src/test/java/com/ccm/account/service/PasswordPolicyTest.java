package com.ccm.account.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ccm.common.security.PasswordEncoderConfig;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.crypto.password.PasswordEncoder;

/** 테스트 입력은 모두 코드로 생성한다(실제 비밀번호처럼 보이는 문자열 상수를 쓰지 않는다). */
class PasswordPolicyTest {

    /** 영문 1자 + 숫자 1자 + 나머지 영문으로 채운 길이 n의 문자열. */
    private static String valid(int length) {
        return "a" + "1" + "b".repeat(length - 2);
    }

    @ParameterizedTest(name = "{0}자")
    @ValueSource(ints = {8, 9, 32, 63, 64})
    @DisplayName("REQ-012 영문·숫자를 포함한 8~64자는 통과한다")
    void 경계_안쪽은_통과한다(int length) {
        assertThat(PasswordPolicy.isSatisfiedBy(valid(length))).isTrue();
    }

    @ParameterizedTest(name = "{0}자")
    @ValueSource(ints = {1, 7, 65, 100})
    @DisplayName("REQ-012 7자 이하·65자 이상은 거부한다")
    void 길이_경계_밖은_거부한다(int length) {
        String value = length >= 2 ? valid(length) : "a";
        assertThat(PasswordPolicy.isSatisfiedBy(value)).isFalse();
    }

    @Test
    @DisplayName("REQ-012 영문만 또는 숫자만으로 된 값은 거부한다")
    void 영문만_숫자만은_거부한다() {
        assertThat(PasswordPolicy.isSatisfiedBy("a".repeat(8))).isFalse();
        assertThat(PasswordPolicy.isSatisfiedBy("A".repeat(20))).isFalse();
        assertThat(PasswordPolicy.isSatisfiedBy("7".repeat(8))).isFalse();
        assertThat(PasswordPolicy.isSatisfiedBy("7".repeat(64))).isFalse();
    }

    @Test
    @DisplayName("REQ-012 null·빈 값·공백만은 거부한다")
    void 빈_값은_거부한다() {
        assertThat(PasswordPolicy.isSatisfiedBy(null)).isFalse();
        assertThat(PasswordPolicy.isSatisfiedBy("")).isFalse();
        assertThat(PasswordPolicy.isSatisfiedBy(" ".repeat(10))).isFalse();
    }

    /** 영문 1자 + 숫자 1자 + 지정 문자 6개(8자). */
    private static String withChar(int codePoint) {
        return "a1" + new String(Character.toChars(codePoint)).repeat(6);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(ints = {0x21, 0x7E})
    @DisplayName("REQ-012 허용 문자 경계 0x21·0x7E는 통과한다 (DEC-043)")
    void 허용_문자_경계는_통과한다(int codePoint) {
        assertThat(PasswordPolicy.isSatisfiedBy(withChar(codePoint))).isTrue();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(ints = {0x20, 0x7F, 0x09, 0x0A, 0x00})
    @DisplayName("REQ-012 허용 범위 밖 경계 0x20(공백)·0x7F와 탭·줄바꿈·NUL은 거부한다 (DEC-043)")
    void 허용_범위_밖_경계는_거부한다(int codePoint) {
        assertThat(PasswordPolicy.isSatisfiedBy(withChar(codePoint))).isFalse();
    }

    @Test
    @DisplayName("REQ-012 0x21~0x7E 전체 94자는 문자 하나로 쓰여도 통과한다 (DEC-043)")
    void 허용_문자_전체는_통과한다() {
        for (int cp = 0x21; cp <= 0x7E; cp++) {
            assertThat(PasswordPolicy.isSatisfiedBy(withChar(cp))).as("0x%X", cp).isTrue();
        }
    }

    @Test
    @DisplayName("REQ-012 한글·이모지·전각 문자는 길이가 맞아도 거부한다 (DEC-043)")
    void 비ASCII_문자는_거부한다() {
        String emoji = new String(Character.toChars(0x1F600));
        assertThat(PasswordPolicy.isSatisfiedBy("a1" + "가".repeat(6))).isFalse();
        assertThat(PasswordPolicy.isSatisfiedBy("a1" + emoji.repeat(6))).isFalse();
        assertThat(PasswordPolicy.isSatisfiedBy("a1" + "ａ".repeat(6))).isFalse();
        // 한글 62자(A-1 재현 값): 길이 규칙은 통과하지만 허용 문자 규칙에서 거부된다.
        assertThat(PasswordPolicy.isSatisfiedBy("a1" + "가".repeat(62))).isFalse();
    }

    @Test
    @DisplayName("REQ-012 앞뒤·중간 공백이 있으면 정규화 없이 거부한다 (DEC-043)")
    void 공백은_정규화하지_않고_거부한다() {
        String core = valid(8);
        assertThat(PasswordPolicy.isSatisfiedBy(" " + core)).isFalse();
        assertThat(PasswordPolicy.isSatisfiedBy(core + " ")).isFalse();
        assertThat(PasswordPolicy.isSatisfiedBy("a1 " + "b".repeat(6))).isFalse();
    }

    @Test
    @DisplayName("REQ-012 길이는 코드 포인트 수로 센다 - 보조 평면 문자는 1자이며 허용 문자가 아니라 거부된다")
    void 길이는_코드포인트_수다() {
        String emoji = new String(Character.toChars(0x1F600));
        // 영문 1 + 숫자 1 + 이모지 5 = 7코드포인트(길이 미달, UTF-16으로는 12) - 어느 쪽이든 거부
        assertThat(PasswordPolicy.isSatisfiedBy("a1" + emoji.repeat(5))).isFalse();
        // 64·65 경계는 ASCII 값으로 확인(UTF-16 단위 수 = 코드 포인트 수)
        assertThat(PasswordPolicy.isSatisfiedBy(valid(64))).isTrue();
        assertThat(PasswordPolicy.isSatisfiedBy(valid(65))).isFalse();
    }

    @Test
    @DisplayName("REQ-012 64자 최대 길이 값은 BCrypt 인코딩에 성공하고 {bcrypt} 접두어가 붙는다 (DEC-043, A-1 해소)")
    void 최대_길이_값은_인코딩에_성공한다() {
        PasswordEncoder encoder = new PasswordEncoderConfig().passwordEncoder();
        // 허용 문자는 모두 1자 1바이트이므로 64자 값은 64바이트다(BCrypt 72바이트 제한 이내).
        String maxValue = "a1" + "~".repeat(62);
        assertThat(PasswordPolicy.isSatisfiedBy(maxValue)).isTrue();
        assertThat(maxValue.getBytes(StandardCharsets.UTF_8)).hasSize(64);

        String encoded = encoder.encode(maxValue);

        assertThat(encoded).startsWith("{bcrypt}");
        assertThat(encoder.matches(maxValue, encoded)).isTrue();
    }

    @Test
    @DisplayName("REQ-012 위반 사유 문구는 API_SPEC 2절 '비밀번호' 문구다")
    void 위반_사유_문구() {
        assertThat(PasswordPolicy.VIOLATION_REASON).isEqualTo("영문과 숫자를 포함하여 8~64자로 입력하세요. (영문·숫자·특수문자만 사용할 수 있습니다)");
    }
}
