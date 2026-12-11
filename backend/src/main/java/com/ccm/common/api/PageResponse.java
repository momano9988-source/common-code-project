package com.ccm.common.api;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * 페이지 응답 객체 (API_SPEC 1.3). {@code totalElements = 0}이면 {@code totalPages = 0}.
 */
public record PageResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> of(List<T> items, PageQuery query, long totalElements) {
        return of(items, query.page(), query.size(), totalElements);
    }

    public static <T> PageResponse<T> of(List<T> items, int page, int size, long totalElements) {
        int totalPages = totalElements == 0 ? 0 : (int) ((totalElements + size - 1) / size);
        return new PageResponse<>(items, page, size, totalElements, totalPages);
    }

    /** Spring Data {@link Page}(0부터 시작)를 API 페이지(1부터 시작)로 변환한다. */
    public static <T> PageResponse<T> from(Page<T> page) {
        return of(page.getContent(), page.getNumber() + 1, page.getSize(), page.getTotalElements());
    }
}
