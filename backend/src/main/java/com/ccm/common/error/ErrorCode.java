package com.ccm.common.error;

import org.springframework.http.HttpStatus;

/** 오류 코드 체계 (API_SPEC 2절, 23개 - DEC-044로 프레임워크 오류 4종 포함). 신규 코드는 AA 승인 후 추가한다. */
public enum ErrorCode {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "입력값을 확인하세요."),
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),
    API_NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 기능을 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다."),
    NOT_ACCEPTABLE(HttpStatus.NOT_ACCEPTABLE, "지원하지 않는 응답 형식입니다."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 요청 형식입니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "처리 중 오류가 발생했습니다."),

    AUTH_UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    AUTH_LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 올바르지 않습니다."),
    AUTH_PASSWORD_CHANGE_REQUIRED(HttpStatus.FORBIDDEN, "비밀번호를 변경한 후 이용할 수 있습니다."),
    AUTH_CSRF_INVALID(HttpStatus.FORBIDDEN, "요청이 만료되었습니다. 화면을 새로고침하세요."),
    AUTH_CURRENT_PASSWORD_MISMATCH(HttpStatus.BAD_REQUEST, "현재 비밀번호가 올바르지 않습니다."),
    AUTH_PASSWORD_SAME_AS_CURRENT(HttpStatus.BAD_REQUEST, "현재 비밀번호와 다른 비밀번호를 입력하세요."),

    GROUP_NOT_FOUND(HttpStatus.NOT_FOUND, "그룹코드를 찾을 수 없습니다."),
    GROUP_CODE_DUPLICATE(HttpStatus.CONFLICT, "이미 등록된 그룹코드입니다."),
    DETAIL_NOT_FOUND(HttpStatus.NOT_FOUND, "상세코드를 찾을 수 없습니다."),
    DETAIL_CODE_DUPLICATE(HttpStatus.CONFLICT, "이 그룹에 이미 등록된 상세코드입니다."),
    DETAIL_GROUP_DELETED(HttpStatus.CONFLICT, "그룹코드가 삭제된 상태입니다. 그룹코드를 먼저 복원하세요."),
    RESTORE_TARGET_INVALID(HttpStatus.CONFLICT, "복원할 수 없는 항목이 있어 복원하지 않았습니다."),

    ACCOUNT_NOT_FOUND(HttpStatus.NOT_FOUND, "계정을 찾을 수 없습니다."),
    ACCOUNT_ID_DUPLICATE(HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다."),
    ACCOUNT_DELETE_SELF(HttpStatus.CONFLICT, "로그인한 본인 계정은 삭제할 수 없습니다."),
    ACCOUNT_DELETE_LAST(HttpStatus.CONFLICT, "마지막 계정은 삭제할 수 없습니다.");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }
}
