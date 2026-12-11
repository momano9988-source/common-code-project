import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http as mswHttp, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { server } from '../mocks/server';
import { renderApp, signInMock } from '../test/renderApp';
import { MESSAGES } from '../utils/validation';

// 비밀번호 값은 소스에 두지 않고 실행 시 생성한다.
const randomPassword = () => `Pw${crypto.randomUUID().replaceAll('-', '').slice(0, 10)}9`;

const currentInput = () => screen.getByLabelText('현재 비밀번호');
const newInput = () => screen.getByLabelText('새 비밀번호');
const confirmInput = () => screen.getByLabelText('새 비밀번호 확인');
const submitButton = () => screen.getByRole('button', { name: '변경' });

async function openPasswordChange() {
  signInMock('admin');
  const router = renderApp('/password-change');
  await screen.findByRole('heading', { name: '비밀번호 변경' });
  return router;
}

function errorBody(code: string, message: string, fieldErrors: unknown = null) {
  return { error: { code, message, fieldErrors, details: null, traceId: null } };
}

describe('SCR-002 비밀번호 변경 — 변경 강제 (REQ-012)', () => {
  it('일반화된 안내 문구, 규칙 힌트, 입력란 3개를 표시하고 헤더는 로그아웃만 보인다', async () => {
    await openPasswordChange();
    expect(screen.getByText('비밀번호를 변경해야 이용할 수 있습니다.')).toBeDefined();
    expect(
      screen.getByText('* 영문과 숫자를 포함하여 8~64자 (영문·숫자·특수문자만, 공백 불가)'),
    ).toBeDefined();
    expect(currentInput()).toBeDefined();
    expect(newInput()).toBeDefined();
    expect(confirmInput()).toBeDefined();
    expect(screen.getByRole('button', { name: '로그아웃' })).toBeDefined();
    expect(screen.queryByRole('navigation', { name: '주 메뉴' })).toBeNull();
  });

  it('입력란을 벗어나면 즉시 검증한다: 새 비밀번호 규칙 위반 문구', async () => {
    await openPasswordChange();
    await userEvent.type(newInput(), 'abc1');
    await userEvent.tab();
    expect(await screen.findByText(MESSAGES.password)).toBeDefined();

    // 고치면 즉시 사라진다
    await userEvent.clear(newInput());
    await userEvent.type(newInput(), randomPassword());
    await waitFor(() => expect(screen.queryByText(MESSAGES.password)).toBeNull());
  });

  it('공백이 들어간 새 비밀번호는 규칙 위반 문구(DEC-043)', async () => {
    await openPasswordChange();
    await userEvent.type(newInput(), `${randomPassword()} `);
    await userEvent.tab();
    expect(await screen.findByText(MESSAGES.password)).toBeDefined();
  });

  it('새 비밀번호 확인이 다르면 "새 비밀번호가 일치하지 않습니다."', async () => {
    await openPasswordChange();
    await userEvent.type(newInput(), randomPassword());
    await userEvent.type(confirmInput(), randomPassword());
    await userEvent.tab();
    expect(await screen.findByText('새 비밀번호가 일치하지 않습니다.')).toBeDefined();
  });

  it('새 비밀번호가 현재와 같으면 "현재 비밀번호와 다른 비밀번호를 입력하세요."', async () => {
    await openPasswordChange();
    const same = randomPassword();
    await userEvent.type(currentInput(), same);
    await userEvent.type(newInput(), same);
    await userEvent.tab();
    expect(await screen.findByText('현재 비밀번호와 다른 비밀번호를 입력하세요.')).toBeDefined();
  });

  it('빈 채로 제출하면 세 입력란 모두 필수 문구를 표시하고 요청하지 않는다', async () => {
    let called = false;
    server.use(
      mswHttp.put('/api/auth/password', () => {
        called = true;
        return HttpResponse.json({});
      }),
    );
    await openPasswordChange();
    await userEvent.click(submitButton());
    expect(await screen.findAllByText('필수 입력 항목입니다.')).toHaveLength(3);
    expect(called).toBe(false);
  });

  it('서버 AUTH_CURRENT_PASSWORD_MISMATCH는 현재 비밀번호 입력란 아래에 표시한다', async () => {
    server.use(
      mswHttp.put('/api/auth/password', () =>
        HttpResponse.json(
          errorBody('AUTH_CURRENT_PASSWORD_MISMATCH', '현재 비밀번호가 올바르지 않습니다.'),
          { status: 400 },
        ),
      ),
    );
    const router = await openPasswordChange();
    const next = randomPassword();
    await userEvent.type(currentInput(), randomPassword());
    await userEvent.type(newInput(), next);
    await userEvent.type(confirmInput(), next);
    await userEvent.click(submitButton());

    expect(await screen.findByText('현재 비밀번호가 올바르지 않습니다.')).toBeDefined();
    expect(screen.queryByRole('dialog')).toBeNull();
    expect(router.state.location.pathname).toBe('/password-change');

    // 현재 비밀번호를 고치기 시작하면 서버 오류 표시를 지운다
    await userEvent.type(currentInput(), 'x');
    expect(screen.queryByText('현재 비밀번호가 올바르지 않습니다.')).toBeNull();
  });

  it('서버 AUTH_PASSWORD_SAME_AS_CURRENT·VALIDATION_FAILED는 새 비밀번호 입력란 아래에 표시한다', async () => {
    server.use(
      mswHttp.put('/api/auth/password', () =>
        HttpResponse.json(
          errorBody('VALIDATION_FAILED', '입력값을 확인하세요.', [
            { field: 'newPassword', reason: MESSAGES.password },
          ]),
          { status: 400 },
        ),
      ),
    );
    await openPasswordChange();
    const next = randomPassword();
    await userEvent.type(currentInput(), randomPassword());
    await userEvent.type(newInput(), next);
    await userEvent.type(confirmInput(), next);
    await userEvent.click(submitButton());
    expect(await screen.findByText(MESSAGES.password)).toBeDefined();

    server.use(
      mswHttp.put('/api/auth/password', () =>
        HttpResponse.json(
          errorBody('AUTH_PASSWORD_SAME_AS_CURRENT', '현재 비밀번호와 다른 비밀번호를 입력하세요.'),
          { status: 400 },
        ),
      ),
    );
    await userEvent.type(newInput(), 'z');
    await userEvent.type(confirmInput(), 'z');
    await userEvent.click(submitButton());
    expect(await screen.findByText('현재 비밀번호와 다른 비밀번호를 입력하세요.')).toBeDefined();
  });

  it('성공하면 "비밀번호가 변경되었습니다." 안내 후 SCR-003으로 이동하고 헤더가 전체 모드가 된다', async () => {
    const router = await openPasswordChange();
    const current = randomPassword();
    const next = randomPassword();
    await userEvent.type(currentInput(), current);
    await userEvent.type(newInput(), next);
    await userEvent.type(confirmInput(), next);
    await userEvent.click(submitButton());

    expect(await screen.findByText('비밀번호가 변경되었습니다.')).toBeDefined();
    expect(await screen.findByRole('heading', { name: '공통코드 관리' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/codes');
    expect(screen.getByText('admin 님')).toBeDefined();
  });

  it('서버 오류(500)는 공통 대화상자로 안내하고 입력값을 유지한다', async () => {
    server.use(
      mswHttp.put('/api/auth/password', () =>
        HttpResponse.json(
          { ...errorBody('INTERNAL_ERROR', '처리 중 오류가 발생했습니다.') },
          { status: 500 },
        ),
      ),
    );
    const router = await openPasswordChange();
    const next = randomPassword();
    await userEvent.type(currentInput(), randomPassword());
    await userEvent.type(newInput(), next);
    await userEvent.type(confirmInput(), next);
    await userEvent.click(submitButton());

    expect(await screen.findAllByText('처리 중 오류가 발생했습니다.')).toHaveLength(1);
    expect(router.state.location.pathname).toBe('/password-change');
    expect((newInput() as HTMLInputElement).value).toBe(next);
  });

  it('[로그아웃]을 누르면 로그인 화면으로 이동한다', async () => {
    const router = await openPasswordChange();
    await userEvent.click(screen.getByRole('button', { name: '로그아웃' }));
    expect(await screen.findByRole('heading', { name: '로그인' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/login');
  });

  it('변경 필요 상태에서 /codes를 직접 열면 비밀번호 변경 화면으로 되돌린다', async () => {
    signInMock('admin');
    const router = renderApp('/codes');
    expect(await screen.findByRole('heading', { name: '비밀번호 변경' })).toBeDefined();
    expect(router.state.location.pathname).toBe('/password-change');
  });

  it('로그인부터 변경 완료까지 한 흐름: admin 로그인 → SCR-002 → 변경 → SCR-003', async () => {
    const router = renderApp('/login');
    await userEvent.type(await screen.findByLabelText('아이디'), 'admin');
    await userEvent.type(screen.getByLabelText('비밀번호'), randomPassword());
    await userEvent.click(screen.getByRole('button', { name: '로그인' }));
    await screen.findByRole('heading', { name: '비밀번호 변경' });

    const next = randomPassword();
    await userEvent.type(currentInput(), randomPassword());
    await userEvent.type(newInput(), next);
    await userEvent.type(confirmInput(), next);
    await userEvent.click(submitButton());
    await waitFor(() => expect(router.state.location.pathname).toBe('/codes'));
  });
});
