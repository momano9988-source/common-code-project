import { describe, expect, it, vi } from 'vitest';

describe('MSW 연결', () => {
  it('GET /api/auth/me는 401과 API_SPEC 1.4 오류 형식을 반환한다', async () => {
    const response = await fetch('/api/auth/me');

    expect(response.status).toBe(401);
    expect(await response.json()).toEqual({
      error: {
        code: 'AUTH_UNAUTHENTICATED',
        message: '로그인이 필요합니다.',
        fieldErrors: null,
        details: null,
        traceId: null,
      },
    });
  });

  it('핸들러가 없는 요청은 오류로 감지된다', async () => {
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});

    await expect(fetch('/api/x')).rejects.toThrow();
    // 연결 실패가 아니라 MSW가 미처리 요청으로 막았는지 확인한다.
    expect(consoleError.mock.calls.flat().join('\n')).toMatch(/\[MSW\][\s\S]*\/api\/x/);

    consoleError.mockRestore();
  });
});
