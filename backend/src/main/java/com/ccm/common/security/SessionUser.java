package com.ccm.common.security;

import com.ccm.account.domain.Account;
import jakarta.servlet.http.HttpSession;

/**
 * 세션에 저장되는 로그인 사용자 정보 (ARCHITECTURE 5.2). 세션 속성은 {@code accountId}, {@code loginId},
 * {@code passwordChangeRequired}, {@code credentialVersion} 4개다. 비밀번호·해시는 담지 않는다.
 */
public record SessionUser(Long accountId, String loginId, boolean passwordChangeRequired, int credentialVersion) {

    static final String ACCOUNT_ID = "accountId";
    static final String LOGIN_ID = "loginId";
    static final String PASSWORD_CHANGE_REQUIRED = "passwordChangeRequired";
    static final String CREDENTIAL_VERSION = "credentialVersion";

    public static SessionUser of(Account account) {
        return new SessionUser(
                account.getId(), account.getLoginId(), account.isPasswordChangeRequired(),
                account.getCredentialVersion());
    }

    /** 세션에서 읽는다. 속성이 없거나 형식이 다르면 null(비로그인 취급). */
    public static SessionUser read(HttpSession session) {
        if (session == null) {
            return null;
        }
        try {
            Object accountId = session.getAttribute(ACCOUNT_ID);
            Object loginId = session.getAttribute(LOGIN_ID);
            Object required = session.getAttribute(PASSWORD_CHANGE_REQUIRED);
            Object version = session.getAttribute(CREDENTIAL_VERSION);
            if (accountId instanceof Long id && loginId instanceof String login
                    && required instanceof Boolean req && version instanceof Integer ver) {
                return new SessionUser(id, login, req, ver);
            }
            return null;
        } catch (IllegalStateException invalidated) {
            return null;
        }
    }

    public void writeTo(HttpSession session) {
        session.setAttribute(ACCOUNT_ID, accountId);
        session.setAttribute(LOGIN_ID, loginId);
        session.setAttribute(PASSWORD_CHANGE_REQUIRED, passwordChangeRequired);
        session.setAttribute(CREDENTIAL_VERSION, credentialVersion);
    }

    /** 본인 비밀번호 변경 후 같은 세션에 반영한다(변경 필요 해제, 새 버전). */
    public static void applySelfPasswordChange(HttpSession session, int newCredentialVersion) {
        session.setAttribute(PASSWORD_CHANGE_REQUIRED, false);
        session.setAttribute(CREDENTIAL_VERSION, newCredentialVersion);
    }
}
