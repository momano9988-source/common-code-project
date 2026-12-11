import { http, HttpResponse } from 'msw';
import type { ApiResponse, AuthUser, FieldError } from '../../api/types';
import { toLoginId } from '../../utils/format';
import { MESSAGES, validatePassword } from '../../utils/validation';
import { mockDb } from '../db';
import { errorResponse } from '../errors';
import { ensureCsrfCookie, guardRequest, rotateCsrfCookie } from '../session';

async function readJson(request: Request): Promise<Record<string, unknown> | null> {
  try {
    const body: unknown = await request.json();
    return typeof body === 'object' && body !== null ? (body as Record<string, unknown>) : null;
  } catch {
    return null;
  }
}

function text(value: unknown): string {
  return typeof value === 'string' ? value : '';
}

function ok(data: AuthUser, message?: string) {
  const body: ApiResponse<AuthUser> = message ? { data, message } : { data };
  return HttpResponse.json(body);
}

/**
 * 인증 핸들러(API-15~18).
 * 목 로그인 규칙(비밀번호 값을 저장하지 않음, API_SPEC 6.1 / DEC-045):
 * 아이디·비밀번호 중 하나라도 빈 값이면 400 VALIDATION_FAILED(빈 필드만 fieldErrors),
 * 목 계정에 있는 아이디 + 공백이 아닌 문자가 있는 비밀번호 → 성공,
 * 없는 아이디 또는 공백뿐인 비밀번호 → 401 AUTH_LOGIN_FAILED.
 */
export const authHandlers = [
  // API-17
  http.get('/api/auth/me', ({ request }) => {
    ensureCsrfCookie();
    const guard = guardRequest(request, { allowPasswordChangeRequired: true });
    if ('rejection' in guard) return guard.rejection;
    const account = guard.account;
    if (!account) return errorResponse('AUTH_UNAUTHENTICATED');
    return ok({ loginId: account.loginId, passwordChangeRequired: account.passwordChangeRequired });
  }),

  // API-15
  http.post('/api/auth/login', async ({ request }) => {
    const guard = guardRequest(request, { requireSession: false });
    if ('rejection' in guard) return guard.rejection;

    const body = await readJson(request);
    if (!body) return errorResponse('BAD_REQUEST');
    // 필드의 JSON 타입 불일치는 400 BAD_REQUEST(API_SPEC 6.1). 누락·null은 빈 값으로 본다.
    const rawLoginId = body.loginId ?? '';
    const rawPassword = body.password ?? '';
    if (typeof rawLoginId !== 'string' || typeof rawPassword !== 'string') {
      return errorResponse('BAD_REQUEST');
    }
    // 빈 값 판정(DEC-045): 아이디는 정규화(공백 제거·소문자) 후, 비밀번호는 정규화 없이 ""만.
    const loginId = toLoginId(rawLoginId);
    const password = rawPassword;
    const fieldErrors: FieldError[] = [];
    if (loginId === '') fieldErrors.push({ field: 'loginId', reason: MESSAGES.required });
    if (password === '') fieldErrors.push({ field: 'password', reason: MESSAGES.required });
    if (fieldErrors.length > 0) return errorResponse('VALIDATION_FAILED', { fieldErrors });

    const account = mockDb.accounts.find((a) => a.loginId === loginId);
    // 공백뿐인 비밀번호는 빈 값이 아니므로 서버까지 가서 불일치(401)가 된다. 유효한 비밀번호는 공백뿐일 수 없다.
    if (!account || password.trim() === '') return errorResponse('AUTH_LOGIN_FAILED');

    mockDb.sessionLoginId = account.loginId; // 기존 세션은 버리고 새로 로그인(6.1)
    rotateCsrfCookie();
    return ok({ loginId: account.loginId, passwordChangeRequired: account.passwordChangeRequired });
  }),

  // API-16
  http.post('/api/auth/logout', ({ request }) => {
    const guard = guardRequest(request, { requireSession: false });
    if ('rejection' in guard) return guard.rejection;
    mockDb.sessionLoginId = null;
    rotateCsrfCookie();
    return new HttpResponse(null, { status: 204 });
  }),

  // API-18
  http.put('/api/auth/password', async ({ request }) => {
    const guard = guardRequest(request, { allowPasswordChangeRequired: true });
    if ('rejection' in guard) return guard.rejection;
    const account = guard.account;
    if (!account) return errorResponse('AUTH_UNAUTHENTICATED');

    const body = await readJson(request);
    if (!body) return errorResponse('BAD_REQUEST');
    const currentPassword = text(body.currentPassword);
    const newPassword = text(body.newPassword);

    // 목은 현재 비밀번호를 저장하지 않으므로 AUTH_CURRENT_PASSWORD_MISMATCH는 만들지 않는다.
    const fieldErrors: FieldError[] = [];
    if (currentPassword === '') {
      fieldErrors.push({ field: 'currentPassword', reason: MESSAGES.required });
    }
    const newReason = validatePassword(newPassword);
    if (newReason) fieldErrors.push({ field: 'newPassword', reason: newReason });
    if (fieldErrors.length > 0) return errorResponse('VALIDATION_FAILED', { fieldErrors });
    if (currentPassword === newPassword) return errorResponse('AUTH_PASSWORD_SAME_AS_CURRENT');

    account.passwordChangeRequired = false;
    return ok(
      { loginId: account.loginId, passwordChangeRequired: false },
      '비밀번호가 변경되었습니다.',
    );
  }),
];
