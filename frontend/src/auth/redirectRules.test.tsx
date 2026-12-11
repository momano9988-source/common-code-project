import { QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { describe, expect, it } from 'vitest';
import { createQueryClient } from '../api/queryClient';
import { mockDb } from '../mocks/db';
import { routes } from '../router';
import { renderApp, signInMock } from '../test/renderApp';

// 비밀번호 값은 소스에 두지 않고 실행 시 생성한다.
const randomPassword = () => `Pw${crypto.randomUUID().replaceAll('-', '').slice(0, 10)}9`;

/** 목의 admin은 변경 필요 상태, manager는 변경 불필요 상태다. */
const REQUIRED = 'admin';
const NOT_REQUIRED = 'manager';

function renderWithHistory(entries: string[], index: number) {
  const router = createMemoryRouter(routes, { initialEntries: entries, initialIndex: index });
  render(
    <QueryClientProvider client={createQueryClient()}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
  return router;
}

describe('주소 직접 접근 이동 규칙(SCREEN_DESIGN 4절 표, DEC-046)', () => {
  // 표 1행
  it('비로그인 + /login → SCR-001 표시', async () => {
    const router = renderApp('/login');

    expect(await screen.findByRole('heading', { name: '로그인' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/login');
  });

  // 표 2행
  it.each(['/codes', '/accounts', '/password-change'])(
    '비로그인 + %s → /login으로 이동',
    async (path) => {
      const router = renderApp(path);

      expect(await screen.findByRole('heading', { name: '로그인' })).toBeDefined();
      expect(router.state.location.pathname).toBe('/login');
    },
  );

  // 표 3행
  it('변경 필요 + /password-change → SCR-002 표시', async () => {
    signInMock(REQUIRED);
    const router = renderApp('/password-change');

    expect(await screen.findByRole('heading', { name: '비밀번호 변경' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/password-change');
  });

  // 표 4행
  it('변경 필요 + /login → /password-change로 이동(replace)', async () => {
    signInMock(REQUIRED);
    const router = renderApp('/login');

    expect(await screen.findByRole('heading', { name: '비밀번호 변경' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/password-change');
    expect(router.state.historyAction).toBe('REPLACE');
    // 안내 문구·대화상자 없음
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  // 표 5행
  it.each(['/codes', '/accounts'])('변경 필요 + %s → /password-change로 이동', async (path) => {
    signInMock(REQUIRED);
    const router = renderApp(path);

    expect(await screen.findByRole('heading', { name: '비밀번호 변경' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/password-change');
    expect(router.state.historyAction).toBe('REPLACE');
  });

  // 표 6행
  it('변경 불필요 + /login → /codes로 이동(replace)', async () => {
    signInMock(NOT_REQUIRED);
    const router = renderApp('/login');

    expect(await screen.findByRole('heading', { name: '공통코드 관리' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/codes');
    expect(router.state.historyAction).toBe('REPLACE');
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  // 표 7행
  it('변경 불필요 + /password-change → /codes로 이동(replace)', async () => {
    signInMock(NOT_REQUIRED);
    const router = renderApp('/password-change');

    expect(await screen.findByRole('heading', { name: '공통코드 관리' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/codes');
    expect(router.state.historyAction).toBe('REPLACE');
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  // 표 8행
  it.each([
    ['/codes', '공통코드 관리'],
    ['/accounts', '계정 관리'],
  ])('변경 불필요 + %s → 해당 화면 표시', async (path, heading) => {
    signInMock(NOT_REQUIRED);
    const router = renderApp(path);

    expect(await screen.findByRole('heading', { name: heading })).toBeDefined();
    expect(router.state.location.pathname).toBe(path);
  });

  it.each(['/login', '/password-change'])(
    '로그인 상태 확인(API-17) 중에는 %s에서 로딩을 표시하고 이동·화면 표시를 보류한다',
    async (path) => {
      signInMock(NOT_REQUIRED);
      const router = renderApp(path);

      expect(screen.getByLabelText('로딩 중')).toBeDefined();
      expect(router.state.location.pathname).toBe(path);
      expect(screen.queryByRole('heading', { name: '로그인' })).toBeNull();
      expect(screen.queryByRole('heading', { name: '비밀번호 변경' })).toBeNull();
      await screen.findByRole('heading', { name: '공통코드 관리' });
    },
  );

  it('비로그인 /login은 확인이 끝나기 전에 로그인 화면을 보이지 않고 로딩을 표시한다', async () => {
    renderApp('/login');

    expect(screen.getByLabelText('로딩 중')).toBeDefined();
    expect(screen.queryByRole('heading', { name: '로그인' })).toBeNull();
    expect(await screen.findByRole('heading', { name: '로그인' })).toBeDefined();
  });

  it('뒤로 가기: /login에서 이동한 뒤 뒤로 가면 이전 화면으로 가며 반복 이동하지 않는다', async () => {
    signInMock(NOT_REQUIRED);
    const router = renderWithHistory(['/accounts', '/login'], 1);
    await waitFor(() => expect(router.state.location.pathname).toBe('/codes'));

    await router.navigate(-1);

    await waitFor(() => expect(router.state.location.pathname).toBe('/accounts'));
    expect(await screen.findByRole('heading', { name: '계정 관리' })).toBeDefined();
    // 한 번 더 렌더링이 지나도 다시 이동하지 않는다
    await new Promise((resolve) => setTimeout(resolve, 50));
    expect(router.state.location.pathname).toBe('/accounts');
  });

  it('뒤로 가기: /password-change에서 이동한 뒤 뒤로 가면 반복 이동하지 않는다', async () => {
    signInMock(NOT_REQUIRED);
    const router = renderWithHistory(['/accounts', '/password-change'], 1);
    await waitFor(() => expect(router.state.location.pathname).toBe('/codes'));

    await router.navigate(-1);

    await waitFor(() => expect(router.state.location.pathname).toBe('/accounts'));
    await new Promise((resolve) => setTimeout(resolve, 50));
    expect(router.state.location.pathname).toBe('/accounts');
  });
});

describe('로그인·변경 성공 직후 이동이 새 규칙과 충돌하지 않는다', () => {
  async function login(loginId: string) {
    await userEvent.type(await screen.findByLabelText('아이디'), loginId);
    await userEvent.type(screen.getByLabelText('비밀번호'), randomPassword());
    await userEvent.click(screen.getByRole('button', { name: '로그인' }));
  }

  it('로그인 성공(변경 필요) → SCR-002, 한 번만 이동(replace)', async () => {
    const router = renderApp('/login');
    await login(REQUIRED);

    expect(await screen.findByRole('heading', { name: '비밀번호 변경' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/password-change');
    expect(router.state.historyAction).toBe('REPLACE');
  });

  it('로그인 성공(변경 불필요) → SCR-003, 뒤로 가기로 /login에 되돌아가지 않는다', async () => {
    mockDb.sessionLoginId = null;
    const router = renderWithHistory(['/accounts', '/login'], 1);
    await login(NOT_REQUIRED);

    expect(await screen.findByRole('heading', { name: '공통코드 관리' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/codes');
    expect(router.state.historyAction).toBe('REPLACE');
    await router.navigate(-1);
    // 비로그인이었던 /accounts는 로그인 상태이므로 그대로 표시된다(/login으로 돌아가지 않음)
    await waitFor(() => expect(router.state.location.pathname).toBe('/accounts'));
  });

  it('SCR-002 변경 성공 → /codes 이동, 스낵바 1회, 이동 1회(replace), 뒤로 가기 반복 없음', async () => {
    signInMock(REQUIRED);
    const router = renderWithHistory(['/accounts', '/password-change'], 1);
    await screen.findByRole('heading', { name: '비밀번호 변경' });
    const next = randomPassword();
    await userEvent.type(screen.getByLabelText('현재 비밀번호'), randomPassword());
    await userEvent.type(screen.getByLabelText('새 비밀번호'), next);
    await userEvent.type(screen.getByLabelText('새 비밀번호 확인'), next);
    await userEvent.click(screen.getByRole('button', { name: '변경' }));

    expect(await screen.findByRole('heading', { name: '공통코드 관리' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/codes');
    expect(router.state.historyAction).toBe('REPLACE');
    // 스낵바가 중복 표시되지 않는다
    expect(screen.getAllByText('비밀번호가 변경되었습니다.')).toHaveLength(1);
    await new Promise((resolve) => setTimeout(resolve, 100));
    expect(screen.getAllByText('비밀번호가 변경되었습니다.')).toHaveLength(1);

    // 뒤로 가면 /password-change가 아니라 이전 화면(/accounts)이다
    await router.navigate(-1);
    await waitFor(() => expect(router.state.location.pathname).toBe('/accounts'));
    await new Promise((resolve) => setTimeout(resolve, 50));
    expect(router.state.location.pathname).toBe('/accounts');
  });
});
