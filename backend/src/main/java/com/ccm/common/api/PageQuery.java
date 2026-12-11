package com.ccm.common.api;

import com.ccm.common.error.ValidationMessages;
import jakarta.validation.constraints.Min;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * 페이징 요청 쿼리(API_SPEC 1.3). 컨트롤러에서 {@code @Valid PageQuery}로 받아 재사용한다.
 * 검색 조건 객체와 별도의 모델 속성으로 함께 받는다(예: {@code @Valid GroupSearch s, @Valid PageQuery p}).
 *
 * <p>{@code page}는 1부터(기본 1), {@code size}는 10·20·50(기본 20). 위반·숫자 아님은
 * 400 {@code VALIDATION_FAILED}(해당 필드, 사유 "허용되지 않은 값입니다.")로 응답된다.
 */
public record PageQuery(
        @Min(value = 1, message = ValidationMessages.PAGE) Integer page,
        @ValidPageSize Integer size) {

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_SIZE = 20;
    public static final Set<Integer> ALLOWED_SIZES = Set.of(10, 20, 50);

    public PageQuery {
        page = page == null ? DEFAULT_PAGE : page;
        size = size == null ? DEFAULT_SIZE : size;
    }

    /** Spring Data 페이지 요청(0부터 시작)으로 변환한다. */
    public Pageable toPageable(Sort sort) {
        return PageRequest.of(page - 1, size, sort);
    }

    public Pageable toPageable() {
        return toPageable(Sort.unsorted());
    }
}
