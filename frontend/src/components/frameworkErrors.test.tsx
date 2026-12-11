import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http as mswHttp } from 'msw';
import { describe, expect, it, vi } from 'vitest';
import { ApiError, http, setCommonErrorHandlers, type CommonErrorHandlers } from '../api/client';
import type { ErrorCode } from '../api/types';
import { ERROR_TABLE, errorResponse } from '../mocks/errors';
import { server } from '../mocks/server';
import { FeedbackProvider, useFeedback } from './FeedbackProvider';

// API_SPEC 1.6·2절(DEC-044): 프레임워크 오류 4종은 오류 message 대화상자(별도 화면 처리 없음).
const CASES: Array<{ code: ErrorCode; status: number; message: string }> = [
  { code: 'API_NOT_FOUND', status: 404, message: '요청한 기능을 찾을 수 없습니다.' },
  { code: 'METHOD_NOT_ALLOWED', status: 405, message: '지원하지 않는 요청 방식입니다.' },
  { code: 'NOT_ACCEPTABLE', status: 406, message: '지원하지 않는 응답 형식입니다.' },
  { code: 'UNSUPPORTED_MEDIA_TYPE', status: 415, message: '지원하지 않는 요청 형식입니다.' },
];

function Trigger() {
  const { showApiError } = useFeedback();
  return (
    <button
      type="button"
      onClick={() => {
        http.get('/t').catch((error: unknown) => showApiError(error));
      }}
    >
      호출
    </button>
  );
}

describe('프레임워크 오류 코드 4종 (DEC-044)', () => {
  it.each(CASES)('$status $code: ApiError로 전달되고 공통 처리 대상이 아니다', async (c) => {
    const handlers = {
      onSessionExpired: vi.fn(),
      onPasswordChangeRequired: vi.fn(),
      onMessage: vi.fn(),
    };
    setCommonErrorHandlers(handlers as CommonErrorHandlers);
    try {
      server.use(mswHttp.get('/api/t', () => errorResponse(c.code)));
      const error = await http.get('/t').catch((e: unknown) => e);
      expect(error).toBeInstanceOf(ApiError);
      const apiError = error as ApiError;
      expect(apiError.status).toBe(c.status);
      expect(apiError.code).toBe(c.code);
      expect(apiError.handled).toBe(false);
      expect(apiError.message).toBe(c.message);
      expect(handlers.onMessage).not.toHaveBeenCalled();
      expect(handlers.onSessionExpired).not.toHaveBeenCalled();
    } finally {
      setCommonErrorHandlers(null);
    }
  });

  it.each(CASES)('$status $code: 서버 message를 오류 대화상자로 표시한다', async (c) => {
    server.use(mswHttp.get('/api/t', () => errorResponse(c.code)));
    render(
      <FeedbackProvider>
        <Trigger />
      </FeedbackProvider>,
    );
    await userEvent.click(screen.getByRole('button', { name: '호출' }));
    expect(await screen.findByText(c.message)).toBeDefined();
  });

  it('목 오류 표가 API_SPEC 2절 상태·메시지와 같다', () => {
    for (const c of CASES) {
      expect(ERROR_TABLE[c.code]).toEqual({ status: c.status, message: c.message });
    }
  });
});
