import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http as mswHttp, HttpResponse } from 'msw';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { addMockGroup, mockDb } from '../mocks/db';
import { server } from '../mocks/server';
import { renderApp, signInMock } from '../test/renderApp';
import { MESSAGES } from '../utils/validation';
import { groupDeleteConfirmText } from './CodeManagementPage';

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
    lastListParams() {
      const list = this.calls('GET', '/api/groups');
      return list[list.length - 1]?.url.searchParams;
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
const selectGroup = (code: string) => userEvent.click(rowOf(code));
const searchButton = () => within(searchForm()).getByRole('button', { name: '조회' });

/** 삭제 상태로 만든다(삭제 그룹 + 함께 삭제된 하위 G). */
function markGroupDeleted(groupCode: string) {
  const deletion = { at: '2026-12-05T10:00:00+09:00', by: 'admin' };
  const group = mockDb.groups.find((g) => g.groupCode === groupCode);
  if (group) group.deletion = deletion;
  for (const d of mockDb.details) {
    if (d.groupCode === groupCode) d.deletion = { ...deletion, type: 'G' };
  }
}

describe('SCR-003 검색·그룹 목록 (REQ-002-1, REQ-006, REQ-007)', () => {
  it('최초 진입 시 조건 없이 조회하고 정렬순서·그룹코드 순으로 표시한다', async () => {
    const fetchSpy = spyFetch();
    await openCodes();

    const params = fetchSpy.lastListParams();
    expect(params?.get('groupCode')).toBeNull();
    expect(params?.get('groupName')).toBeNull();
    expect(params?.get('detailName')).toBeNull();
    expect(params?.get('useYn')).toBeNull();
    expect(params?.get('page')).toBe('1');
    expect(params?.get('size')).toBe('20');

    expect(screen.getByRole('heading', { name: '그룹코드 (총 3건)' })).toBeDefined();
    const rows = screen.getAllByRole('row').slice(1); // 머리글 제외
    expect(rows.map((r) => within(r).getAllByRole('cell')[1]?.textContent)).toEqual([
      'USER_STATUS',
      'ORDER_TYPE',
      'OLD_CODE',
    ]);
    // 열: 순서, 그룹코드, 그룹코드명, 사용, 상세수
    expect(
      within(rowOf('USER_STATUS'))
        .getAllByRole('cell')
        .map((c) => c.textContent),
    ).toEqual(['1', 'USER_STATUS', '사용자상태', 'Y', '3']);
    expect(screen.getByText('그룹코드를 선택하세요.')).toBeDefined();
    // 삭제 코드 관리 팝업은 TASK-016 — 버튼 자리만
    expect(screen.getByRole('button', { name: '삭제 코드 관리' })).toBeDefined();
  });

  it('그룹코드 입력은 즉시 대문자로 표시하고, 조건 조합을 요청 파라미터로 보낸다', async () => {
    const fetchSpy = spyFetch();
    await openCodes();
    const form = within(searchForm());

    await userEvent.type(form.getByLabelText('그룹코드'), 'user');
    expect((form.getByLabelText('그룹코드') as HTMLInputElement).value).toBe('USER');
    await userEvent.type(form.getByLabelText('그룹코드명'), '상태');
    await userEvent.type(form.getByLabelText('상세코드명'), '활성');
    await userEvent.click(form.getByRole('radio', { name: '사용' }));
    await userEvent.click(searchButton());

    await waitFor(() => expect(fetchSpy.lastListParams()?.get('groupCode')).toBe('USER'));
    const params = fetchSpy.lastListParams();
    expect(params?.get('groupName')).toBe('상태');
    expect(params?.get('detailName')).toBe('활성');
    expect(params?.get('useYn')).toBe('Y');
    expect(params?.get('page')).toBe('1');
    expect(await screen.findByRole('heading', { name: '그룹코드 (총 1건)' })).toBeDefined();
  });

  it('사용여부 "미사용"은 useYn=N, "전체"는 파라미터 없음', async () => {
    const fetchSpy = spyFetch();
    await openCodes();
    const form = within(searchForm());

    await userEvent.click(form.getByRole('radio', { name: '미사용' }));
    await userEvent.click(searchButton());
    await waitFor(() => expect(fetchSpy.lastListParams()?.get('useYn')).toBe('N'));
    expect(await screen.findByRole('heading', { name: '그룹코드 (총 1건)' })).toBeDefined();
    expect(screen.getByRole('row', { name: /OLD_CODE/ })).toBeDefined();

    await userEvent.click(form.getByRole('radio', { name: '전체' }));
    await userEvent.click(searchButton());
    await waitFor(() =>
      expect(screen.getByRole('heading', { name: '그룹코드 (총 3건)' })).toBeDefined(),
    );
    expect(fetchSpy.lastListParams()?.get('useYn')).toBeNull();
  });

  it('입력란에서 Enter를 누르면 조회한다(1페이지부터)', async () => {
    const fetchSpy = spyFetch();
    await openCodes();
    await userEvent.type(within(searchForm()).getByLabelText('그룹코드명'), '주문{Enter}');
    await waitFor(() => expect(fetchSpy.lastListParams()?.get('groupName')).toBe('주문'));
    expect(await screen.findByRole('heading', { name: '그룹코드 (총 1건)' })).toBeDefined();
  });

  it('상세코드명으로 검색하면 해당 상세코드가 있는 그룹을 목록에 표시한다(DEC-027)', async () => {
    await openCodes();
    await userEvent.type(within(searchForm()).getByLabelText('상세코드명'), '탈퇴');
    await userEvent.click(searchButton());

    expect(await screen.findByRole('heading', { name: '그룹코드 (총 1건)' })).toBeDefined();
    expect(screen.getByRole('row', { name: /USER_STATUS/ })).toBeDefined();
    expect(screen.queryByRole('row', { name: /ORDER_TYPE/ })).toBeNull();
  });

  it('[초기화]는 조건을 비우고 조건 없이 다시 조회한다', async () => {
    const fetchSpy = spyFetch();
    await openCodes();
    const form = within(searchForm());
    await userEvent.type(form.getByLabelText('그룹코드명'), '주문');
    await userEvent.click(form.getByRole('radio', { name: '사용' }));
    await userEvent.click(searchButton());
    expect(await screen.findByRole('heading', { name: '그룹코드 (총 1건)' })).toBeDefined();

    await userEvent.click(form.getByRole('button', { name: '초기화' }));

    expect(await screen.findByRole('heading', { name: '그룹코드 (총 3건)' })).toBeDefined();
    expect((form.getByLabelText('그룹코드명') as HTMLInputElement).value).toBe('');
    expect(form.getByRole<HTMLInputElement>('radio', { name: '전체' }).checked).toBe(true);
    const params = fetchSpy.lastListParams();
    expect(params?.get('groupName')).toBeNull();
    expect(params?.get('useYn')).toBeNull();
    expect(params?.get('page')).toBe('1');
  });

  it('페이지 크기 변경은 1페이지로 돌아가 size를 보내고, 페이지 이동은 page를 보낸다', async () => {
    for (let i = 1; i <= 25; i++)
      addMockGroup(`G${String(i).padStart(2, '0')}`, `그룹${i}`, 'Y', 10 + i);
    const fetchSpy = spyFetch();
    await openCodes();
    expect(screen.getByRole('heading', { name: '그룹코드 (총 28건)' })).toBeDefined();
    expect(screen.getAllByRole('row')).toHaveLength(1 + 20);

    await userEvent.click(screen.getByRole('button', { name: /next page/i }));
    await waitFor(() => expect(fetchSpy.lastListParams()?.get('page')).toBe('2'));
    await waitFor(() => expect(screen.getAllByRole('row')).toHaveLength(1 + 8));

    await userEvent.click(screen.getByRole('combobox', { name: /페이지당 행 수/ }));
    await userEvent.click(screen.getByRole('option', { name: '10' }));
    await waitFor(() => expect(fetchSpy.lastListParams()?.get('size')).toBe('10'));
    expect(fetchSpy.lastListParams()?.get('page')).toBe('1');
    await waitFor(() => expect(screen.getAllByRole('row')).toHaveLength(1 + 10));
  });

  it('행 클릭으로 선택·강조하고, 조회하면 선택이 해제된다', async () => {
    await openCodes();
    await selectGroup('ORDER_TYPE');
    expect(rowOf('ORDER_TYPE').getAttribute('aria-selected')).toBe('true');
    expect(rowOf('USER_STATUS').getAttribute('aria-selected')).toBe('false');
    expect(
      await screen.findByRole('heading', { name: '상세코드 - ORDER_TYPE 주문유형 (2건)' }),
    ).toBeDefined();
    expect(screen.queryByText('그룹코드를 선택하세요.')).toBeNull();

    await userEvent.click(searchButton());
    await waitFor(() => expect(screen.getByText('그룹코드를 선택하세요.')).toBeDefined());
    expect(rowOf('ORDER_TYPE').getAttribute('aria-selected')).toBe('false');
  });

  it('선택하지 않으면 [수정]·[삭제]를 쓸 수 없다', async () => {
    await openCodes();
    expect(screen.getByRole<HTMLButtonElement>('button', { name: '수정' }).disabled).toBe(true);
    expect(screen.getByRole<HTMLButtonElement>('button', { name: '삭제' }).disabled).toBe(true);
  });

  it('조회가 실패하면 목록 영역에 안내하고 서버 오류 대화상자는 한 번만 연다(RV-006-1)', async () => {
    let requests = 0;
    server.use(
      mswHttp.get('/api/groups', () => {
        requests += 1;
        return HttpResponse.json(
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
        );
      }),
    );
    signInMock('manager');
    renderApp('/codes');

    const message = '처리 중 오류가 발생했습니다. (추적번호: tr-9)';
    expect(await screen.findAllByText(message)).toHaveLength(1);
    expect(screen.getByText(/그룹코드 목록을 불러오지 못했습니다/)).toBeDefined();
    await userEvent.click(screen.getByRole('button', { name: '확인' }));

    // 재시도가 있었다면 첫 재시도(약 1초 뒤)에 같은 대화상자가 다시 열린다.
    await new Promise((resolve) => setTimeout(resolve, 1400));
    expect(requests).toBe(1);
    expect(screen.queryByText(message)).toBeNull();
  });
});

describe('SCR-003-P1 그룹 등록 모달 (REQ-001-1)', () => {
  async function openCreate() {
    await openCodes();
    await userEvent.click(screen.getByRole('button', { name: '등록' }));
    const dialog = await screen.findByRole('dialog', { name: '그룹코드 등록' });
    return {
      dialog,
      code: () => within(dialog).getByRole('textbox', { name: /^그룹코드(\s*\*)?$/ }),
      name: () => within(dialog).getByRole('textbox', { name: /^그룹코드명/ }),
      sort: () => within(dialog).getByRole('textbox', { name: '정렬순서' }),
      save: () => within(dialog).getByRole('button', { name: '저장' }),
    };
  }

  it('기본값: 사용여부 "사용", 정렬순서 0', async () => {
    const m = await openCreate();
    expect(within(m.dialog).getByRole<HTMLInputElement>('radio', { name: '사용' }).checked).toBe(
      true,
    );
    expect((m.sort() as HTMLInputElement).value).toBe('0');
    expect(within(m.dialog).queryByTestId('audit-info')).toBeNull(); // 감사정보는 수정 모드만
  });

  it('코드값은 입력 즉시 대문자로 바뀌고, 입력란을 벗어난 뒤에야 형식 오류를 보인다', async () => {
    const m = await openCreate();
    await userEvent.type(m.code(), 'abc-1');
    expect((m.code() as HTMLInputElement).value).toBe('ABC-1');
    expect(within(m.dialog).queryByText(MESSAGES.code)).toBeNull(); // 아직 벗어나지 않음

    await userEvent.tab();
    expect(await within(m.dialog).findByText(MESSAGES.code)).toBeDefined();

    // 이후 입력마다 갱신
    await userEvent.clear(m.code());
    await userEvent.type(m.code(), 'abc_1');
    await waitFor(() => expect(within(m.dialog).queryByText(MESSAGES.code)).toBeNull());
  });

  it('21자 코드·긴 이름·범위 밖 정렬순서는 오류 문구를 보이고, 제출은 요청하지 않는다', async () => {
    const fetchSpy = spyFetch();
    const m = await openCreate();
    await userEvent.click(m.save()); // 비어 있음: 제출 시 전체 검증
    expect(await within(m.dialog).findAllByText(MESSAGES.required)).toHaveLength(2);

    await userEvent.type(m.code(), 'A'.repeat(21));
    await userEvent.type(m.name(), 'x');
    await userEvent.clear(m.sort());
    await userEvent.type(m.sort(), '10000');
    await userEvent.click(m.save());
    expect(await within(m.dialog).findByText(MESSAGES.code)).toBeDefined();
    expect(within(m.dialog).getByText(MESSAGES.sortOrder)).toBeDefined();
    expect(fetchSpy.calls('POST', '/api/groups')).toHaveLength(0);
  });

  it('신규 저장: 대문자 코드로 요청하고 "등록되었습니다." 후 모달을 닫고 재조회한다', async () => {
    const fetchSpy = spyFetch();
    const m = await openCreate();
    await userEvent.type(m.code(), 'new_grp');
    await userEvent.type(m.name(), '  신규그룹  ');
    await userEvent.click(m.save());

    expect(await screen.findByText('등록되었습니다.')).toBeDefined();
    await waitFor(() => expect(screen.queryByRole('dialog', { name: '그룹코드 등록' })).toBeNull());
    const post = fetchSpy.calls('POST', '/api/groups');
    expect(post).toHaveLength(1);
    expect(post[0]?.body).toEqual({
      groupCode: 'NEW_GRP',
      groupName: '신규그룹',
      description: null,
      useYn: 'Y',
      sortOrder: 0,
      remark: null,
    });
    expect(await screen.findByRole('heading', { name: '그룹코드 (총 4건)' })).toBeDefined();
    expect(screen.getByRole('row', { name: /NEW_GRP/ })).toBeDefined();
    expect(mockDb.groups.find((g) => g.groupCode === 'NEW_GRP')?.createdBy).toBe('manager');
  });

  it('재등록 복원: 서버 message를 대화상자로 안내하고 [확인] 후 재조회한다', async () => {
    const m = await openCreate();
    // 다른 사용자가 USER_STATUS를 삭제해 둔 상태(삭제 그룹 + 함께 삭제된 상세 3건)
    markGroupDeleted('USER_STATUS');
    const original = mockDb.groups.find((g) => g.groupCode === 'USER_STATUS');
    const createdAt = original?.createdAt;
    await userEvent.type(m.code(), 'user_status');
    await userEvent.type(m.name(), '복원된이름');
    await userEvent.click(m.save());

    const notice = await screen.findByRole('dialog', { name: '복원 안내' });
    expect(
      within(notice).getByText(
        '삭제되었던 그룹코드 USER_STATUS를 입력한 내용으로 복원했습니다. 함께 삭제되었던 상세코드 3건도 복원했습니다.',
      ),
    ).toBeDefined();
    expect(screen.queryByText('등록되었습니다.')).toBeNull();
    expect(original?.createdAt).toBe(createdAt); // 등록자·등록일시 유지(DEC-024)
    expect(original?.updatedBy).toBe('manager');
    // 확인 전에는 재조회하지 않았다
    expect(screen.queryByRole('row', { name: /복원된이름/ })).toBeNull();

    await userEvent.click(within(notice).getByRole('button', { name: '확인' }));
    expect(await screen.findByRole('row', { name: /USER_STATUS 복원된이름 Y 3/ })).toBeDefined();
    await waitFor(() => expect(screen.queryByRole('dialog', { name: '복원 안내' })).toBeNull());
  });

  it('409 중복: 코드 입력란 아래에 오류를 표시하고 모달을 유지한다', async () => {
    const m = await openCreate();
    await userEvent.type(m.code(), 'order_type');
    await userEvent.type(m.name(), '중복');
    await userEvent.click(m.save());

    expect(await within(m.dialog).findByText('이미 등록된 그룹코드입니다.')).toBeDefined();
    expect(screen.getByRole('dialog', { name: '그룹코드 등록' })).toBeDefined();
    expect(screen.queryByRole('dialog', { name: '오류' })).toBeNull();

    // 코드를 고치면 서버 오류 문구는 사라진다
    await userEvent.type(m.code(), '2');
    expect(within(m.dialog).queryByText('이미 등록된 그룹코드입니다.')).toBeNull();
  });

  it('400 VALIDATION_FAILED: fieldErrors를 해당 입력란 아래에 표시한다', async () => {
    server.use(
      mswHttp.post('/api/groups', () =>
        HttpResponse.json(
          {
            error: {
              code: 'VALIDATION_FAILED',
              message: '입력값을 확인하세요.',
              fieldErrors: [
                { field: 'groupName', reason: '서버가 판정한 이름 오류' },
                { field: 'remark', reason: '서버가 판정한 비고 오류' },
              ],
              details: null,
              traceId: null,
            },
          },
          { status: 400 },
        ),
      ),
    );
    const m = await openCreate();
    await userEvent.type(m.code(), 'ABC');
    await userEvent.type(m.name(), '이름');
    await userEvent.click(m.save());

    expect(await within(m.dialog).findByText('서버가 판정한 이름 오류')).toBeDefined();
    expect(within(m.dialog).getByText('서버가 판정한 비고 오류')).toBeDefined();
    expect(screen.queryByRole('dialog', { name: '오류' })).toBeNull();
  });

  it('[취소]는 저장하지 않고 닫는다', async () => {
    const fetchSpy = spyFetch();
    const m = await openCreate();
    await userEvent.click(within(m.dialog).getByRole('button', { name: '취소' }));
    await waitFor(() => expect(screen.queryByRole('dialog', { name: '그룹코드 등록' })).toBeNull());
    expect(fetchSpy.calls('POST', '/api/groups')).toHaveLength(0);
  });
});

describe('SCR-003-P1 그룹 수정 모달 (REQ-003-1, REQ-008)', () => {
  async function openEdit(code = 'USER_STATUS') {
    await openCodes();
    await selectGroup(code);
    await userEvent.click(screen.getByRole('button', { name: '수정' }));
    const dialog = await screen.findByRole('dialog', { name: '그룹코드 수정' });
    await within(dialog).findByRole('button', { name: '저장' }); // 최신 조회 완료
    return dialog;
  }

  it('열 때 API-02로 최신 값을 조회하고, 코드값은 읽기 전용이며, 감사정보를 표시한다', async () => {
    const fetchSpy = spyFetch();
    const group = mockDb.groups.find((g) => g.groupCode === 'USER_STATUS');
    if (group) {
      group.createdBy = '#SYSTEM';
      group.updatedBy = 'manager';
      group.updatedAt = '2026-12-10T14:03:00+09:00';
    }
    const dialog = await openEdit();

    expect(fetchSpy.calls('GET', '/api/groups/USER_STATUS')).toHaveLength(1);
    const code = within(dialog).getByRole<HTMLInputElement>('textbox', {
      name: /^그룹코드(\s*\*)?$/,
    });
    expect(code.value).toBe('USER_STATUS');
    expect(code.readOnly).toBe(true);
    expect(
      within(dialog).getByRole<HTMLInputElement>('textbox', { name: /^그룹코드명/ }).value,
    ).toBe('사용자상태');
    expect(within(dialog).getByTestId('audit-info').textContent).toBe(
      '등록 시스템 2026-12-01 09:00:00 / 수정 manager 2026-12-10 14:03:00',
    );
  });

  it('저장하면 PUT(코드값은 경로에만)으로 요청하고 "수정되었습니다." 후 목록·상세 제목이 갱신된다', async () => {
    const fetchSpy = spyFetch();
    const dialog = await openEdit();
    const name = within(dialog).getByRole('textbox', { name: /^그룹코드명/ });
    await userEvent.clear(name);
    await userEvent.type(name, '회원상태');
    await userEvent.click(within(dialog).getByRole('radio', { name: '미사용' }));
    await userEvent.click(within(dialog).getByRole('button', { name: '저장' }));

    expect(await screen.findByText('수정되었습니다.')).toBeDefined();
    const put = fetchSpy.calls('PUT', '/api/groups/USER_STATUS');
    expect(put).toHaveLength(1);
    expect(put[0]?.body).toEqual({
      groupName: '회원상태',
      description: null,
      useYn: 'N',
      sortOrder: 1,
      remark: null,
    });
    expect(await screen.findByRole('row', { name: /USER_STATUS 회원상태 N 3/ })).toBeDefined();
    expect(
      await screen.findByRole('heading', { name: '상세코드 - USER_STATUS 회원상태 (3건)' }),
    ).toBeDefined();
  });

  it('열 때 대상이 이미 삭제되어 있으면(404) 안내 후 목록을 다시 조회한다', async () => {
    await openCodes();
    await selectGroup('USER_STATUS');
    markGroupDeleted('USER_STATUS');
    await userEvent.click(screen.getByRole('button', { name: '수정' }));

    const error = await screen.findByRole('dialog', { name: '오류' });
    expect(within(error).getByText('그룹코드를 찾을 수 없습니다.')).toBeDefined();
    await waitFor(() => expect(screen.queryByRole('dialog', { name: '그룹코드 수정' })).toBeNull());
    await waitFor(() => expect(screen.queryByRole('row', { name: /USER_STATUS/ })).toBeNull());
    expect(screen.getByText('그룹코드를 선택하세요.')).toBeDefined();
  });

  it('저장 시점에 대상이 삭제되어 있으면(404) 안내 후 모달을 닫고 목록을 다시 조회한다', async () => {
    const dialog = await openEdit();
    markGroupDeleted('USER_STATUS');
    await userEvent.click(within(dialog).getByRole('button', { name: '저장' }));

    const error = await screen.findByRole('dialog', { name: '오류' });
    expect(within(error).getByText('그룹코드를 찾을 수 없습니다.')).toBeDefined();
    await waitFor(() => expect(screen.queryByRole('dialog', { name: '그룹코드 수정' })).toBeNull());
    await waitFor(() => expect(screen.queryByRole('row', { name: /USER_STATUS/ })).toBeNull());
  });
});

describe('그룹 삭제 (REQ-004-1)', () => {
  it('확인 문구에 코드·이름·하위 상세 건수를 넣고, 확인하면 서버 message를 표시하고 상세 영역을 비운다', async () => {
    const fetchSpy = spyFetch();
    await openCodes();
    await selectGroup('USER_STATUS');
    await userEvent.click(screen.getByRole('button', { name: '삭제' }));

    const confirm = await screen.findByRole('dialog', { name: '그룹코드 삭제' });
    expect(
      within(confirm).getByText(
        '그룹코드 USER_STATUS(사용자상태)를 삭제하시겠습니까? 하위 상세코드 3건도 함께 삭제됩니다. 삭제된 코드는 [삭제 코드 관리]에서 복원할 수 있습니다.',
      ),
    ).toBeDefined();
    expect(fetchSpy.calls('DELETE', '/api/groups/USER_STATUS')).toHaveLength(0);

    await userEvent.click(within(confirm).getByRole('button', { name: '삭제' }));
    expect(await screen.findByText('삭제되었습니다. (상세코드 3건 함께 삭제)')).toBeDefined();
    expect(fetchSpy.calls('DELETE', '/api/groups/USER_STATUS')).toHaveLength(1);
    expect(await screen.findByRole('heading', { name: '그룹코드 (총 2건)' })).toBeDefined();
    expect(screen.queryByRole('row', { name: /USER_STATUS/ })).toBeNull();
    expect(screen.getByText('그룹코드를 선택하세요.')).toBeDefined();
    // 하위 상세도 연쇄 삭제(G)되었다
    expect(
      mockDb.details.filter((d) => d.groupCode === 'USER_STATUS' && d.deletion?.type === 'G'),
    ).toHaveLength(3);
  });

  it('[취소]하면 삭제하지 않는다', async () => {
    const fetchSpy = spyFetch();
    await openCodes();
    await selectGroup('USER_STATUS');
    await userEvent.click(screen.getByRole('button', { name: '삭제' }));
    const confirm = await screen.findByRole('dialog', { name: '그룹코드 삭제' });
    await userEvent.click(within(confirm).getByRole('button', { name: '취소' }));

    await waitFor(() => expect(screen.queryByRole('dialog', { name: '그룹코드 삭제' })).toBeNull());
    expect(fetchSpy.calls('DELETE', '/api/groups/USER_STATUS')).toHaveLength(0);
    expect(screen.getByRole('heading', { name: '그룹코드 (총 3건)' })).toBeDefined();
  });

  it('선택한 그룹이 삭제 대상이다(하위 상세 2건)', async () => {
    await openCodes();
    await selectGroup('ORDER_TYPE');
    await userEvent.click(screen.getByRole('button', { name: '삭제' }));
    const confirm = await screen.findByRole('dialog', { name: '그룹코드 삭제' });
    await userEvent.click(within(confirm).getByRole('button', { name: '삭제' }));
    expect(await screen.findByText('삭제되었습니다. (상세코드 2건 함께 삭제)')).toBeDefined();
  });

  it('이미 삭제된 그룹을 삭제하면(404) 서버 message를 안내하고 목록을 다시 조회한다', async () => {
    await openCodes();
    await selectGroup('OLD_CODE');
    markGroupDeleted('OLD_CODE');
    await userEvent.click(screen.getByRole('button', { name: '삭제' }));
    const confirm = await screen.findByRole('dialog', { name: '그룹코드 삭제' });
    await userEvent.click(within(confirm).getByRole('button', { name: '삭제' }));

    const error = await screen.findByRole('dialog', { name: '오류' });
    expect(within(error).getByText('그룹코드를 찾을 수 없습니다.')).toBeDefined();
    await waitFor(() => expect(screen.queryByRole('row', { name: /OLD_CODE/ })).toBeNull());
  });

  it('마지막 페이지의 마지막 행을 삭제하면 이전 페이지로 돌아간다', async () => {
    for (let i = 1; i <= 18; i++)
      addMockGroup(`G${String(i).padStart(2, '0')}`, `그룹${i}`, 'Y', 10 + i);
    // 총 21건 → 2페이지에 1건
    await openCodes();
    await userEvent.click(screen.getByRole('button', { name: /next page/i }));
    await waitFor(() => expect(screen.getAllByRole('row')).toHaveLength(2));
    await userEvent.click(screen.getAllByRole('row')[1] as HTMLElement);
    await userEvent.click(screen.getByRole('button', { name: '삭제' }));
    const confirm = await screen.findByRole('dialog', { name: '그룹코드 삭제' });
    await userEvent.click(within(confirm).getByRole('button', { name: '삭제' }));

    await waitFor(() => expect(screen.getAllByRole('row')).toHaveLength(1 + 20));
    expect(screen.getByRole('heading', { name: '그룹코드 (총 20건)' })).toBeDefined();
  });
});

describe('삭제 확인 문구', () => {
  const base = {
    groupCode: 'A',
    groupName: '가',
    description: null,
    useYn: 'Y' as const,
    sortOrder: 0,
    remark: null,
    createdBy: 'a',
    createdAt: '',
    updatedBy: 'a',
    updatedAt: '',
  };
  it('하위 상세가 없으면 하위 삭제 안내 문장을 생략한다', () => {
    expect(groupDeleteConfirmText({ ...base, detailCount: 0 })).toBe(
      '그룹코드 A(가)를 삭제하시겠습니까? 삭제된 코드는 [삭제 코드 관리]에서 복원할 수 있습니다.',
    );
  });
});
