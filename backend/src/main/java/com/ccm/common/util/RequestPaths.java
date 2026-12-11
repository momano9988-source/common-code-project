package com.ccm.common.util;

import jakarta.servlet.http.HttpServletRequest;

/** 요청 경로 판별 보조. Spring Security 방화벽을 통과한(정규화된) 요청을 전제로 한다. */
public final class RequestPaths {

    /** 컨텍스트 경로를 제외한 요청 경로. */
    public static String path(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    public static boolean isApi(HttpServletRequest request) {
        String path = path(request);
        return path.equals("/api") || path.startsWith("/api/");
    }

    /** 컨텍스트 경로를 제외한 경로가 정확히 일치하고 메서드가 같은지. */
    public static boolean is(HttpServletRequest request, String method, String path) {
        return request.getMethod().equals(method) && path(request).equals(path);
    }

    private RequestPaths() {}
}
