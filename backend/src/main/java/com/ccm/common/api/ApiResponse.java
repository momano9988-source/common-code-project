package com.ccm.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 성공 응답 공통 포맷 (API_SPEC 1.2). {@code message}는 값이 있을 때만 출력한다.
 */
public record ApiResponse<T>(T data, @JsonInclude(JsonInclude.Include.NON_NULL) String message) {

    public static <T> ApiResponse<T> of(T data) {
        return new ApiResponse<>(data, null);
    }

    public static <T> ApiResponse<T> of(T data, String message) {
        return new ApiResponse<>(data, message);
    }
}
