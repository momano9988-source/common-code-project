package com.ccm.account.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LoginIdPolicyTest {

    @Test
    @DisplayName("REQ-011 앞뒤 공백을 제거하고 소문자로 변환한다")
    void 정규화() {
        assertThat(LoginIdPolicy.normalize("  Admin ")).isEqualTo("admin");
        assertThat(LoginIdPolicy.normalize("\tUSER01\n")).isEqualTo("user01");
        assertThat(LoginIdPolicy.normalize("admin")).isEqualTo("admin");
        assertThat(LoginIdPolicy.normalize(null)).isNull();
    }

    @Test
    @DisplayName("REQ-011 소문자·숫자 4~20자만 허용한다 (3자·21자·특수문자·공백 포함 거부)")
    void 형식_검증() {
        assertThat(LoginIdPolicy.isValidFormat("abcd")).isTrue();
        assertThat(LoginIdPolicy.isValidFormat("a".repeat(20))).isTrue();
        assertThat(LoginIdPolicy.isValidFormat("ab12")).isTrue();

        assertThat(LoginIdPolicy.isValidFormat("abc")).isFalse();
        assertThat(LoginIdPolicy.isValidFormat("a".repeat(21))).isFalse();
        assertThat(LoginIdPolicy.isValidFormat("ab_cd")).isFalse();
        assertThat(LoginIdPolicy.isValidFormat("ab-cd")).isFalse();
        assertThat(LoginIdPolicy.isValidFormat("ab cd")).isFalse();
        assertThat(LoginIdPolicy.isValidFormat("#SYSTEM")).isFalse();
        assertThat(LoginIdPolicy.isValidFormat("관리자관리자")).isFalse();
        assertThat(LoginIdPolicy.isValidFormat("")).isFalse();
        assertThat(LoginIdPolicy.isValidFormat(null)).isFalse();
    }

    @Test
    @DisplayName("REQ-011 정규화 전 대문자 값은 형식 검증을 통과하지 못하고, 정규화 후에는 통과한다")
    void 정규화_후_검증() {
        assertThat(LoginIdPolicy.isValidFormat("Admin")).isFalse();
        assertThat(LoginIdPolicy.isValidFormat(LoginIdPolicy.normalize(" Admin "))).isTrue();
        assertThat(LoginIdPolicy.isValidFormat(LoginIdPolicy.normalize(" Adm "))).isFalse();
    }
}
