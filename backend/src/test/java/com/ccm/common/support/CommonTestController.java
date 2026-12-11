package com.ccm.common.support;

import com.ccm.common.api.ApiResponse;
import com.ccm.common.api.PageQuery;
import com.ccm.common.api.PageResponse;
import com.ccm.common.error.BusinessException;
import com.ccm.common.error.ErrorCode;
import com.ccm.common.error.ValidationMessages;
import com.ccm.common.security.CurrentUser;
import com.ccm.common.util.InputNormalizer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** TASK-003 테스트 전용 컨트롤러(src/test에만 존재). */
@RestController
public class CommonTestController {

    private final CurrentUser currentUser;

    public CommonTestController(CurrentUser currentUser) {
        this.currentUser = currentUser;
    }

    @GetMapping("/api/test/current-user")
    public ApiResponse<String> currentUser() {
        return ApiResponse.of(currentUser.loginId());
    }

    @GetMapping("/api/test/session-info")
    public ApiResponse<Integer> sessionInfo(jakarta.servlet.http.HttpServletRequest request) {
        return ApiResponse.of(request.getSession(false).getMaxInactiveInterval());
    }

    public record SampleRequest(
            @Pattern(regexp = "^[A-Z0-9_]{1,20}$", message = ValidationMessages.CODE_FORMAT) String code,
            @NotBlank(message = ValidationMessages.REQUIRED)
                    @Size(max = 100, message = ValidationMessages.LENGTH_100) String name,
            @Size(max = 500, message = ValidationMessages.LENGTH_500) String description,
            Integer sortOrder) {
        public SampleRequest {
            code = InputNormalizer.code(code);
            name = InputNormalizer.text(name);
            description = InputNormalizer.optionalText(description);
        }
    }

    @PostMapping("/api/test/validate")
    public ApiResponse<SampleRequest> validate(@Valid @RequestBody SampleRequest request) {
        return ApiResponse.of(request, "저장되었습니다.");
    }

    @GetMapping("/api/test/plain")
    public ApiResponse<Map<String, String>> plain() {
        return ApiResponse.of(Map.of("k", "v"));
    }

    @GetMapping("/api/test/page")
    public ApiResponse<PageResponse<Integer>> page(
            @Valid PageQuery query, @RequestParam(defaultValue = "0") int total) {
        int from = Math.min((query.page() - 1) * query.size(), total);
        int to = Math.min(from + query.size(), total);
        List<Integer> items = IntStream.range(from, to).boxed().toList();
        return ApiResponse.of(PageResponse.of(items, query, total));
    }

    @GetMapping("/api/test/business")
    public void business() {
        throw new BusinessException(ErrorCode.GROUP_NOT_FOUND);
    }

    @GetMapping("/api/test/business-details")
    public void businessDetails() {
        throw new BusinessException(
                ErrorCode.RESTORE_TARGET_INVALID,
                List.of(Map.of("groupCode", "A_GROUP", "reason", "이미 복원되었거나 존재하지 않습니다.")));
    }

    @GetMapping("/api/test/boom")
    public void boom() {
        throw new IllegalStateException("select * from secret_table failed");
    }

    @GetMapping("/api/test/param")
    public ApiResponse<String> param(@RequestParam @Size(max = 3, message = "3자 이내로 입력하세요.") String q) {
        return ApiResponse.of(q);
    }

    public record SearchCond(String name, Integer num) {}

    @GetMapping("/api/test/search")
    public ApiResponse<String> search(@Valid PageQuery query, @Valid SearchCond cond) {
        return ApiResponse.of("ok");
    }

    @GetMapping("/api/test/number")
    public ApiResponse<Integer> number(@RequestParam int n) {
        return ApiResponse.of(n);
    }

    @GetMapping("/api/test/time")
    public ApiResponse<Map<String, OffsetDateTime>> time() {
        return ApiResponse.of(Map.of("at", OffsetDateTime.parse("2026-12-10T05:03:00Z")));
    }

    @PostMapping("/api/test/echo-body")
    public ApiResponse<String> echoBody(@RequestBody Map<String, String> body) {
        return ApiResponse.of("ok");
    }
}
