import { screen, waitFor } from '@testing-library/react';
import { http as mswHttp, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { http } from '../api/client';
import { server } from '../mocks/server';
import { renderApp, signInMock } from '../test/renderApp';

describe('공통 오류 처리 연동(API_SPEC 1.6, 앱 안에서)', () => {
  it('세션 중 401은 안내 대화상자를 띄우고 /login으로 이동한다', async () => {
    signInMock('manager');
    const router = renderApp('/codes');
    await screen.findByText('manager 님');

    server.use(
      mswHttp.get('/api/t', () =>
        HttpResponse.json(
          {
            error: {
              code: 'AUTH_UNAUTHENTICATED',
              message: '로그인이 필요합니다.',
              fieldErrors: null,
              details: null,
              traceId: null,
            },
          },
          { status: 401 },
        ),
      ),
    );
    await http.get('/t').catch(() => undefined);

    expect(await screen.findByText('세션이 만료되었습니다. 다시 로그인하세요.')).toBeDefined();
    await waitFor(() => expect(router.state.location.pathname).toBe('/login'));
    expect(screen.queryByText('manager 님')).toBeNull();
  });

  it('동시에 여러 요청이 401이어도 안내는 한 번만 표시한다', async () => {
    signInMock('manager');
    renderApp('/codes');
    await screen.findByText('manager 님');

    server.use(
      mswHttp.get('/api/t', () =>
        HttpResponse.json(
          {
            error: {
              code: 'AUTH_UNAUTHENTICATED',
              message: '로그인이 필요합니다.',
              fieldErrors: null,
              details: null,
              traceId: null,
            },
          },
          { status: 401 },
        ),
      ),
    );
    await Promise.all([http.get('/t').catch(() => 0), http.get('/t').catch(() => 0)]);

    expect(await screen.findAllByText('세션이 만료되었습니다. 다시 로그인하세요.')).toHaveLength(1);
  });

  it('403 AUTH_PASSWORD_CHANGE_REQUIRED는 /password-change로 이동하고 헤더를 변경 필요 모드로 바꾼다', async () => {
    signInMock('manager');
    const router = renderApp('/codes');
    await screen.findByText('manager 님');

    server.use(
      mswHttp.get('/api/t', () =>
        HttpResponse.json(
          {
            error: {
              code: 'AUTH_PASSWORD_CHANGE_REQUIRED',
              message: '비밀번호를 변경한 후 이용할 수 있습니다.',
              fieldErrors: null,
              details: null,
              traceId: null,
            },
          },
          { status: 403 },
        ),
      ),
    );
    await http.get('/t').catch(() => undefined);

    await waitFor(() => expect(router.state.location.pathname).toBe('/password-change'));
    await waitFor(() => expect(screen.queryByText('manager 님')).toBeNull());
    expect(screen.queryByRole('link', { name: '계정 관리' })).toBeNull();
  });

  it('500은 추적번호가 포함된 대화상자를 표시한다', async () => {
    signInMock('manager');
    renderApp('/codes');
    await screen.findByText('manager 님');

    server.use(
      mswHttp.get('/api/t', () =>
        HttpResponse.json(
          {
            error: {
              code: 'INTERNAL_ERROR',
              message: '처리 중 오류가 발생했습니다.',
              fieldErrors: null,
              details: null,
              traceId: 'tr-1',
            },
          },
          { status: 500 },
        ),
      ),
    );
    await http.get('/t').catch(() => undefined);

    expect(await screen.findByText('처리 중 오류가 발생했습니다. (추적번호: tr-1)')).toBeDefined();
  });

  it('403 AUTH_CSRF_INVALID는 서버 message 대화상자를 표시한다', async () => {
    signInMock('manager');
    renderApp('/codes');
    await screen.findByText('manager 님');

    server.use(
      mswHttp.post('/api/t', () =>
        HttpResponse.json(
          {
            error: {
              code: 'AUTH_CSRF_INVALID',
              message: '요청이 만료되었습니다. 화면을 새로고침하세요.',
              fieldErrors: null,
              details: null,
              traceId: null,
            },
          },
          { status: 403 },
        ),
      ),
    );
    await http.post('/t').catch(() => undefined);

    expect(await screen.findByText('요청이 만료되었습니다. 화면을 새로고침하세요.')).toBeDefined();
  });
});
