import { describe, expect, it } from 'vitest';
import { readCsrfToken } from '../api/client';
import * as authApi from '../api/auth';
import { ApiError } from '../api/client';
import { MESSAGES } from '../utils/validation';
import { mockDb } from './db';

// 비밀번호 값은 소스에 두지 않고 실행 시 생성한다.
function randomPassword(): string {
  return `Pw${crypto.randomUUID().replaceAll('-', '').slice(0, 10)}9`;
}

async function expectApiError(promise: Promise<unknown>, status: number, code: string) {
  const error = (await promise.then(
    () => null,
    (e: unknown) => e,
  )) as ApiError | null;
  expect(error).toBeInstanceOf(ApiError);
  expect(error?.status).toBe(status);
  expect(error?.code).toBe(code);
  return error as ApiError;
}

describe('인증 목 핸들러(API-15~18)', () => {
  it('GET /me: 비로그인은 401 AUTH_UNAUTHENTICATED이고 XSRF-TOKEN 쿠키를 발급한다', async () => {
    expect(readCsrfToken()).toBeNull();

    await expectApiError(authApi.getMe(), 401, 'AUTH_UNAUTHENTICATED');

    expect(readCsrfToken()).not.toBeNull();
  });

  it('로그인 성공: 응답 data와 토큰 재발급, 이후 /me 200', async () => {
    await authApi.getMe().catch(() => undefined);
    const before = readCsrfToken();

    const user = await authApi.login({ loginId: ' MANAGER ', password: randomPassword() });

    expect(user).toEqual({ loginId: 'manager', passwordChangeRequired: false });
    expect(readCsrfToken()).not.toBe(before);
    expect(await authApi.getMe()).toEqual(user);
  });

  it('초기 admin은 passwordChangeRequired=true로 로그인된다', async () => {
    await authApi.getMe().catch(() => undefined);

    expect(await authApi.login({ loginId: 'admin', password: randomPassword() })).toEqual({
      loginId: 'admin',
      passwordChangeRequired: true,
    });
  });

  it('없는 아이디·공백뿐인 비밀번호는 401 AUTH_LOGIN_FAILED(같은 문구)', async () => {
    await authApi.getMe().catch(() => undefined);

    const unknown = await expectApiError(
      authApi.login({ loginId: 'nobody', password: randomPassword() }),
      401,
      'AUTH_LOGIN_FAILED',
    );
    const blank = await expectApiError(
      authApi.login({ loginId: 'manager', password: '   ' }),
      401,
      'AUTH_LOGIN_FAILED',
    );
    expect(unknown.message).toBe('아이디 또는 비밀번호가 올바르지 않습니다.');
    expect(blank.message).toBe(unknown.message);
  });

  it('아이디·비밀번호가 모두 비면 400 VALIDATION_FAILED(필드 2건, 사유 "필수 입력 항목입니다.")', async () => {
    await authApi.getMe().catch(() => undefined);

    const error = await expectApiError(
      authApi.login({ loginId: '', password: '' }),
      400,
      'VALIDATION_FAILED',
    );
    expect(error.fieldErrors).toEqual([
      { field: 'loginId', reason: MESSAGES.required },
      { field: 'password', reason: MESSAGES.required },
    ]);
  });

  it('아이디만 비면(빈 문자열·공백뿐) 아이디 필드만 400', async () => {
    await authApi.getMe().catch(() => undefined);

    for (const loginId of ['', '   ']) {
      const error = await expectApiError(
        authApi.login({ loginId, password: randomPassword() }),
        400,
        'VALIDATION_FAILED',
      );
      expect(error.fieldErrors).toEqual([{ field: 'loginId', reason: MESSAGES.required }]);
    }
  });

  it('비밀번호만 비면 비밀번호 필드만 400(존재하지 않는 아이디여도 같다)', async () => {
    await authApi.getMe().catch(() => undefined);

    for (const loginId of ['manager', 'nobody']) {
      const error = await expectApiError(
        authApi.login({ loginId, password: '' }),
        400,
        'VALIDATION_FAILED',
      );
      expect(error.fieldErrors).toEqual([{ field: 'password', reason: MESSAGES.required }]);
    }
  });

  it('필드 누락·null도 빈 값으로 보고 빈 필드만 fieldErrors에 담는다', async () => {
    await authApi.getMe().catch(() => undefined);
    const post = async (body: Record<string, unknown>) => {
      const response = await fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': readCsrfToken() ?? '' },
        body: JSON.stringify(body),
      });
      return { status: response.status, body: await response.json() };
    };
    const pw = randomPassword();

    const missingBoth = await post({});
    const nullLoginId = await post({ loginId: null, password: pw });
    const missingPassword = await post({ loginId: 'manager' });
    const nullPassword = await post({ loginId: 'manager', password: null });

    for (const result of [missingBoth, nullLoginId, missingPassword, nullPassword]) {
      expect(result.status).toBe(400);
      expect(result.body.error.code).toBe('VALIDATION_FAILED');
    }
    const fields = (r: { body: { error: { fieldErrors: { field: string }[] } } }) =>
      r.body.error.fieldErrors.map((f) => f.field);
    expect(fields(missingBoth)).toEqual(['loginId', 'password']);
    expect(fields(nullLoginId)).toEqual(['loginId']);
    expect(fields(missingPassword)).toEqual(['password']);
    expect(fields(nullPassword)).toEqual(['password']);
  });

  it('필드의 JSON 타입이 다르면 400 BAD_REQUEST', async () => {
    await authApi.getMe().catch(() => undefined);
    const response = await fetch('/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': readCsrfToken() ?? '' },
      body: JSON.stringify({ loginId: 123, password: randomPassword() }),
    });
    expect(response.status).toBe(400);
    expect((await response.json()).error.code).toBe('BAD_REQUEST');
  });

  it('CSRF 헤더가 없으면 로그인·로그아웃도 403 AUTH_CSRF_INVALID', async () => {
    await authApi.getMe().catch(() => undefined);
    const headers = { 'Content-Type': 'application/json' };

    const login = await fetch('/api/auth/login', { method: 'POST', headers, body: '{}' });
    const logout = await fetch('/api/auth/logout', { method: 'POST' });

    for (const response of [login, logout]) {
      expect(response.status).toBe(403);
      expect((await response.json()).error.code).toBe('AUTH_CSRF_INVALID');
    }
  });

  it('로그아웃은 204이고 세션을 끊는다(비로그인에서도 204)', async () => {
    await authApi.getMe().catch(() => undefined);
    await authApi.login({ loginId: 'manager', password: randomPassword() });

    await authApi.logout();
    expect(mockDb.sessionLoginId).toBeNull();
    await expectApiError(authApi.getMe(), 401, 'AUTH_UNAUTHENTICATED');
    await expect(authApi.logout()).resolves.toBeUndefined();
  });

  it('변경 필요 상태에서는 me·password·logout만 허용하고 그 외는 403 AUTH_PASSWORD_CHANGE_REQUIRED', async () => {
    await authApi.getMe().catch(() => undefined);
    await authApi.login({ loginId: 'admin', password: randomPassword() });

    expect(await authApi.getMe()).toEqual({ loginId: 'admin', passwordChangeRequired: true });
    // 계약에 없는 보호 API는 이 TASK의 핸들러가 없으므로 가드만 직접 확인한다.
    const { guardRequest } = await import('./session');
    const result = guardRequest(new Request('http://localhost/api/groups'));
    expect('rejection' in result && result.rejection.status).toBe(403);
    await expect(authApi.logout()).resolves.toBeUndefined();
  });

  it('비밀번호 변경: 규칙 위반 400, 현재와 동일 400, 성공 시 변경 필요 해제', async () => {
    await authApi.getMe().catch(() => undefined);
    await authApi.login({ loginId: 'admin', password: randomPassword() });
    const current = randomPassword();

    const weak = await expectApiError(
      authApi.changePassword({ currentPassword: current, newPassword: 'a1'.repeat(3) }),
      400,
      'VALIDATION_FAILED',
    );
    expect(weak.fieldErrors).toEqual([{ field: 'newPassword', reason: MESSAGES.password }]);
    await expectApiError(
      authApi.changePassword({ currentPassword: current, newPassword: current }),
      400,
      'AUTH_PASSWORD_SAME_AS_CURRENT',
    );

    const response = await authApi.changePassword({
      currentPassword: current,
      newPassword: randomPassword(),
    });
    expect(response.data).toEqual({ loginId: 'admin', passwordChangeRequired: false });
    expect(response.message).toBe('비밀번호가 변경되었습니다.');
    expect(await authApi.getMe()).toEqual({ loginId: 'admin', passwordChangeRequired: false });
  });

  it('비로그인 상태의 비밀번호 변경은 401', async () => {
    await authApi.getMe().catch(() => undefined);

    await expectApiError(
      authApi.changePassword({ currentPassword: randomPassword(), newPassword: randomPassword() }),
      401,
      'AUTH_UNAUTHENTICATED',
    );
  });

  it('본문이 해석되지 않으면 400 BAD_REQUEST', async () => {
    await authApi.getMe().catch(() => undefined);
    const response = await fetch('/api/auth/login', {
      method: 'POST',
      headers: { 'X-XSRF-TOKEN': readCsrfToken() ?? '' },
      body: 'not json',
    });
    expect(response.status).toBe(400);
    expect((await response.json()).error.code).toBe('BAD_REQUEST');
  });
});
