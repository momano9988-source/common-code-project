package com.ccm.common.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ErrorCodeTest {

    /** API_SPEC 2절 표를 옮긴 기대값(코드 -> 상태, 메시지). */
    private static Map<String, Object[]> expected() {
        Map<String, Object[]> m = new LinkedHashMap<>();
        m.put("VALIDATION_FAILED", new Object[] {400, "입력값을 확인하세요."});
        m.put("BAD_REQUEST", new Object[] {400, "잘못된 요청입니다."});
        m.put("API_NOT_FOUND", new Object[] {404, "요청한 기능을 찾을 수 없습니다."});
        m.put("METHOD_NOT_ALLOWED", new Object[] {405, "지원하지 않는 요청 방식입니다."});
        m.put("NOT_ACCEPTABLE", new Object[] {406, "지원하지 않는 응답 형식입니다."});
        m.put("UNSUPPORTED_MEDIA_TYPE", new Object[] {415, "지원하지 않는 요청 형식입니다."});
        m.put("INTERNAL_ERROR", new Object[] {500, "처리 중 오류가 발생했습니다."});
        m.put("AUTH_UNAUTHENTICATED", new Object[] {401, "로그인이 필요합니다."});
        m.put("AUTH_LOGIN_FAILED", new Object[] {401, "아이디 또는 비밀번호가 올바르지 않습니다."});
        m.put("AUTH_PASSWORD_CHANGE_REQUIRED", new Object[] {403, "비밀번호를 변경한 후 이용할 수 있습니다."});
        m.put("AUTH_CSRF_INVALID", new Object[] {403, "요청이 만료되었습니다. 화면을 새로고침하세요."});
        m.put("AUTH_CURRENT_PASSWORD_MISMATCH", new Object[] {400, "현재 비밀번호가 올바르지 않습니다."});
        m.put("AUTH_PASSWORD_SAME_AS_CURRENT", new Object[] {400, "현재 비밀번호와 다른 비밀번호를 입력하세요."});
        m.put("GROUP_NOT_FOUND", new Object[] {404, "그룹코드를 찾을 수 없습니다."});
        m.put("GROUP_CODE_DUPLICATE", new Object[] {409, "이미 등록된 그룹코드입니다."});
        m.put("DETAIL_NOT_FOUND", new Object[] {404, "상세코드를 찾을 수 없습니다."});
        m.put("DETAIL_CODE_DUPLICATE", new Object[] {409, "이 그룹에 이미 등록된 상세코드입니다."});
        m.put("DETAIL_GROUP_DELETED", new Object[] {409, "그룹코드가 삭제된 상태입니다. 그룹코드를 먼저 복원하세요."});
        m.put("RESTORE_TARGET_INVALID", new Object[] {409, "복원할 수 없는 항목이 있어 복원하지 않았습니다."});
        m.put("ACCOUNT_NOT_FOUND", new Object[] {404, "계정을 찾을 수 없습니다."});
        m.put("ACCOUNT_ID_DUPLICATE", new Object[] {409, "이미 사용 중인 아이디입니다."});
        m.put("ACCOUNT_DELETE_SELF", new Object[] {409, "로그인한 본인 계정은 삭제할 수 없습니다."});
        m.put("ACCOUNT_DELETE_LAST", new Object[] {409, "마지막 계정은 삭제할 수 없습니다."});
        return m;
    }

    @Test
    @DisplayName("REQ-008 ErrorCode는 API_SPEC 2절의 23개 코드를 상태·메시지까지 정확히 정의한다")
    void 오류코드_23개가_명세와_일치한다() {
        Map<String, Object[]> expected = expected();

        assertThat(ErrorCode.values()).hasSize(23);
        assertThat(expected).hasSize(23);
        for (ErrorCode code : ErrorCode.values()) {
            Object[] spec = expected.get(code.name());
            assertThat(spec).as(code.name()).isNotNull();
            assertThat(code.getStatus()).as(code.name() + " 상태").isEqualTo(HttpStatus.valueOf((Integer) spec[0]));
            assertThat(code.getMessage()).as(code.name() + " 메시지").isEqualTo(spec[1]);
        }
    }

    @Test
    @DisplayName("REQ-008 검증 사유 표준 문구가 API_SPEC 2절과 일치한다")
    void 검증_사유_문구가_명세와_일치한다() {
        assertThat(ValidationMessages.CODE_FORMAT).isEqualTo("영문 대문자, 숫자, 밑줄(_)만 20자 이내로 입력할 수 있습니다.");
        assertThat(ValidationMessages.REQUIRED).isEqualTo("필수 입력 항목입니다.");
        assertThat(ValidationMessages.length(100)).isEqualTo(ValidationMessages.LENGTH_100).isEqualTo("100자 이내로 입력하세요.");
        assertThat(ValidationMessages.length(500)).isEqualTo(ValidationMessages.LENGTH_500);
        assertThat(ValidationMessages.SORT_ORDER).isEqualTo("0~9999 사이의 숫자를 입력하세요.");
        assertThat(ValidationMessages.USE_YN).isEqualTo("Y 또는 N을 입력하세요.");
        assertThat(ValidationMessages.LOGIN_ID).isEqualTo("영문과 숫자 4~20자로 입력하세요.");
        assertThat(ValidationMessages.PASSWORD).isEqualTo("영문과 숫자를 포함하여 8~64자로 입력하세요. (영문·숫자·특수문자만 사용할 수 있습니다)");
        assertThat(ValidationMessages.PAGE).isEqualTo("허용되지 않은 값입니다.");
        assertThat(ValidationMessages.RESTORE_COUNT).isEqualTo("1~100건을 선택하세요.");
    }
}
