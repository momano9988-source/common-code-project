import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http as mswHttp, HttpResponse } from 'msw';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { matchesDetailName } from '../features/codes/DetailTable';
import { addMockDetail, mockDb } from '../mocks/db';
import { server } from '../mocks/server';
import { renderApp, signInMock } from '../test/renderApp';
import { MESSAGES } from '../utils/validation';
import { detailDeleteConfirmText } from './CodeManagementPage';

afterEach(() => vi.restoreAllMocks());

/** 화면이 보낸 API 호출을 기록한다(MSW 앞단의 fetch를 감시). */
function spyFetch() {
  const spy = vi.spyOn(globalThis, 'fetch');
  return {
    calls(method: string, pathname: string) {
      return spy.mock.calls
        .map(([input, init]) => ({
          url: new URL(String(input), 'http://localhost'),
          method: init?.method ?? 'GET',
          body: typeof init?.body === 'string' ? (JSON.parse(init.body) as unknown) : undefined,
        }))
        .filter((c) => c.method === method && c.url.pathname === pathname);
    },
  };
}

async function openCodes() {
  signInMock('manager');
  const router = renderApp('/codes');
  await screen.findByRole('row', { name: /USER_STATUS/ }, { timeout: 5000 }); // 첫 렌더는 느릴 수 있다
  return router;
}

const searchForm = () => screen.getByRole('search', { name: '검색 조건' });
const rowOf = (code: string) => screen.getByRole('row', { name: new RegExp(code) });
const detailTable = () => screen.findByRole('table', { name: '상세코드 목록' });
const detailRow = (code: string) =>
  within(screen.getByRole('table', { name: '상세코드 목록' })).getByRole('row', {
    name: new RegExp(`^\\d+ ${code} `),
  });
const registerButton = () =>
  screen.getByRole<HTMLButtonElement>('button', { name: '상세코드 등록' });

async function openGroup(code: string) {
  await openCodes();
  await userEvent.click(rowOf(code));
  await detailTable();
}

function markGroupDeleted(groupCode: string) {
  const deletion = { at: '2026-12-05T10:00:00+09:00', by: 'admin' };
  const group = mockDb.groups.find((g) => g.groupCode === groupCode);
  if (group) group.deletion = deletion;
  for (const d of mockDb.details) {
    if (d.groupCode === groupCode) d.deletion = { ...deletion, type: 'G' };
  }
}

function markDetailDeleted(detailCode: string) {
  const detail = mockDb.details.find((d) => d.detailCode === detailCode);
  if (detail) detail.deletion = { at: '2026-12-05T10:00:00+09:00', by: 'admin', type: 'S' };
}

/** 공통 오류 대화상자의 메시지를 확인하고 닫는다(열려 있는 동안 뒤 화면은 접근성 트리에서 숨겨진다). */
async function closeError(message: string) {
  const error = await screen.findByRole('dialog', { name: '오류' });
  expect(within(error).getByText(message)).toBeDefined();
  await userEvent.click(within(error).getByRole('button', { name: '확인' }));
  await waitFor(() => expect(screen.queryByRole('dialog', { name: '오류' })).toBeNull());
}

function errorBody(code: string, message: string, fieldErrors: unknown = null) {
  return { error: { code, message, fieldErrors, details: null, traceId: null } };
}

describe('상세코드 목록 (REQ-002-2, REQ-006)', () => {
  it('그룹을 선택하면 상세 전체를 정렬순서·상세코드 순으로 표시하고 헤더에 건수를 보인다', async () => {
    const fetchSpy = spyFetch();
    await openCodes();
    expect(screen.queryByRole('table', { name: '상세코드 목록' })).toBeNull();
    expect(screen.getByText('그룹코드를 선택하세요.')).toBeDefined();

    await userEvent.click(rowOf('USER_STATUS'));

    expect(
      await screen.findByRole('heading', { name: '상세코드 - USER_STATUS 사용자상태 (3건)' }),
    ).toBeDefined();
    expect(fetchSpy.calls('GET', '/api/groups/USER_STATUS/details')).toHaveLength(1);
    const table = await detailTable();
    const rows = within(table).getAllByRole('row').slice(1);
    expect(rows.map((r) => within(r).getAllByRole('cell')[1]?.textContent)).toEqual([
      'ACTIVE',
      'LOCKED',
      'LEFT',
    ]);
    // 열: 순서, 상세코드, 상세코드명, 사용, 수정자, 수정일시, 관리([수정][삭제])
    expect(
      within(detailRow('ACTIVE'))
        .getAllByRole('cell')
        .map((c) => c.textContent),
    ).toEqual(['1', 'ACTIVE', '활성', 'Y', 'admin', '2026-12-01 09:00:00', '수정삭제']);
    // 미사용·사용 모두 표시
    expect(within(detailRow('LEFT')).getAllByRole('cell')[3]?.textContent).toBe('N');
    expect(screen.queryByText('그룹코드를 선택하세요.')).toBeNull();
  });

  it('같은 정렬순서는 상세코드 순이고, #SYSTEM 수정자는 "시스템"으로 표시한다', async () => {
    addMockDetail('ORDER_TYPE', 'ZZZ', '마지막', 'Y', 2);
    addMockDetail('ORDER_TYPE', 'AAA', '동순위', 'Y', 2);
    const system = mockDb.details.find((d) => d.detailCode === 'NORMAL');
    if (system) system.updatedBy = '#SYSTEM';
    await openGroup('ORDER_TYPE');

    const rows = within(await detailTable())
      .getAllByRole('row')
      .slice(1);
    expect(rows.map((r) => within(r).getAllByRole('cell')[1]?.textContent)).toEqual([
      'NORMAL',
      'AAA',
      'RETURN',
      'ZZZ',
    ]);
    expect(within(detailRow('NORMAL')).getAllByRole('cell')[4]?.textContent).toBe('시스템');
  });

  it('미사용(N) 행은 흐린 글씨로 구분한다', async () => {
    await openGroup('USER_STATUS');
    const left = within(detailRow('LEFT')).getAllByRole('cell')[1] as HTMLElement;
    const active = within(detailRow('ACTIVE')).getAllByRole('cell')[1] as HTMLElement;
    expect(getComputedStyle(left).color).not.toBe(getComputedStyle(active).color);
  });

  it('다른 그룹을 선택하면 그 그룹의 상세로 바뀌고, 상세가 없으면 안내 행을 보인다', async () => {
    await openGroup('USER_STATUS');
    await userEvent.click(rowOf('OLD_CODE'));

    expect(
      await screen.findByRole('heading', { name: '상세코드 - OLD_CODE 구코드 (0건)' }),
    ).toBeDefined();
    expect(screen.getByText('등록된 상세코드가 없습니다.')).toBeDefined();
  });

  it('조회([조회])하면 선택이 풀려 상세 영역이 비워진다', async () => {
    await openGroup('USER_STATUS');
    await userEvent.click(within(searchForm()).getByRole('button', { name: '조회' }));

    await waitFor(() => expect(screen.getByText('그룹코드를 선택하세요.')).toBeDefined());
    expect(screen.queryByRole('table', { name: '상세코드 목록' })).toBeNull();
  });

  it('상세 조회에서 그룹이 이미 삭제되었으면(404) 안내 후 선택을 풀고 그룹 목록을 다시 조회한다', async () => {
    await openCodes();
    markGroupDeleted('OLD_CODE');
    await userEvent.click(rowOf('OLD_CODE'));

    await closeError('그룹코드를 찾을 수 없습니다.');
    await waitFor(() => expect(screen.queryByRole('row', { name: /OLD_CODE/ })).toBeNull());
    expect(screen.getByText('그룹코드를 선택하세요.')).toBeDefined();
  });

  it('상세 조회가 500이면 공통 안내 1건만 표시하고 재시도하지 않는다', async () => {
    let calls = 0;
    server.use(
      mswHttp.get('/api/groups/:groupCode/details', () => {
        calls += 1;
        return HttpResponse.json(errorBody('INTERNAL_ERROR', '처리 중 오류가 발생했습니다.'), {
          status: 500,
        });
      }),
    );
    await openCodes();
    await userEvent.click(rowOf('USER_STATUS'));

    expect(await screen.findAllByText('처리 중 오류가 발생했습니다.')).toHaveLength(1);
    expect(
      screen.getByText('상세코드 목록을 불러오지 못했습니다. 그룹코드를 다시 선택하세요.'),
    ).toBeDefined();
    await new Promise((resolve) => setTimeout(resolve, 1500));
    expect(calls).toBe(1);
    expect(screen.getAllByText('처리 중 오류가 발생했습니다.')).toHaveLength(1);
  });
});

describe('상세코드명 일치 행 강조 (AQ-21)', () => {
  it('matchesDetailName: 부분 일치·대소문자 무시, 조건이 비면 일치하지 않는다', () => {
    expect(matchesDetailName('Alpha Beta', 'ALP')).toBe(true);
    expect(matchesDetailName('Alpha Beta', 'a b')).toBe(true);
    expect(matchesDetailName('Alpha Beta', 'beta')).toBe(true);
    expect(matchesDetailName('Alpha Beta', 'gamma')).toBe(false);
    expect(matchesDetailName('Alpha', '')).toBe(false);
    expect(matchesDetailName('Alpha', '   ')).toBe(false);
    expect(matchesDetailName('활성', '활')).toBe(true);
  });

  it('마지막 [조회]의 상세코드명과 부분 일치(대소문자 무시)하는 행만 강조하고 전체 목록은 그대로 보인다', async () => {
    addMockDetail('USER_STATUS', 'ENG', 'Alpha Beta', 'Y', 4);
    await openCodes();
    await userEvent.type(within(searchForm()).getByLabelText('상세코드명'), 'ALPHA');
    await userEvent.click(within(searchForm()).getByRole('button', { name: '조회' }));
    await waitFor(() => expect(screen.getAllByRole('row')).toHaveLength(2)); // 일치 그룹 1건
    await userEvent.click(rowOf('USER_STATUS'));
    await detailTable();

    expect(detailRow('ENG').getAttribute('data-highlighted')).toBe('true');
    for (const code of ['ACTIVE', 'LOCKED', 'LEFT']) {
      expect(detailRow(code).getAttribute('data-highlighted')).toBeNull();
    }
    expect(within(await detailTable()).getAllByRole('row')).toHaveLength(1 + 4);
  });

  it('여러 행이 일치하면 모두 강조한다', async () => {
    await openCodes();
    await userEvent.type(within(searchForm()).getByLabelText('상세코드명'), '활');
    await userEvent.click(within(searchForm()).getByRole('button', { name: '조회' }));
    await waitFor(() => expect(screen.getAllByRole('row')).toHaveLength(2));
    await userEvent.click(rowOf('USER_STATUS'));
    await detailTable();

    expect(detailRow('ACTIVE').getAttribute('data-highlighted')).toBe('true');
    expect(detailRow('LOCKED').getAttribute('data-highlighted')).toBeNull();
  });

  it('상세코드명 조건이 없으면 강조하지 않는다', async () => {
    await openGroup('USER_STATUS');

    const rows = within(await detailTable())
      .getAllByRole('row')
      .slice(1);
    expect(rows.every((r) => r.getAttribute('data-highlighted') === null)).toBe(true);
  });

  it('입력만 하고 [조회]하지 않은 조건은 강조에 쓰지 않는다(마지막 [조회] 기준)', async () => {
    await openGroup('USER_STATUS');
    await userEvent.type(within(searchForm()).getByLabelText('상세코드명'), '활성');

    expect(detailRow('ACTIVE').getAttribute('data-highlighted')).toBeNull();
  });
});

describe('상세 [등록] 버튼 활성 조건', () => {
  it('그룹을 선택하기 전에는 비활성, 선택하면 활성', async () => {
    await openCodes();
    expect(registerButton().disabled).toBe(true);

    await userEvent.click(rowOf('USER_STATUS'));
    await detailTable();
    expect(registerButton().disabled).toBe(false);
  });
});

describe('SCR-003-P2 상세코드 등록 모달 (REQ-001-2, REQ-008)', () => {
  async function openCreate(group = 'USER_STATUS') {
    await openGroup(group);
    await userEvent.click(registerButton());
    const dialog = await screen.findByRole('dialog', { name: '상세코드 등록' });
    return {
      dialog,
      code: () => within(dialog).getByRole('textbox', { name: /^상세코드(\s*\*)?$/ }),
      name: () => within(dialog).getByRole('textbox', { name: /^상세코드명/ }),
      sort: () => within(dialog).getByRole('textbox', { name: '정렬순서' }),
      save: () => within(dialog).getByRole('button', { name: '저장' }),
    };
  }

  it('상단에 소속 그룹을 읽기 전용으로 보이고, 사용여부 기본 "사용"·정렬순서 기본 0', async () => {
    const m = await openCreate();

    expect(within(m.dialog).getByText('그룹코드: USER_STATUS (사용자상태)')).toBeDefined();
    expect(within(m.dialog).getByRole<HTMLInputElement>('radio', { name: '사용' }).checked).toBe(
      true,
    );
    expect((m.sort() as HTMLInputElement).value).toBe('0');
    expect(within(m.dialog).queryByTestId('audit-info')).toBeNull();
  });

  it('상세코드는 입력 즉시 대문자로 표시하고, 형식 위반·필수는 이탈 후 입력란 아래에 안내한다', async () => {
    const m = await openCreate();
    await userEvent.type(m.code(), 'ab-1');
    expect((m.code() as HTMLInputElement).value).toBe('AB-1');
    expect(within(m.dialog).queryByText(MESSAGES.code)).toBeNull(); // 이탈 전에는 표시하지 않음

    await userEvent.tab();
    expect(await within(m.dialog).findByText(MESSAGES.code)).toBeDefined();

    await userEvent.click(m.save());
    expect(await within(m.dialog).findByText(MESSAGES.required)).toBeDefined(); // 상세코드명 필수
  });

  it('검증을 통과하지 못하면 요청하지 않는다', async () => {
    const fetchSpy = spyFetch();
    const m = await openCreate();
    await userEvent.click(m.save());

    expect(within(m.dialog).getAllByText(MESSAGES.required).length).toBeGreaterThan(0);
    expect(fetchSpy.calls('POST', '/api/groups/USER_STATUS/details')).toHaveLength(0);
  });

  it('신규 저장: POST로 요청하고 "등록되었습니다." 후 모달을 닫고 상세·그룹 상세수를 갱신한다', async () => {
    const fetchSpy = spyFetch();
    const m = await openCreate();
    await userEvent.type(m.code(), 'blocked');
    await userEvent.type(m.name(), '차단');
    await userEvent.click(m.save());

    expect(await screen.findByText('등록되었습니다.')).toBeDefined();
    const post = fetchSpy.calls('POST', '/api/groups/USER_STATUS/details');
    expect(post).toHaveLength(1);
    expect(post[0]?.body).toEqual({
      detailCode: 'BLOCKED',
      detailName: '차단',
      description: null,
      useYn: 'Y',
      sortOrder: 0,
      remark: null,
    });
    await waitFor(() => expect(screen.queryByRole('dialog', { name: '상세코드 등록' })).toBeNull());
    expect(
      await screen.findByRole('heading', { name: '상세코드 - USER_STATUS 사용자상태 (4건)' }),
    ).toBeDefined();
    expect(detailRow('BLOCKED')).toBeDefined();
    // 그룹 목록의 상세수도 갱신
    expect(await screen.findByRole('row', { name: /USER_STATUS 사용자상태 Y 4/ })).toBeDefined();
  });

  it('중복(409)은 상세코드 입력란 아래에 표시하고 모달을 유지한다', async () => {
    const m = await openCreate();
    await userEvent.type(m.code(), 'active');
    await userEvent.type(m.name(), '중복');
    await userEvent.click(m.save());

    expect(
      await within(m.dialog).findByText('이 그룹에 이미 등록된 상세코드입니다.'),
    ).toBeDefined();
    expect(screen.queryByRole('dialog', { name: '오류' })).toBeNull();

    // 고치기 시작하면 서버 오류 표시를 지운다
    await userEvent.type(m.code(), 'X');
    expect(within(m.dialog).queryByText('이 그룹에 이미 등록된 상세코드입니다.')).toBeNull();
  });

  it('VALIDATION_FAILED는 해당 입력란 아래에 표시한다', async () => {
    server.use(
      mswHttp.post('/api/groups/:groupCode/details', () =>
        HttpResponse.json(
          errorBody('VALIDATION_FAILED', '입력값을 확인하세요.', [
            { field: 'detailName', reason: '서버가 거부한 이름입니다.' },
          ]),
          { status: 400 },
        ),
      ),
    );
    const m = await openCreate();
    await userEvent.type(m.code(), 'ok');
    await userEvent.type(m.name(), '이름');
    await userEvent.click(m.save());

    expect(await within(m.dialog).findByText('서버가 거부한 이름입니다.')).toBeDefined();
  });

  it('삭제되었던 상세코드를 다시 등록하면 서버 message를 대화상자로 안내하고 [확인] 후 재조회한다', async () => {
    markDetailDeleted('LEFT');
    const m = await openCreate();
    await userEvent.type(m.code(), 'left');
    await userEvent.type(m.name(), '복귀');
    await userEvent.click(m.save());

    const notice = await screen.findByRole('dialog', { name: '복원 안내' });
    expect(
      within(notice).getByText('삭제되었던 상세코드 LEFT를 입력한 내용으로 복원했습니다.'),
    ).toBeDefined();
    expect(screen.queryByText('등록되었습니다.')).toBeNull();
    expect(screen.queryByRole('dialog', { name: '상세코드 등록' })).toBeNull();

    await userEvent.click(within(notice).getByRole('button', { name: '확인' }));
    await waitFor(() => expect(screen.queryByRole('dialog', { name: '복원 안내' })).toBeNull());
    expect(await screen.findByRole('row', { name: /LEFT 복귀/ })).toBeDefined();
    expect(
      await screen.findByRole('heading', { name: '상세코드 - USER_STATUS 사용자상태 (3건)' }),
    ).toBeDefined();
  });

  it('저장 시점에 그룹이 삭제되어 있으면(404) 안내 후 모달을 닫고 선택을 풀고 목록을 다시 조회한다', async () => {
    const m = await openCreate();
    await userEvent.type(m.code(), 'late');
    await userEvent.type(m.name(), '늦음');
    markGroupDeleted('USER_STATUS');
    await userEvent.click(m.save());

    await closeError('그룹코드를 찾을 수 없습니다.');
    await waitFor(() => expect(screen.queryByRole('dialog', { name: '상세코드 등록' })).toBeNull());
    await waitFor(() => expect(screen.queryByRole('row', { name: /USER_STATUS/ })).toBeNull());
    expect(screen.getByText('그룹코드를 선택하세요.')).toBeDefined();
  });
});

describe('SCR-003-P2 상세코드 수정 모달 (REQ-003-2, REQ-008)', () => {
  async function openEdit(code = 'ACTIVE', group = 'USER_STATUS') {
    await openGroup(group);
    await userEvent.click(screen.getByRole('button', { name: `${code} 수정` }));
    const dialog = await screen.findByRole('dialog', { name: '상세코드 수정' });
    await within(dialog).findByRole('textbox', { name: /^상세코드명/ });
    return dialog;
  }

  it('열 때 API-07로 최신 값을 조회해 채우고, 코드는 읽기 전용이며 감사정보를 보인다', async () => {
    const fetchSpy = spyFetch();
    const dialog = await openEdit();

    expect(fetchSpy.calls('GET', '/api/groups/USER_STATUS/details/ACTIVE')).toHaveLength(1);
    expect(within(dialog).getByText('그룹코드: USER_STATUS (사용자상태)')).toBeDefined();
    const code = within(dialog).getByRole<HTMLInputElement>('textbox', {
      name: /^상세코드(\s*\*)?$/,
    });
    expect(code.value).toBe('ACTIVE');
    expect(code.readOnly).toBe(true);
    expect(
      within(dialog).getByRole<HTMLInputElement>('textbox', { name: /^상세코드명/ }).value,
    ).toBe('활성');
    expect(within(dialog).getByTestId('audit-info').textContent).toBe(
      '등록 admin 2026-12-01 09:00:00 / 수정 admin 2026-12-01 09:00:00',
    );
  });

  it('저장하면 PUT(코드값은 경로에만)으로 요청하고 "수정되었습니다." 후 목록을 갱신한다', async () => {
    const fetchSpy = spyFetch();
    const dialog = await openEdit();
    const name = within(dialog).getByRole('textbox', { name: /^상세코드명/ });
    await userEvent.clear(name);
    await userEvent.type(name, '활동중');
    await userEvent.click(within(dialog).getByRole('radio', { name: '미사용' }));
    await userEvent.click(within(dialog).getByRole('button', { name: '저장' }));

    expect(await screen.findByText('수정되었습니다.')).toBeDefined();
    const put = fetchSpy.calls('PUT', '/api/groups/USER_STATUS/details/ACTIVE');
    expect(put).toHaveLength(1);
    expect(put[0]?.body).toEqual({
      detailName: '활동중',
      description: null,
      useYn: 'N',
      sortOrder: 1,
      remark: null,
    });
    await waitFor(() => expect(screen.queryByRole('dialog', { name: '상세코드 수정' })).toBeNull());
    const row = await screen.findByRole('row', { name: /ACTIVE 활동중 N manager/ });
    expect(within(row).getAllByRole('cell')[3]?.textContent).toBe('N');
  });

  it('열 때 상세가 이미 삭제되어 있으면(404) 안내 후 모달을 닫고 목록을 다시 조회한다', async () => {
    await openGroup('USER_STATUS');
    markDetailDeleted('LOCKED');
    await userEvent.click(screen.getByRole('button', { name: 'LOCKED 수정' }));

    await closeError('상세코드를 찾을 수 없습니다.');
    await waitFor(() => expect(screen.queryByRole('dialog', { name: '상세코드 수정' })).toBeNull());
    await waitFor(() => expect(screen.queryByRole('row', { name: /LOCKED/ })).toBeNull());
    // 그룹은 그대로 선택되어 있다
    expect(
      await screen.findByRole('heading', { name: '상세코드 - USER_STATUS 사용자상태 (2건)' }),
    ).toBeDefined();
  });

  it('저장 시점에 상세가 삭제되어 있으면(404) 안내 후 모달을 닫고 목록을 다시 조회한다', async () => {
    const dialog = await openEdit('LOCKED');
    markDetailDeleted('LOCKED');
    await userEvent.click(within(dialog).getByRole('button', { name: '저장' }));

    await closeError('상세코드를 찾을 수 없습니다.');
    await waitFor(() => expect(screen.queryByRole('dialog', { name: '상세코드 수정' })).toBeNull());
    await waitFor(() => expect(screen.queryByRole('row', { name: /LOCKED/ })).toBeNull());
    expect(
      await screen.findByRole('heading', { name: '상세코드 - USER_STATUS 사용자상태 (2건)' }),
    ).toBeDefined();
  });

  it('저장 시점에 그룹이 삭제되어 있으면(GROUP_NOT_FOUND) 선택을 풀고 그룹 목록을 다시 조회한다', async () => {
    const dialog = await openEdit();
    markGroupDeleted('USER_STATUS');
    await userEvent.click(within(dialog).getByRole('button', { name: '저장' }));

    await closeError('그룹코드를 찾을 수 없습니다.');
    await waitFor(() => expect(screen.queryByRole('row', { name: /USER_STATUS/ })).toBeNull());
    expect(screen.getByText('그룹코드를 선택하세요.')).toBeDefined();
  });
});

describe('상세코드 삭제 (REQ-004-2)', () => {
  it('detailDeleteConfirmText: 코드·이름이 들어간 확인 문구', () => {
    const detail = {
      groupCode: 'USER_STATUS',
      detailCode: 'ACTIVE',
      detailName: '활성',
      description: null,
      useYn: 'Y' as const,
      sortOrder: 1,
      remark: null,
      createdBy: 'a',
      createdAt: '',
      updatedBy: 'a',
      updatedAt: '',
    };
    expect(detailDeleteConfirmText(detail)).toBe(
      '상세코드 ACTIVE(활성)를 삭제하시겠습니까? 삭제된 코드는 [삭제 코드 관리]에서 복원할 수 있습니다.',
    );
  });

  it('확인 후 DELETE하고 서버 message를 표시한 뒤 상세·그룹 상세수를 다시 조회한다', async () => {
    const fetchSpy = spyFetch();
    await openGroup('USER_STATUS');
    await userEvent.click(screen.getByRole('button', { name: 'ACTIVE 삭제' }));

    const confirm = await screen.findByRole('dialog', { name: '상세코드 삭제' });
    expect(
      within(confirm).getByText(
        '상세코드 ACTIVE(활성)를 삭제하시겠습니까? 삭제된 코드는 [삭제 코드 관리]에서 복원할 수 있습니다.',
      ),
    ).toBeDefined();
    expect(fetchSpy.calls('DELETE', '/api/groups/USER_STATUS/details/ACTIVE')).toHaveLength(0);

    await userEvent.click(within(confirm).getByRole('button', { name: '삭제' }));

    expect(await screen.findByText('삭제되었습니다.')).toBeDefined();
    expect(fetchSpy.calls('DELETE', '/api/groups/USER_STATUS/details/ACTIVE')).toHaveLength(1);
    expect(
      await screen.findByRole('heading', { name: '상세코드 - USER_STATUS 사용자상태 (2건)' }),
    ).toBeDefined();
    expect(
      within(screen.getByRole('table', { name: '상세코드 목록' })).queryByRole('row', {
        name: /ACTIVE/,
      }),
    ).toBeNull();
    expect(await screen.findByRole('row', { name: /USER_STATUS 사용자상태 Y 2/ })).toBeDefined();
    // 개별 삭제(S)로 기록되었다
    expect(mockDb.details.find((d) => d.detailCode === 'ACTIVE')?.deletion?.type).toBe('S');
  });

  it('[취소]하면 삭제하지 않는다', async () => {
    const fetchSpy = spyFetch();
    await openGroup('USER_STATUS');
    await userEvent.click(screen.getByRole('button', { name: 'ACTIVE 삭제' }));
    const confirm = await screen.findByRole('dialog', { name: '상세코드 삭제' });
    await userEvent.click(within(confirm).getByRole('button', { name: '취소' }));

    await waitFor(() => expect(screen.queryByRole('dialog', { name: '상세코드 삭제' })).toBeNull());
    expect(fetchSpy.calls('DELETE', '/api/groups/USER_STATUS/details/ACTIVE')).toHaveLength(0);
    expect(
      await screen.findByRole('heading', { name: '상세코드 - USER_STATUS 사용자상태 (3건)' }),
    ).toBeDefined();
  });

  it('이미 삭제된 상세(404)는 서버 message를 안내하고 목록을 다시 조회한다', async () => {
    await openGroup('USER_STATUS');
    await userEvent.click(screen.getByRole('button', { name: 'LEFT 삭제' }));
    const confirm = await screen.findByRole('dialog', { name: '상세코드 삭제' });
    markDetailDeleted('LEFT');
    await userEvent.click(within(confirm).getByRole('button', { name: '삭제' }));

    await closeError('상세코드를 찾을 수 없습니다.');
    await waitFor(() => expect(screen.queryByRole('row', { name: /LEFT/ })).toBeNull());
  });
});
