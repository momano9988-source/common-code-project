package com.ccm.account.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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

    @Test
    @DisplayName("REQ-012 영문·숫자 외 문자(특수문자·한글·공백)는 제한하지 않고 길이에는 포함된다")
    void 그_외_문자는_제한하지_않는다() {
        assertThat(PasswordPolicy.isSatisfiedBy("a1" + "!".repeat(6))).isTrue();
        assertThat(PasswordPolicy.isSatisfiedBy("a1" + "가".repeat(6))).isTrue();
        assertThat(PasswordPolicy.isSatisfiedBy("a1" + " ".repeat(6))).isTrue();
        // 한글 영문자·전각 숫자는 영문·숫자로 인정하지 않는다(A-Z, a-z, 0-9만).
        assertThat(PasswordPolicy.isSatisfiedBy("가".repeat(6) + "ａ" + "１")).isFalse();
    }

    @Test
    @DisplayName("REQ-012 길이는 문자(코드 포인트) 수로 센다")
    void 길이는_코드포인트_수다() {
        String emoji = new String(Character.toChars(0x1F600));
        // 영문 1 + 숫자 1 + 이모지 6 = 8문자 (UTF-16으로는 14)
        assertThat(PasswordPolicy.isSatisfiedBy("a1" + emoji.repeat(6))).isTrue();
        assertThat(PasswordPolicy.isSatisfiedBy("a1" + emoji.repeat(5))).isFalse();
    }

    @Test
    @DisplayName("REQ-012 위반 사유 문구는 API_SPEC 2절 '비밀번호' 문구다")
    void 위반_사유_문구() {
        assertThat(PasswordPolicy.VIOLATION_REASON).isEqualTo("영문과 숫자를 포함하여 8자 이상(64자 이하) 입력하세요.");
    }
}
