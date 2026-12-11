import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http as mswHttp, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { server } from '../mocks/server';
import { renderApp } from '../test/renderApp';

// 비밀번호 값은 소스에 두지 않고 실행 시 생성한다.
const randomPassword = () => `Pw${crypto.randomUUID().replaceAll('-', '').slice(0, 10)}9`;

async function openLogin() {
  const router = renderApp('/login');
  await screen.findByRole('heading', { name: '로그인' });
  return router;
}

const idInput = () => screen.getByLabelText('아이디');
const pwInput = () => screen.getByLabelText('비밀번호');
const submitButton = () => screen.getByRole('button', { name: '로그인' });

describe('SCR-001 로그인 (REQ-012)', () => {
  it('아이디·비밀번호 입력란과 로그인 버튼만 있고 회원가입·비밀번호 찾기 링크는 없다', async () => {
    await openLogin();
    expect(idInput()).toBeDefined();
    expect(pwInput()).toBeDefined();
    expect(screen.queryByRole('link')).toBeNull();
    expect(screen.queryByText(/회원가입|비밀번호 찾기/)).toBeNull();
    // 헤더는 시스템명만
    expect(screen.queryByRole('button', { name: '로그아웃' })).toBeNull();
  });

  it('둘 다 비우면 두 입력란 아래 빈 값 문구를 표시하고 요청하지 않는다', async () => {
    const router = await openLogin();
    await userEvent.click(submitButton());
    expect(await screen.findByText('아이디를 입력하세요.')).toBeDefined();
    expect(screen.getByText('비밀번호를 입력하세요.')).toBeDefined();
    expect(router.state.location.pathname).toBe('/login');
  });

  it('아이디만 입력하면 비밀번호 문구만, 비밀번호만 입력하면 아이디 문구만 표시한다', async () => {
    await openLogin();
    await userEvent.type(idInput(), 'manager');
    await userEvent.click(submitButton());
    expect(await screen.findByText('비밀번호를 입력하세요.')).toBeDefined();
    expect(screen.queryByText('아이디를 입력하세요.')).toBeNull();

    await userEvent.clear(idInput());
    await userEvent.type(pwInput(), randomPassword());
    await userEvent.click(submitButton());
    expect(await screen.findByText('아이디를 입력하세요.')).toBeDefined();
    expect(screen.queryByText('비밀번호를 입력하세요.')).toBeNull();
  });

  it('공백만 입력한 아이디는 빈 값으로 본다', async () => {
    await openLogin();
    await userEvent.type(idInput(), '   ');
    await userEvent.type(pwInput(), randomPassword());
    await userEvent.click(submitButton());
    expect(await screen.findByText('아이디를 입력하세요.')).toBeDefined();
  });

  it('성공 + 변경 불필요 → 공통코드 관리(SCR-003)로 이동하고 헤더가 전체 모드가 된다', async () => {
    const router = await openLogin();
    await userEvent.type(idInput(), 'manager');
    await userEvent.type(pwInput(), randomPassword());
    await userEvent.click(submitButton());

    expect(await screen.findByRole('heading', { name: '공통코드 관리' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/codes');
    expect(screen.getByText('manager 님')).toBeDefined();
  });

  it('성공 + 변경 필요(admin) → 비밀번호 변경(SCR-002)으로 이동하고 헤더는 로그아웃만 보인다', async () => {
    const router = await openLogin();
    await userEvent.type(idInput(), 'admin');
    await userEvent.type(pwInput(), randomPassword());
    await userEvent.click(submitButton());

    expect(await screen.findByRole('heading', { name: '비밀번호 변경' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/password-change');
    expect(screen.getByRole('button', { name: '로그아웃' })).toBeDefined();
    expect(screen.queryByRole('navigation', { name: '주 메뉴' })).toBeNull();
  });

  it('비밀번호 입력란에서 Enter를 누르면 로그인을 제출한다', async () => {
    const router = await openLogin();
    await userEvent.type(idInput(), 'manager');
    await userEvent.type(pwInput(), `${randomPassword()}{Enter}`);

    await waitFor(() => expect(router.state.location.pathname).toBe('/codes'));
  });

  it('아이디는 앞뒤 공백·대소문자와 무관하게 서버 규칙(정규화)으로 로그인된다', async () => {
    const router = await openLogin();
    await userEvent.type(idInput(), ' MANAGER ');
    await userEvent.type(pwInput(), randomPassword());
    await userEvent.click(submitButton());
    await waitFor(() => expect(router.state.location.pathname).toBe('/codes'));
  });

  it('실패(401 AUTH_LOGIN_FAILED)는 화면 오류 문구만 표시하고 공통 대화상자는 띄우지 않는다', async () => {
    const router = await openLogin();
    await userEvent.type(idInput(), 'nobody');
    const password = randomPassword();
    await userEvent.type(pwInput(), password);
    await userEvent.click(submitButton());

    expect(await screen.findByText('아이디 또는 비밀번호가 올바르지 않습니다.')).toBeDefined();
    expect(router.state.location.pathname).toBe('/login');
    expect(screen.queryByRole('dialog')).toBeNull();
    // 세션 만료 안내도 뜨지 않는다
    expect(screen.queryByText('세션이 만료되었습니다. 다시 로그인하세요.')).toBeNull();
    // 아이디는 유지하고 비밀번호는 비운다
    expect((idInput() as HTMLInputElement).value).toBe('nobody');
    expect((pwInput() as HTMLInputElement).value).toBe('');
  });

  it('서버 400 VALIDATION_FAILED의 fieldErrors는 해당 입력란 아래 표시한다', async () => {
    server.use(
      mswHttp.post('/api/auth/login', () =>
        HttpResponse.json(
          {
            error: {
              code: 'VALIDATION_FAILED',
              message: '입력값을 확인하세요.',
              fieldErrors: [{ field: 'loginId', reason: '필수 입력 항목입니다.' }],
              details: null,
              traceId: null,
            },
          },
          { status: 400 },
        ),
      ),
    );
    await openLogin();
    await userEvent.type(idInput(), 'manager');
    await userEvent.type(pwInput(), randomPassword());
    await userEvent.click(submitButton());
    expect(await screen.findByText('필수 입력 항목입니다.')).toBeDefined();
  });

  it('서버 오류(500)는 공통 대화상자로 안내하고 로그인 화면에 머문다', async () => {
    server.use(
      mswHttp.post('/api/auth/login', () =>
        HttpResponse.json(
          {
            error: {
              code: 'INTERNAL_ERROR',
              message: '처리 중 오류가 발생했습니다.',
              fieldErrors: null,
              details: null,
              traceId: 'tr-9',
            },
          },
          { status: 500 },
        ),
      ),
    );
    const router = await openLogin();
    await userEvent.type(idInput(), 'manager');
    await userEvent.type(pwInput(), randomPassword());
    await userEvent.click(submitButton());
    expect(await screen.findByText('처리 중 오류가 발생했습니다. (추적번호: tr-9)')).toBeDefined();
    expect(screen.getAllByText(/처리 중 오류가 발생했습니다/)).toHaveLength(1);
    expect(router.state.location.pathname).toBe('/login');
  });
});
