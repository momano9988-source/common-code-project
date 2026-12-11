import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { describe, expect, it, vi } from 'vitest';
import { http, HttpResponse } from 'msw';
import AppHeader from './AppHeader';
import { server } from '../mocks/server';
import { renderApp, signInMock } from '../test/renderApp';

function renderHeader(props: Parameters<typeof AppHeader>[0]) {
  const router = createMemoryRouter([{ path: '*', element: <AppHeader {...props} /> }]);
  render(<RouterProvider router={router} />);
}

describe('AppHeader 표시(SCREEN_DESIGN 3절)', () => {
  it('anonymous(SCR-001): 시스템명만 표시하고 메뉴·사용자·로그아웃이 없다', () => {
    renderHeader({ mode: 'anonymous', onLogout: vi.fn() });

    expect(screen.getByText('공통코드 관리 시스템')).toBeDefined();
    expect(screen.queryByRole('link', { name: '공통코드 관리' })).toBeNull();
    expect(screen.queryByRole('link', { name: '계정 관리' })).toBeNull();
    expect(screen.queryByText(/님$/)).toBeNull();
    expect(screen.queryByRole('button', { name: '로그아웃' })).toBeNull();
  });

  it('passwordChange(SCR-002): [로그아웃]만 표시한다', async () => {
    const onLogout = vi.fn();
    renderHeader({ mode: 'passwordChange', loginId: 'admin', onLogout });

    expect(screen.queryByRole('link', { name: '공통코드 관리' })).toBeNull();
    expect(screen.queryByRole('link', { name: '계정 관리' })).toBeNull();
    expect(screen.queryByText('admin 님')).toBeNull();
    await userEvent.click(screen.getByRole('button', { name: '로그아웃' }));
    expect(onLogout).toHaveBeenCalledOnce();
  });

  it('full: 메뉴 2개, "{loginId} 님", [로그아웃]을 표시한다', () => {
    renderHeader({ mode: 'full', loginId: 'manager', onLogout: vi.fn() });

    expect(screen.getByRole('link', { name: '공통코드 관리' }).getAttribute('href')).toBe('/codes');
    expect(screen.getByRole('link', { name: '계정 관리' }).getAttribute('href')).toBe('/accounts');
    expect(screen.getByText('manager 님')).toBeDefined();
    expect(screen.getByRole('button', { name: '로그아웃' })).toBeDefined();
  });
});

describe('앱 헤더 상태 연동', () => {
  it('비로그인(/login)은 시스템명만, 일반 로그인은 전체 헤더, 변경 필요는 로그아웃만 표시한다', async () => {
    renderApp('/login');
    expect(await screen.findByRole('heading', { name: '로그인' })).toBeDefined();
    expect(screen.queryByRole('button', { name: '로그아웃' })).toBeNull();
  });

  it('일반 로그인 상태는 메뉴와 사용자를 표시한다', async () => {
    signInMock('manager');
    renderApp('/codes');
    expect(await screen.findByText('manager 님')).toBeDefined();
    expect(screen.getByRole('link', { name: '계정 관리' })).toBeDefined();
  });

  it('변경 필요 상태는 [로그아웃]만 표시한다', async () => {
    signInMock('admin');
    renderApp('/codes');
    expect(await screen.findByRole('heading', { name: '비밀번호 변경' })).toBeDefined();
    expect(screen.getByRole('button', { name: '로그아웃' })).toBeDefined();
    expect(screen.queryByRole('link', { name: '계정 관리' })).toBeNull();
    expect(screen.queryByText('admin 님')).toBeNull();
  });

  it('[로그아웃] 클릭 시 API-16 호출 후 /login으로 이동한다', async () => {
    signInMock('manager');
    const router = renderApp('/codes');
    await userEvent.click(await screen.findByRole('button', { name: '로그아웃' }));

    expect(await screen.findByRole('heading', { name: '로그인' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/login');
  });

  it('로그아웃 API가 실패해도 /login으로 이동한다', async () => {
    server.use(http.post('/api/auth/logout', () => HttpResponse.error()));
    signInMock('manager');
    const router = renderApp('/codes');
    await userEvent.click(await screen.findByRole('button', { name: '로그아웃' }));

    // 오류 대화상자(모달)가 떠 있어 본문은 접근성 트리에서 숨겨진다.
    await waitFor(() => expect(router.state.location.pathname).toBe('/login'));
    expect(await screen.findByText('처리 중 오류가 발생했습니다.')).toBeDefined();
  });
});
