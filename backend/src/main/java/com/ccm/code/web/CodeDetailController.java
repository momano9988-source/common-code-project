package com.ccm.code.web;

import com.ccm.code.dto.DetailCreateRequest;
import com.ccm.code.dto.DetailCreateResponse;
import com.ccm.code.dto.DetailDeleteResponse;
import com.ccm.code.dto.DetailListResponse;
import com.ccm.code.dto.DetailResponse;
import com.ccm.code.dto.DetailUpdateRequest;
import com.ccm.code.service.CodeDetailService;
import com.ccm.common.api.ApiResponse;
import com.ccm.common.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 상세코드 API (API-06~10, API_SPEC 4절). */
@RestController
@RequestMapping("/api/groups/{groupCode}/details")
public class CodeDetailController {

    private final CodeDetailService service;
    private final CurrentUser currentUser;

    public CodeDetailController(CodeDetailService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    /** API-06: 페이징·쿼리 파라미터 없음. */
    @GetMapping
    public ApiResponse<DetailListResponse> list(@PathVariable String groupCode) {
        return ApiResponse.of(service.list(groupCode));
    }

    /** API-07 */
    @GetMapping("/{detailCode}")
    public ApiResponse<DetailResponse> get(@PathVariable String groupCode, @PathVariable String detailCode) {
        return ApiResponse.of(service.get(groupCode, detailCode));
    }

    /** API-08: 신규 201, 복원 200. */
    @PostMapping
    public ResponseEntity<ApiResponse<DetailCreateResponse>> create(
            @PathVariable String groupCode, @Valid @RequestBody DetailCreateRequest body) {
        DetailCreateResponse result = service.create(groupCode, body, currentUser.loginId());
        if (!result.restored()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(result, "등록되었습니다."));
        }
        return ResponseEntity.ok(ApiResponse.of(
                result, "삭제되었던 상세코드 " + result.detail().detailCode() + "를 입력한 내용으로 복원했습니다."));
    }

    /** API-09 */
    @PutMapping("/{detailCode}")
    public ApiResponse<DetailResponse> update(
            @PathVariable String groupCode, @PathVariable String detailCode,
            @Valid @RequestBody DetailUpdateRequest body) {
        return ApiResponse.of(service.update(groupCode, detailCode, body, currentUser.loginId()), "수정되었습니다.");
    }

    /** API-10 */
    @DeleteMapping("/{detailCode}")
    public ApiResponse<DetailDeleteResponse> delete(
            @PathVariable String groupCode, @PathVariable String detailCode) {
        return ApiResponse.of(service.delete(groupCode, detailCode, currentUser.loginId()), "삭제되었습니다.");
    }
}
