import { screen, waitFor } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { mockDb } from '../mocks/db';
import { renderApp, signInMock } from '../test/renderApp';

describe('라우트 가드(REQ-012, DEC-028 ②)', () => {
  it('비로그인 상태로 보호된 주소에 접근하면 /login으로 이동한다', async () => {
    const router = renderApp('/codes');

    expect(await screen.findByRole('heading', { name: '로그인' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/login');
  });

  it('비로그인 상태로 /password-change에 접근해도 /login으로 이동한다', async () => {
    const router = renderApp('/password-change');

    await waitFor(() => expect(router.state.location.pathname).toBe('/login'));
  });

  it('로그인 상태 확인 중에는 로딩을 표시하고 이동하지 않는다', async () => {
    signInMock('manager');
    const router = renderApp('/accounts');

    expect(screen.getByLabelText('로딩 중')).toBeDefined();
    expect(router.state.location.pathname).toBe('/accounts');
    expect(await screen.findByRole('heading', { name: '계정 관리' })).toBeDefined();
  });

  it.each(['/codes', '/accounts', '/'])(
    '변경 필요 상태에서 %s 직접 입력은 /password-change로 되돌린다',
    async (path) => {
      signInMock('admin'); // 목의 admin은 변경 필요 상태
      const router = renderApp(path);

      await waitFor(() => expect(router.state.location.pathname).toBe('/password-change'));
      expect(await screen.findByRole('heading', { name: '비밀번호 변경' })).toBeDefined();
    },
  );

  it('정상 로그인 상태는 보호된 화면에 접근할 수 있다', async () => {
    signInMock('manager');
    const router = renderApp('/accounts');

    expect(await screen.findByRole('heading', { name: '계정 관리' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/accounts');
  });

  it('변경 필요 상태가 해제되면(비밀번호 변경 후) 보호된 화면에 접근할 수 있다', async () => {
    const admin = mockDb.accounts.find((a) => a.loginId === 'admin');
    if (admin) admin.passwordChangeRequired = false;
    signInMock('admin');
    const router = renderApp('/codes');

    expect(await screen.findByRole('heading', { name: '공통코드 관리' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/codes');
  });
});
