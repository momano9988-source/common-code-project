import { http as mswHttp, HttpResponse } from 'msw';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { server } from '../mocks/server';
import {
  ApiError,
  buildQuery,
  http,
  readCsrfToken,
  setCommonErrorHandlers,
  type CommonErrorHandlers,
} from './client';
import type { ErrorBody } from './types';

const COOKIE_NAME = 'XSRF-TOKEN';

function errorBody(overrides: Partial<ErrorBody['error']>): ErrorBody {
  return {
    error: {
      code: 'VALIDATION_FAILED',
      message: '입력값을 확인하세요.',
      fieldErrors: null,
      details: null,
      traceId: null,
      ...overrides,
    },
  };
}

function respondWith(status: number, body: ErrorBody) {
  server.use(mswHttp.all('/api/t', () => HttpResponse.json(body, { status })));
}

let handlers: { [K in keyof CommonErrorHandlers]: ReturnType<typeof vi.fn> };

beforeEach(() => {
  handlers = { onSessionExpired: vi.fn(), onPasswordChangeRequired: vi.fn(), onMessage: vi.fn() };
  setCommonErrorHandlers(handlers as CommonErrorHandlers);
});
afterEach(() => setCommonErrorHandlers(null));

describe('CSRF 헤더(API_SPEC 1.5)', () => {
  function captureHeaders() {
    const seen: Record<string, string | null> = {};
    server.use(
      mswHttp.all('/api/t', ({ request }) => {
        seen[request.method] = request.headers.get('X-XSRF-TOKEN');
        return HttpResponse.json({ data: {} });
      }),
    );
    return seen;
  }

  it('POST/PUT/DELETE에 쿠키 값을 그대로 X-XSRF-TOKEN으로 보낸다', async () => {
    document.cookie = `${COOKIE_NAME}=abc%3D-123.x; path=/`;
    const seen = captureHeaders();

    await http.post('/t', { body: {} });
    await http.put('/t', { body: {} });
    await http.delete('/t');

    expect(seen).toEqual({
      POST: 'abc%3D-123.x',
      PUT: 'abc%3D-123.x',
      DELETE: 'abc%3D-123.x',
    });
  });

  it('GET에는 헤더를 붙이지 않는다', async () => {
    document.cookie = `${COOKIE_NAME}=token-1; path=/`;
    const seen = captureHeaders();

    await http.get('/t');

    expect(seen.GET).toBeNull();
  });

  it('토큰을 저장하지 않고 요청마다 쿠키에서 다시 읽는다', async () => {
    const seen = captureHeaders();
    document.cookie = `${COOKIE_NAME}=first; path=/`;
    await http.post('/t');
    expect(seen.POST).toBe('first');

    document.cookie = `${COOKIE_NAME}=second; path=/`;
    await http.post('/t');
    expect(seen.POST).toBe('second');
  });

  it('다른 쿠키와 섞여 있어도 XSRF-TOKEN만 읽는다', () => {
    document.cookie = 'other=1; path=/';
    document.cookie = `${COOKIE_NAME}=mine; path=/`;
    document.cookie = 'XSRF-TOKEN-X=no; path=/';

    expect(readCsrfToken()).toBe('mine');
    document.cookie = 'other=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/';
    document.cookie = 'XSRF-TOKEN-X=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/';
  });

  it('쿠키가 없으면 헤더 없이 보낸다', async () => {
    const seen = captureHeaders();

    await http.post('/t');

    expect(seen.POST).toBeNull();
  });
});

describe('응답 처리', () => {
  it('JSON 본문 전체(data, message)를 반환한다', async () => {
    server.use(mswHttp.get('/api/t', () => HttpResponse.json({ data: { a: 1 }, message: '안내' })));

    expect(await http.get('/t')).toEqual({ data: { a: 1 }, message: '안내' });
  });

  it('204는 본문 없이 성공한다', async () => {
    server.use(mswHttp.post('/api/t', () => new HttpResponse(null, { status: 204 })));

    await expect(http.postNoContent('/t')).resolves.toBeUndefined();
  });

  it('JSON 본문과 Content-Type을 보낸다', async () => {
    let received: { type: string | null; body: unknown } | null = null;
    server.use(
      mswHttp.post('/api/t', async ({ request }) => {
        received = { type: request.headers.get('Content-Type'), body: await request.json() };
        return HttpResponse.json({ data: {} });
      }),
    );

    await http.post('/t', { body: { name: '값' } });

    expect(received).toEqual({
      type: 'application/json; charset=UTF-8',
      body: { name: '값' },
    });
  });

  it('쿼리 문자열을 만들고 빈 값은 제외한다', async () => {
    let url = '';
    server.use(
      mswHttp.get('/api/t', ({ request }) => {
        url = request.url;
        return HttpResponse.json({ data: {} });
      }),
    );

    await http.get('/t', {
      query: { groupName: '한글 이름', page: 2, size: 20, useYn: '', x: undefined },
    });

    expect(new URL(url).search).toBe(
      '?groupName=%ED%95%9C%EA%B8%80+%EC%9D%B4%EB%A6%84&page=2&size=20',
    );
    expect(buildQuery({ a: undefined, b: null, c: '' })).toBe('');
  });
});

describe('오류 파싱', () => {
  it('오류 본문을 ApiError로 변환한다(fieldErrors·details·traceId 포함)', async () => {
    respondWith(
      409,
      errorBody({
        code: 'RESTORE_TARGET_INVALID',
        message: '복원할 수 없는 항목이 있어 복원하지 않았습니다.',
        details: [{ groupCode: 'A', reason: '이미 복원되었거나 존재하지 않습니다.' }],
      }),
    );

    const error = await http.post('/t').catch((e: unknown) => e);

    expect(error).toBeInstanceOf(ApiError);
    const apiError = error as ApiError;
    expect(apiError.status).toBe(409);
    expect(apiError.code).toBe('RESTORE_TARGET_INVALID');
    expect(apiError.message).toBe('복원할 수 없는 항목이 있어 복원하지 않았습니다.');
    expect(apiError.details).toEqual([
      { groupCode: 'A', reason: '이미 복원되었거나 존재하지 않습니다.' },
    ]);
    expect(apiError.fieldErrors).toBeNull();
    expect(apiError.traceId).toBeNull();
  });

  it('VALIDATION_FAILED, 404, 409, 그 외 400은 공통 처리 없이 화면으로 넘긴다', async () => {
    const cases: Array<[number, ErrorBody['error']['code']]> = [
      [400, 'VALIDATION_FAILED'],
      [400, 'BAD_REQUEST'],
      [400, 'AUTH_CURRENT_PASSWORD_MISMATCH'],
      [401, 'AUTH_LOGIN_FAILED'],
      [404, 'GROUP_NOT_FOUND'],
      [409, 'GROUP_CODE_DUPLICATE'],
    ];
    for (const [status, code] of cases) {
      respondWith(status, errorBody({ code }));
      const error = (await http.get('/t').catch((e: unknown) => e)) as ApiError;
      expect(error.code).toBe(code);
      expect(error.handled).toBe(false);
    }
    expect(handlers.onSessionExpired).not.toHaveBeenCalled();
    expect(handlers.onPasswordChangeRequired).not.toHaveBeenCalled();
    expect(handlers.onMessage).not.toHaveBeenCalled();
  });

  it('fieldErrors를 그대로 전달한다', async () => {
    respondWith(
      400,
      errorBody({ fieldErrors: [{ field: 'groupCode', reason: '필수 입력 항목입니다.' }] }),
    );

    const error = (await http.post('/t').catch((e: unknown) => e)) as ApiError;

    expect(error.fieldErrors).toEqual([{ field: 'groupCode', reason: '필수 입력 항목입니다.' }]);
  });
});

describe('공통 오류 처리(API_SPEC 1.6 표)', () => {
  it('401 AUTH_UNAUTHENTICATED(일반 요청): 세션 만료 처리', async () => {
    respondWith(401, errorBody({ code: 'AUTH_UNAUTHENTICATED', message: '로그인이 필요합니다.' }));

    const error = (await http.get('/t').catch((e: unknown) => e)) as ApiError;

    expect(handlers.onSessionExpired).toHaveBeenCalledOnce();
    expect(handlers.onMessage).not.toHaveBeenCalled();
    expect(error.handled).toBe(true);
  });

  it('401 AUTH_UNAUTHENTICATED(앱 시작 me): 안내 없음', async () => {
    respondWith(401, errorBody({ code: 'AUTH_UNAUTHENTICATED' }));

    const error = (await http
      .get('/t', { silentUnauthorized: true })
      .catch((e: unknown) => e)) as ApiError;

    expect(handlers.onSessionExpired).not.toHaveBeenCalled();
    expect(handlers.onMessage).not.toHaveBeenCalled();
    expect(error.status).toBe(401);
    expect(error.handled).toBe(true);
  });

  it('403 AUTH_PASSWORD_CHANGE_REQUIRED: SCR-002 이동 처리', async () => {
    respondWith(403, errorBody({ code: 'AUTH_PASSWORD_CHANGE_REQUIRED' }));

    await http.get('/t').catch(() => undefined);

    expect(handlers.onPasswordChangeRequired).toHaveBeenCalledOnce();
    expect(handlers.onMessage).not.toHaveBeenCalled();
  });

  it('403 AUTH_CSRF_INVALID: 오류 message 대화상자', async () => {
    respondWith(
      403,
      errorBody({
        code: 'AUTH_CSRF_INVALID',
        message: '요청이 만료되었습니다. 화면을 새로고침하세요.',
      }),
    );

    await http.post('/t').catch(() => undefined);

    expect(handlers.onMessage).toHaveBeenCalledExactlyOnceWith(
      '요청이 만료되었습니다. 화면을 새로고침하세요.',
    );
  });

  it('500: "처리 중 오류가 발생했습니다. (추적번호: {traceId})"', async () => {
    respondWith(
      500,
      errorBody({ code: 'INTERNAL_ERROR', message: '서버 문구', traceId: 'trace-77' }),
    );

    const error = (await http.get('/t').catch((e: unknown) => e)) as ApiError;

    expect(handlers.onMessage).toHaveBeenCalledExactlyOnceWith(
      '처리 중 오류가 발생했습니다. (추적번호: trace-77)',
    );
    expect(error.traceId).toBe('trace-77');
    expect(error.handled).toBe(true);
  });

  it('JSON이 아닌 오류 응답은 일반 문구로 처리한다', async () => {
    server.use(
      mswHttp.get('/api/t', () => new HttpResponse('<html>Bad Gateway</html>', { status: 502 })),
    );

    const error = (await http.get('/t').catch((e: unknown) => e)) as ApiError;

    expect(error.code).toBe('INTERNAL_ERROR');
    expect(error.status).toBe(502);
    expect(handlers.onMessage).toHaveBeenCalledExactlyOnceWith('처리 중 오류가 발생했습니다.');
  });

  it('네트워크 오류는 일반 문구로 처리한다', async () => {
    server.use(mswHttp.get('/api/t', () => HttpResponse.error()));

    const error = (await http.get('/t').catch((e: unknown) => e)) as ApiError;

    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(0);
    expect(handlers.onMessage).toHaveBeenCalledExactlyOnceWith('처리 중 오류가 발생했습니다.');
  });

  it('핸들러가 등록되지 않아도 ApiError는 던진다', async () => {
    setCommonErrorHandlers(null);
    respondWith(401, errorBody({ code: 'AUTH_UNAUTHENTICATED' }));

    await expect(http.get('/t')).rejects.toBeInstanceOf(ApiError);
  });
});
