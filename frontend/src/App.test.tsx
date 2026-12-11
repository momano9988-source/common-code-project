import { screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderApp, signInMock } from './test/renderApp';

describe('App 라우팅(로그인 상태)', () => {
  it('/ 진입 시 /codes 자리표시 페이지를 표시한다', async () => {
    signInMock('manager');
    const router = renderApp('/');

    expect(await screen.findByRole('heading', { name: '공통코드 관리' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/codes');
  });

  it('/accounts 경로는 "계정 관리" 화면을 표시한다', async () => {
    signInMock('manager');
    renderApp('/accounts');

    expect(await screen.findByRole('heading', { name: '계정 관리' })).toBeDefined();
  });

  // 로그인 상태의 /login·/password-change는 DEC-046에 따라 이동한다(auth/redirectRules.test.tsx).
  it('/login 경로는 비로그인 상태에서 "로그인" 화면을 표시한다', async () => {
    renderApp('/login');

    expect(await screen.findByRole('heading', { name: '로그인' })).toBeDefined();
  });

  it('정의되지 않은 경로는 / 를 거쳐 /codes로 이동한다', async () => {
    signInMock('manager');
    const router = renderApp('/nowhere');

    expect(await screen.findByRole('heading', { name: '공통코드 관리' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/codes');
  });
});
