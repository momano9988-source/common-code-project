package com.ccm.common.security;

import com.ccm.common.error.BusinessException;
import com.ccm.common.error.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * 현재 요청의 로그인 사용자 (ARCHITECTURE 5.2-6). 등록자·수정자·삭제자 감사 컬럼 값으로 {@link #loginId()}를 쓴다
 * (REQ-008). 보호된 API의 서비스·컨트롤러에서 주입받아 사용한다.
 */
@Component
public class CurrentUser {

    /** 로그인 아이디(소문자). 비로그인이면 401 {@code AUTH_UNAUTHENTICATED}. */
    public String loginId() {
        return require().loginId();
    }

    public Long accountId() {
        return require().accountId();
    }

    public boolean isAuthenticated() {
        return find() != null;
    }

    public SessionUser require() {
        SessionUser user = find();
        if (user == null) {
            throw new BusinessException(ErrorCode.AUTH_UNAUTHENTICATED);
        }
        return user;
    }

    private static SessionUser find() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SessionUser user) {
            return user;
        }
        return null;
    }
}
