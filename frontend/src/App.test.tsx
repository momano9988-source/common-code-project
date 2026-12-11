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

  it.each([
    ['/login', '로그인'],
    ['/password-change', '비밀번호 변경'],
    ['/accounts', '계정 관리'],
  ])('%s 경로는 "%s" 자리표시 페이지를 표시한다', async (path, title) => {
    signInMock('manager');
    renderApp(path);

    expect(await screen.findByRole('heading', { name: title })).toBeDefined();
  });

  it('정의되지 않은 경로는 / 를 거쳐 /codes로 이동한다', async () => {
    signInMock('manager');
    const router = renderApp('/nowhere');

    expect(await screen.findByRole('heading', { name: '공통코드 관리' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/codes');
  });
});
