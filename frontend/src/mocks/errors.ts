import { HttpResponse } from 'msw';
import type { ErrorBody, ErrorCode, ErrorDetail, FieldError } from '../api/types';

// API_SPEC 2절 오류 코드 표(HTTP 상태·화면 표시 메시지). 계약과 글자 단위로 같아야 한다.
export const ERROR_TABLE: Record<ErrorCode, { status: number; message: string }> = {
  VALIDATION_FAILED: { status: 400, message: '입력값을 확인하세요.' },
  BAD_REQUEST: { status: 400, message: '잘못된 요청입니다.' },
  API_NOT_FOUND: { status: 404, message: '요청한 기능을 찾을 수 없습니다.' },
  METHOD_NOT_ALLOWED: { status: 405, message: '지원하지 않는 요청 방식입니다.' },
  NOT_ACCEPTABLE: { status: 406, message: '지원하지 않는 응답 형식입니다.' },
  UNSUPPORTED_MEDIA_TYPE: { status: 415, message: '지원하지 않는 요청 형식입니다.' },
  INTERNAL_ERROR: { status: 500, message: '처리 중 오류가 발생했습니다.' },
  AUTH_UNAUTHENTICATED: { status: 401, message: '로그인이 필요합니다.' },
  AUTH_LOGIN_FAILED: { status: 401, message: '아이디 또는 비밀번호가 올바르지 않습니다.' },
  AUTH_PASSWORD_CHANGE_REQUIRED: {
    status: 403,
    message: '비밀번호를 변경한 후 이용할 수 있습니다.',
  },
  AUTH_CSRF_INVALID: { status: 403, message: '요청이 만료되었습니다. 화면을 새로고침하세요.' },
  AUTH_CURRENT_PASSWORD_MISMATCH: { status: 400, message: '현재 비밀번호가 올바르지 않습니다.' },
  AUTH_PASSWORD_SAME_AS_CURRENT: {
    status: 400,
    message: '현재 비밀번호와 다른 비밀번호를 입력하세요.',
  },
  GROUP_NOT_FOUND: { status: 404, message: '그룹코드를 찾을 수 없습니다.' },
  GROUP_CODE_DUPLICATE: { status: 409, message: '이미 등록된 그룹코드입니다.' },
  DETAIL_NOT_FOUND: { status: 404, message: '상세코드를 찾을 수 없습니다.' },
  DETAIL_CODE_DUPLICATE: { status: 409, message: '이 그룹에 이미 등록된 상세코드입니다.' },
  DETAIL_GROUP_DELETED: {
    status: 409,
    message: '그룹코드가 삭제된 상태입니다. 그룹코드를 먼저 복원하세요.',
  },
  RESTORE_TARGET_INVALID: {
    status: 409,
    message: '복원할 수 없는 항목이 있어 복원하지 않았습니다.',
  },
  ACCOUNT_NOT_FOUND: { status: 404, message: '계정을 찾을 수 없습니다.' },
  ACCOUNT_ID_DUPLICATE: { status: 409, message: '이미 사용 중인 아이디입니다.' },
  ACCOUNT_DELETE_SELF: { status: 409, message: '로그인한 본인 계정은 삭제할 수 없습니다.' },
  ACCOUNT_DELETE_LAST: { status: 409, message: '마지막 계정은 삭제할 수 없습니다.' },
};

/** API_SPEC 1.4 형식의 오류 응답. 상태·메시지는 2절 표에서 가져온다. */
export function errorResponse(
  code: ErrorCode,
  extra: { fieldErrors?: FieldError[]; details?: ErrorDetail[]; traceId?: string } = {},
) {
  const { status, message } = ERROR_TABLE[code];
  const body: ErrorBody = {
    error: {
      code,
      message,
      fieldErrors: extra.fieldErrors ?? null,
      details: extra.details ?? null,
      traceId: extra.traceId ?? null,
    },
  };
  return HttpResponse.json(body, { status });
}
