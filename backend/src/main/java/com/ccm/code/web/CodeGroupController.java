package com.ccm.code.web;

import com.ccm.code.dto.GroupCreateRequest;
import com.ccm.code.dto.GroupCreateResponse;
import com.ccm.code.dto.GroupDeleteResponse;
import com.ccm.code.dto.GroupResponse;
import com.ccm.code.dto.GroupSearchRequest;
import com.ccm.code.dto.GroupUpdateRequest;
import com.ccm.code.service.CodeGroupService;
import com.ccm.common.api.ApiResponse;
import com.ccm.common.api.PageQuery;
import com.ccm.common.api.PageResponse;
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

/** 그룹코드 API (API-01~05, API_SPEC 3절). */
@RestController
@RequestMapping("/api/groups")
public class CodeGroupController {

    private final CodeGroupService service;
    private final CurrentUser currentUser;

    public CodeGroupController(CodeGroupService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    /** API-01 */
    @GetMapping
    public ApiResponse<PageResponse<GroupResponse>> list(@Valid GroupSearchRequest search, @Valid PageQuery page) {
        return ApiResponse.of(service.search(search.toCondition(), page));
    }

    /** API-02 */
    @GetMapping("/{groupCode}")
    public ApiResponse<GroupResponse> get(@PathVariable String groupCode) {
        return ApiResponse.of(service.get(groupCode));
    }

    /** API-03: 신규 201, 복원 200. */
    @PostMapping
    public ResponseEntity<ApiResponse<GroupCreateResponse>> create(@Valid @RequestBody GroupCreateRequest body) {
        GroupCreateResponse result = service.create(body, currentUser.loginId());
        if (!result.restored()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(result, "등록되었습니다."));
        }
        String message = "삭제되었던 그룹코드 " + result.group().groupCode() + "를 입력한 내용으로 복원했습니다.";
        if (result.restoredDetailCount() > 0) {
            message += " 함께 삭제되었던 상세코드 " + result.restoredDetailCount() + "건도 복원했습니다.";
        }
        return ResponseEntity.ok(ApiResponse.of(result, message));
    }

    /** API-04 */
    @PutMapping("/{groupCode}")
    public ApiResponse<GroupResponse> update(
            @PathVariable String groupCode, @Valid @RequestBody GroupUpdateRequest body) {
        return ApiResponse.of(service.update(groupCode, body, currentUser.loginId()), "수정되었습니다.");
    }

    /** API-05 */
    @DeleteMapping("/{groupCode}")
    public ApiResponse<GroupDeleteResponse> delete(@PathVariable String groupCode) {
        GroupDeleteResponse result = service.delete(groupCode, currentUser.loginId());
        String message = result.cascadedDetailCount() > 0
                ? "삭제되었습니다. (상세코드 " + result.cascadedDetailCount() + "건 함께 삭제)"
                : "삭제되었습니다.";
        return ApiResponse.of(result, message);
    }
}
