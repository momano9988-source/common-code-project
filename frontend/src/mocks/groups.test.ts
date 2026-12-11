import { beforeEach, describe, expect, it } from 'vitest';
import { ApiError, http } from '../api/client';
import { getMe } from '../api/auth';
import { createGroup, deleteGroup, getGroup, listGroups, updateGroup } from '../api/groups';
import { addMockDetail, addMockGroup, mockDb } from './db';
import { signInMock } from '../test/renderApp';
import { MESSAGES } from '../utils/validation';

// 목 핸들러가 API_SPEC 3절(API-01~05)을 그대로 재현하는지 확인한다.

beforeEach(async () => {
  signInMock('manager');
  await getMe(); // CSRF 쿠키 발급(1.5-1)
});

async function failure(promise: Promise<unknown>): Promise<ApiError> {
  try {
    await promise;
  } catch (error) {
    if (error instanceof ApiError) return error;
    throw error;
  }
  throw new Error('오류가 발생해야 한다');
}

const valid = { groupName: '이름', useYn: 'Y' as const };

describe('API-01 그룹 목록', () => {
  it('정렬순서 → 그룹코드 순, detailCount, 페이지 객체', async () => {
    addMockGroup('AAA', '동순위', 'Y', 1);
    const page = await listGroups({});
    expect(page.items.map((g) => g.groupCode)).toEqual([
      'AAA',
      'USER_STATUS',
      'ORDER_TYPE',
      'OLD_CODE',
    ]);
    expect(page.items.find((g) => g.groupCode === 'USER_STATUS')?.detailCount).toBe(3);
    expect(page).toMatchObject({ page: 1, size: 20, totalElements: 4, totalPages: 1 });
  });

  it('부분 일치: 코드값은 대문자 변환 후, 이름은 대소문자 무시', async () => {
    addMockGroup('X_ENG', 'Mixed Case');
    expect((await listGroups({ groupCode: 'user' })).items.map((g) => g.groupCode)).toEqual([
      'USER_STATUS',
    ]);
    expect((await listGroups({ groupName: 'mixed' })).items.map((g) => g.groupCode)).toEqual([
      'X_ENG',
    ]);
  });

  it('%·_는 와일드카드가 아니라 문자 그대로 검색한다', async () => {
    addMockGroup('ABC', '퍼센트%');
    expect((await listGroups({ groupCode: '_' })).items.map((g) => g.groupCode)).not.toContain(
      'ABC',
    );
    expect((await listGroups({ groupName: '%' })).items.map((g) => g.groupCode)).toEqual(['ABC']);
  });

  it('상세코드명 조건: 삭제되지 않은 일치 상세가 있는 그룹만(DEC-027)', async () => {
    const detail = mockDb.details.find((d) => d.detailCode === 'ACTIVE');
    if (detail) detail.deletion = { at: 'x', by: 'y', type: 'S' };
    expect((await listGroups({ detailName: '활성' })).items).toHaveLength(0);
    expect((await listGroups({ detailName: '잠' })).items.map((g) => g.groupCode)).toEqual([
      'USER_STATUS',
    ]);
    // 미사용 상세도 대상(사용여부 조건은 그룹에만 적용, AQ-14)
    expect((await listGroups({ detailName: '탈퇴' })).items).toHaveLength(1);
  });

  it('useYn은 그룹 사용여부에만 적용하고, 조건은 AND', async () => {
    expect((await listGroups({ useYn: 'N' })).items.map((g) => g.groupCode)).toEqual(['OLD_CODE']);
    expect((await listGroups({ useYn: 'N', groupName: '주문' })).items).toHaveLength(0);
  });

  it('삭제된 그룹은 반환하지 않는다', async () => {
    await deleteGroup('ORDER_TYPE');
    expect((await listGroups({})).items.map((g) => g.groupCode)).not.toContain('ORDER_TYPE');
  });

  it('페이징: 마지막 페이지 너머는 빈 목록, 0건이면 totalPages 0', async () => {
    for (let i = 1; i <= 12; i++) addMockGroup(`G${i}`, `g${i}`, 'Y', 10 + i);
    const second = await listGroups({ page: 2, size: 10 });
    expect(second).toMatchObject({ page: 2, size: 10, totalElements: 15, totalPages: 2 });
    expect(second.items).toHaveLength(5);
    expect((await listGroups({ page: 9, size: 10 })).items).toEqual([]);
    expect((await listGroups({ groupCode: 'ZZZ' })).totalPages).toBe(0);
  });

  it('page < 1, 허용값 외 size, 숫자가 아닌 값은 400 VALIDATION_FAILED(허용되지 않은 값입니다.)', async () => {
    for (const [query, field] of [
      ['page=0', 'page'],
      ['page=abc', 'page'],
      ['size=15', 'size'],
      ['size=abc', 'size'],
    ] as const) {
      const error = await failure(http.get(`/groups?${query}`));
      expect(error.status).toBe(400);
      expect(error.code).toBe('VALIDATION_FAILED');
      expect(error.fieldErrors).toEqual([{ field, reason: MESSAGES.page }]);
    }
    const error = await failure(http.get('/groups?useYn=X'));
    expect(error.fieldErrors).toEqual([{ field: 'useYn', reason: MESSAGES.useYn }]);
  });

  it('비로그인은 401 AUTH_UNAUTHENTICATED', async () => {
    mockDb.sessionLoginId = null;
    expect((await failure(listGroups({}))).code).toBe('AUTH_UNAUTHENTICATED');
  });
});

describe('API-02 단건', () => {
  it('대문자 변환 후 조회, 없으면 404 GROUP_NOT_FOUND', async () => {
    expect((await getGroup('user_status')).groupCode).toBe('USER_STATUS');
    const error = await failure(getGroup('NOPE'));
    expect(error).toMatchObject({ status: 404, code: 'GROUP_NOT_FOUND' });
    expect(error.message).toBe('그룹코드를 찾을 수 없습니다.');
  });
});

describe('API-03 등록', () => {
  it('신규: 코드 대문자·이름 trim·빈 설명은 null·정렬순서 생략 시 0, message "등록되었습니다."', async () => {
    const response = await createGroup({
      groupCode: ' new_1 ',
      groupName: ' 신규 ',
      description: '  ',
      useYn: 'N',
    });
    expect(response.message).toBe('등록되었습니다.');
    expect(response.data).toMatchObject({ restored: false, restoredDetailCount: 0 });
    expect(response.data.group).toMatchObject({
      groupCode: 'NEW_1',
      groupName: '신규',
      description: null,
      useYn: 'N',
      sortOrder: 0,
      detailCount: 0,
      createdBy: 'manager',
      updatedBy: 'manager',
    });
  });

  it('사용 중인 같은 코드는 409 GROUP_CODE_DUPLICATE', async () => {
    const error = await failure(createGroup({ groupCode: 'user_status', ...valid }));
    expect(error).toMatchObject({ status: 409, code: 'GROUP_CODE_DUPLICATE' });
    expect(error.message).toBe('이미 등록된 그룹코드입니다.');
  });

  it('삭제된 같은 코드: 입력값으로 덮어써 복원, 등록 정보 유지, G 하위만 복원, message', async () => {
    const detail = mockDb.details.find((d) => d.detailCode === 'LEFT');
    if (detail) detail.deletion = { at: 'x', by: 'y', type: 'S' }; // 개별 삭제는 복원 대상 아님(DEC-025)
    await deleteGroup('USER_STATUS'); // 사용 중 2건 연쇄 삭제
    const before = mockDb.groups.find((g) => g.groupCode === 'USER_STATUS');
    const createdAt = before?.createdAt;

    const response = await createGroup({
      groupCode: 'USER_STATUS',
      groupName: '새이름',
      useYn: 'N',
    });
    expect(response.data).toMatchObject({ restored: true, restoredDetailCount: 2 });
    expect(response.message).toBe(
      '삭제되었던 그룹코드 USER_STATUS를 입력한 내용으로 복원했습니다. 함께 삭제되었던 상세코드 2건도 복원했습니다.',
    );
    expect(response.data.group).toMatchObject({
      groupName: '새이름',
      useYn: 'N',
      createdAt,
      createdBy: 'admin',
      updatedBy: 'manager',
      detailCount: 2,
    });
  });

  it('복원된 상세(G)의 수정자·수정일시는 복원 계정·시각으로 갱신하고 개별 삭제(S)는 그대로 둔다(RV-013-1)', async () => {
    const left = mockDb.details.find((d) => d.detailCode === 'LEFT');
    if (left) left.deletion = { at: 'x', by: 'y', type: 'S' };
    await deleteGroup('USER_STATUS');
    const seedUpdatedAt = mockDb.details.find((d) => d.detailCode === 'ACTIVE')?.updatedAt;

    const response = await createGroup({ groupCode: 'USER_STATUS', ...valid });

    const restored = mockDb.details.filter(
      (d) => d.groupCode === 'USER_STATUS' && d.deletion === null,
    );
    expect(restored.map((d) => d.detailCode).sort()).toEqual(['ACTIVE', 'LOCKED']);
    for (const detail of restored) {
      expect(detail.updatedBy).toBe('manager');
      expect(detail.updatedAt).toBe(response.data.group.updatedAt);
      expect(detail.updatedAt).not.toBe(seedUpdatedAt);
      expect(detail.createdBy).toBe('admin'); // 등록 정보는 유지
    }
    expect(left?.deletion?.type).toBe('S');
    expect(left?.updatedBy).toBe('admin');
  });

  it('복원할 하위가 없으면 뒷문장을 생략한다', async () => {
    await deleteGroup('OLD_CODE');
    const response = await createGroup({ groupCode: 'OLD_CODE', ...valid });
    expect(response.message).toBe('삭제되었던 그룹코드 OLD_CODE를 입력한 내용으로 복원했습니다.');
    expect(response.data.restoredDetailCount).toBe(0);
  });

  it('검증 실패는 400 VALIDATION_FAILED + fieldErrors(API_SPEC 2절 문구)', async () => {
    const error = await failure(
      http.post('/groups', {
        body: {
          groupCode: 'bad-code',
          groupName: '  ',
          description: 'd'.repeat(501),
          useYn: 'X',
          sortOrder: 10000,
          remark: 'r'.repeat(501),
        },
      }),
    );
    expect(error.code).toBe('VALIDATION_FAILED');
    expect(error.fieldErrors).toEqual([
      { field: 'groupCode', reason: MESSAGES.code },
      { field: 'groupName', reason: MESSAGES.required },
      { field: 'description', reason: MESSAGES.maxLength(500) },
      { field: 'remark', reason: MESSAGES.maxLength(500) },
      { field: 'useYn', reason: MESSAGES.useYn },
      { field: 'sortOrder', reason: MESSAGES.sortOrder },
    ]);
  });

  it('필수 누락은 "필수 입력 항목입니다.", 이름 101자는 길이 문구', async () => {
    const missing = await failure(http.post('/groups', { body: {} }));
    expect(missing.fieldErrors?.map((f) => f.field)).toEqual(['groupCode', 'groupName', 'useYn']);
    const long = await failure(
      createGroup({ groupCode: 'LONG', groupName: 'n'.repeat(101), useYn: 'Y' }),
    );
    expect(long.fieldErrors).toEqual([{ field: 'groupName', reason: MESSAGES.maxLength(100) }]);
  });

  it('본문 필드의 JSON 타입 불일치는 400 BAD_REQUEST', async () => {
    const error = await failure(
      http.post('/groups', {
        body: { groupCode: 'A', groupName: 'a', useYn: 'Y', sortOrder: 'abc' },
      }),
    );
    expect(error).toMatchObject({ status: 400, code: 'BAD_REQUEST' });
  });
});

describe('API-04 수정', () => {
  it('전체 덮어쓰기, 본문의 groupCode는 무시, 수정자·수정일시 갱신, message "수정되었습니다."', async () => {
    const response = await http.put<unknown>('/groups/user_status', {
      body: { groupCode: 'HACK', groupName: '변경', useYn: 'N', sortOrder: 9, remark: '비고' },
    });
    expect(response.message).toBe('수정되었습니다.');
    expect(response.data).toMatchObject({
      groupCode: 'USER_STATUS',
      groupName: '변경',
      useYn: 'N',
      sortOrder: 9,
      remark: '비고',
      description: null,
      createdBy: 'admin',
      updatedBy: 'manager',
      detailCount: 3,
    });
  });

  it('없거나 삭제된 그룹은 404, 검증 실패는 400', async () => {
    expect((await failure(updateGroup('NOPE', valid))).code).toBe('GROUP_NOT_FOUND');
    await deleteGroup('OLD_CODE');
    expect((await failure(updateGroup('OLD_CODE', valid))).code).toBe('GROUP_NOT_FOUND');
    const error = await failure(updateGroup('USER_STATUS', { groupName: '', useYn: 'Y' }));
    expect(error.fieldErrors).toEqual([{ field: 'groupName', reason: MESSAGES.required }]);
  });
});

describe('API-05 삭제', () => {
  it('하위 상세 연쇄 삭제 건수와 message', async () => {
    addMockDetail('USER_STATUS', 'GONE', '삭제됨');
    const gone = mockDb.details.find((d) => d.detailCode === 'GONE');
    if (gone) gone.deletion = { at: 'x', by: 'y', type: 'S' };

    const response = await deleteGroup('user_status');
    expect(response.data).toEqual({ groupCode: 'USER_STATUS', cascadedDetailCount: 3 });
    expect(response.message).toBe('삭제되었습니다. (상세코드 3건 함께 삭제)');
    expect(
      mockDb.details.filter((d) => d.groupCode === 'USER_STATUS' && d.deletion?.type === 'G'),
    ).toHaveLength(3);
    expect(mockDb.groups.find((g) => g.groupCode === 'USER_STATUS')?.deletion?.by).toBe('manager');
  });

  it('하위가 없으면 "삭제되었습니다."', async () => {
    expect((await deleteGroup('OLD_CODE')).message).toBe('삭제되었습니다.');
  });

  it('없거나 이미 삭제된 그룹은 404 GROUP_NOT_FOUND', async () => {
    await deleteGroup('OLD_CODE');
    expect((await failure(deleteGroup('OLD_CODE'))).code).toBe('GROUP_NOT_FOUND');
  });
});

describe('CSRF', () => {
  it('변경 요청에 CSRF 헤더가 없으면 403 AUTH_CSRF_INVALID', async () => {
    document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/'; // 헤더 미전송
    const error = await failure(deleteGroup('OLD_CODE'));
    expect(error).toMatchObject({ status: 403, code: 'AUTH_CSRF_INVALID' });
  });
});
