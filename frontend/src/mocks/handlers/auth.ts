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
 * 목 로그인 규칙(비밀번호 값을 저장하지 않음): 목 계정에 있는 아이디 + 비어 있지 않은 비밀번호 → 성공,
 * 없는 아이디 또는 빈 비밀번호 → 401 AUTH_LOGIN_FAILED.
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
    const loginId = toLoginId(text(body.loginId));
    const password = text(body.password);
    if (loginId === '' && password === '') {
      return errorResponse('VALIDATION_FAILED', {
        fieldErrors: [
          { field: 'loginId', reason: MESSAGES.required },
          { field: 'password', reason: MESSAGES.required },
        ],
      });
    }
    const account = mockDb.accounts.find((a) => a.loginId === loginId);
    if (!account || password === '') return errorResponse('AUTH_LOGIN_FAILED');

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
