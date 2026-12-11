package com.ccm.account.web;

import com.ccm.account.dto.AccountCreateRequest;
import com.ccm.account.dto.AccountListResponse;
import com.ccm.account.dto.AccountPasswordChangeRequest;
import com.ccm.account.dto.AccountResponse;
import com.ccm.account.service.AccountService;
import com.ccm.account.service.AccountService.PasswordChangeResult;
import com.ccm.common.api.ApiResponse;
import com.ccm.common.security.CurrentUser;
import com.ccm.common.security.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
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

/** 계정 관리 API (API-19~22, API_SPEC 7절). */
@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService service;
    private final CurrentUser currentUser;

    public AccountController(AccountService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    /** API-19 */
    @GetMapping
    public ApiResponse<AccountListResponse> list() {
        return ApiResponse.of(service.list(currentUser.loginId()));
    }

    /** API-20 */
    @PostMapping
    public ResponseEntity<ApiResponse<AccountResponse>> create(@Valid @RequestBody AccountCreateRequest body) {
        AccountResponse created = service.create(body, currentUser.loginId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(created, "계정이 등록되었습니다."));
    }

    /** API-21: 본인 변경이면 현재 세션의 플래그·버전을 갱신한다(대상이 타인이면 대상의 세션은 버전 불일치로 무효). */
    @PutMapping("/{loginId}/password")
    public ApiResponse<AccountResponse> changePassword(
            @PathVariable String loginId, @Valid @RequestBody AccountPasswordChangeRequest body,
            HttpServletRequest request) {
        SessionUser actor = currentUser.require();
        PasswordChangeResult result = service.changePassword(actor, loginId, body);
        if (result.self()) {
            SessionUser.applySelfPasswordChange(request.getSession(false), result.credentialVersion());
        }
        return ApiResponse.of(result.account(), "비밀번호가 변경되었습니다.");
    }

    /** API-22 */
    @DeleteMapping("/{loginId}")
    public ResponseEntity<Void> delete(@PathVariable String loginId) {
        service.delete(currentUser.require(), loginId);
        return ResponseEntity.noContent().build();
    }
}
