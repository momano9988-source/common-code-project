import { beforeEach, describe, expect, it } from 'vitest';
import { getMe } from '../api/auth';
import { ApiError } from '../api/client';
import { createDetail, deleteDetail, getDetail, listDetails, updateDetail } from '../api/details';
import { deleteGroup } from '../api/groups';
import { signInMock } from '../test/renderApp';
import { MESSAGES } from '../utils/validation';
import { addMockDetail, addMockGroup, mockDb } from './db';

// 목 핸들러가 API_SPEC 4절(API-06~10)을 그대로 재현하는지 확인한다.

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

const valid = { detailName: '이름', useYn: 'Y' as const };

describe('API-06 상세코드 목록', () => {
  it('삭제 제외·사용/미사용 모두·정렬순서 → 상세코드 순', async () => {
    addMockDetail('USER_STATUS', 'AAA', '동순위', 'Y', 1);
    addMockDetail('USER_STATUS', 'ZERO', '맨앞', 'Y', 0);
    const gone = mockDb.details.find((d) => d.detailCode === 'LOCKED');
    if (gone) gone.deletion = { at: 'x', by: 'y', type: 'S' };

    const items = await listDetails('USER_STATUS');

    expect(items.map((d) => d.detailCode)).toEqual(['ZERO', 'AAA', 'ACTIVE', 'LEFT']);
    expect(items.find((d) => d.detailCode === 'LEFT')?.useYn).toBe('N');
    expect(items[0]).not.toHaveProperty('deletion');
  });

  it('코드값은 대문자 변환 후 조회하고, 없거나 삭제된 그룹은 404 GROUP_NOT_FOUND', async () => {
    expect(await listDetails('order_type')).toHaveLength(2);
    expect((await failure(listDetails('NOPE'))).code).toBe('GROUP_NOT_FOUND');

    await deleteGroup('ORDER_TYPE');
    const error = await failure(listDetails('ORDER_TYPE'));
    expect(error.status).toBe(404);
    expect(error.code).toBe('GROUP_NOT_FOUND');
  });

  it('비로그인은 401 AUTH_UNAUTHENTICATED', async () => {
    mockDb.sessionLoginId = null;
    expect((await failure(listDetails('USER_STATUS'))).code).toBe('AUTH_UNAUTHENTICATED');
  });
});

describe('API-07 단건', () => {
  it('조회, 없으면 404 DETAIL_NOT_FOUND, 그룹이 없으면 404 GROUP_NOT_FOUND', async () => {
    expect(await getDetail('USER_STATUS', 'active')).toMatchObject({
      groupCode: 'USER_STATUS',
      detailCode: 'ACTIVE',
      detailName: '활성',
    });
    expect((await failure(getDetail('USER_STATUS', 'NOPE'))).code).toBe('DETAIL_NOT_FOUND');
    expect((await failure(getDetail('NOPE', 'ACTIVE'))).code).toBe('GROUP_NOT_FOUND');
  });
});

describe('API-08 등록', () => {
  it('신규: 코드 대문자·이름 trim·빈 설명은 null·정렬순서 생략 시 0, 201 message "등록되었습니다."', async () => {
    const response = await createDetail('USER_STATUS', {
      detailCode: ' new_one ',
      detailName: '  새 상세 ',
      description: '  ',
      useYn: 'N',
    });

    expect(response.message).toBe('등록되었습니다.');
    expect(response.data.restored).toBe(false);
    expect(response.data.detail).toMatchObject({
      groupCode: 'USER_STATUS',
      detailCode: 'NEW_ONE',
      detailName: '새 상세',
      description: null,
      useYn: 'N',
      sortOrder: 0,
      createdBy: 'manager',
      updatedBy: 'manager',
    });
    expect(response.data.detail.createdAt).toBe(response.data.detail.updatedAt);
  });

  it('같은 그룹의 사용 중인 같은 코드는 409 DETAIL_CODE_DUPLICATE, 다른 그룹이면 허용', async () => {
    const error = await failure(createDetail('USER_STATUS', { detailCode: 'ACTIVE', ...valid }));
    expect(error.status).toBe(409);
    expect(error.code).toBe('DETAIL_CODE_DUPLICATE');
    expect(error.message).toBe('이 그룹에 이미 등록된 상세코드입니다.');

    const ok = await createDetail('ORDER_TYPE', { detailCode: 'ACTIVE', ...valid });
    expect(ok.data.restored).toBe(false);
  });

  it('삭제된 같은 코드: 입력값으로 덮어써 복원(200), 등록 정보 유지·수정 정보 갱신', async () => {
    const target = mockDb.details.find((d) => d.detailCode === 'LEFT');
    if (target) target.deletion = { at: 'x', by: 'y', type: 'S' };

    const response = await createDetail('USER_STATUS', {
      detailCode: 'LEFT',
      detailName: '새이름',
      useYn: 'Y',
      sortOrder: 9,
    });

    expect(response.message).toBe('삭제되었던 상세코드 LEFT를 입력한 내용으로 복원했습니다.');
    expect(response.data.restored).toBe(true);
    expect(response.data.detail).toMatchObject({
      detailName: '새이름',
      useYn: 'Y',
      sortOrder: 9,
      createdBy: 'admin',
      updatedBy: 'manager',
    });
    expect(target?.deletion).toBeNull();
  });

  it('그룹이 없거나 삭제 상태면 404 GROUP_NOT_FOUND(삭제된 그룹의 상세는 복원 불가, DEC-025)', async () => {
    await deleteGroup('USER_STATUS'); // 하위 상세는 G로 삭제됨
    const error = await failure(createDetail('USER_STATUS', { detailCode: 'ACTIVE', ...valid }));
    expect(error.status).toBe(404);
    expect(error.code).toBe('GROUP_NOT_FOUND');
    expect((await failure(createDetail('NOPE', { detailCode: 'A', ...valid }))).code).toBe(
      'GROUP_NOT_FOUND',
    );
  });

  it('검증 실패는 400 VALIDATION_FAILED + fieldErrors(API_SPEC 2절 문구)', async () => {
    const error = await failure(
      createDetail('USER_STATUS', {
        detailCode: 'bad code!',
        detailName: ' ',
        useYn: 'Y',
        sortOrder: 10000,
        description: 'x'.repeat(501),
      }),
    );

    expect(error.status).toBe(400);
    expect(error.code).toBe('VALIDATION_FAILED');
    expect(error.fieldErrors).toEqual([
      { field: 'detailCode', reason: MESSAGES.code },
      { field: 'detailName', reason: MESSAGES.required },
      { field: 'description', reason: MESSAGES.maxLength(500) },
      { field: 'sortOrder', reason: MESSAGES.sortOrder },
    ]);
  });

  it('필수 누락은 "필수 입력 항목입니다.", 이름 101자는 길이 문구', async () => {
    const missing = await failure(
      createDetail('USER_STATUS', { detailName: '', detailCode: '', useYn: 'Y' }),
    );
    expect(missing.fieldErrors).toEqual([
      { field: 'detailCode', reason: MESSAGES.required },
      { field: 'detailName', reason: MESSAGES.required },
    ]);
    const long = await failure(
      createDetail('USER_STATUS', { detailCode: 'A', detailName: 'x'.repeat(101), useYn: 'Y' }),
    );
    expect(long.fieldErrors).toEqual([{ field: 'detailName', reason: MESSAGES.maxLength(100) }]);
  });
});

describe('API-09 수정', () => {
  it('전체 덮어쓰기, 코드값 불변, 수정자·수정일시 갱신, 등록 정보 유지, message "수정되었습니다."', async () => {
    const before = await getDetail('USER_STATUS', 'ACTIVE');

    const response = await updateDetail('USER_STATUS', 'ACTIVE', {
      detailName: '새이름',
      useYn: 'N',
      sortOrder: 7,
      remark: '메모',
    });

    expect(response.message).toBe('수정되었습니다.');
    expect(response.data).toMatchObject({
      detailCode: 'ACTIVE',
      detailName: '새이름',
      useYn: 'N',
      sortOrder: 7,
      description: null,
      remark: '메모',
      createdBy: 'admin',
      createdAt: before.createdAt,
      updatedBy: 'manager',
    });
    expect(response.data.updatedAt).not.toBe(before.updatedAt);
  });

  it('없는 상세·그룹은 404, 검증 실패는 400', async () => {
    expect((await failure(updateDetail('USER_STATUS', 'NOPE', valid))).code).toBe(
      'DETAIL_NOT_FOUND',
    );
    expect((await failure(updateDetail('NOPE', 'ACTIVE', valid))).code).toBe('GROUP_NOT_FOUND');
    const error = await failure(
      updateDetail('USER_STATUS', 'ACTIVE', { ...valid, detailName: '' }),
    );
    expect(error.fieldErrors).toEqual([{ field: 'detailName', reason: MESSAGES.required }]);
  });
});

describe('API-10 삭제', () => {
  it('개별 논리 삭제(S), 삭제 정보 기록, 수정 정보 불변, message "삭제되었습니다."', async () => {
    const response = await deleteDetail('USER_STATUS', 'active');

    expect(response.message).toBe('삭제되었습니다.');
    expect(response.data).toEqual({ groupCode: 'USER_STATUS', detailCode: 'ACTIVE' });
    const stored = mockDb.details.find((d) => d.detailCode === 'ACTIVE');
    expect(stored?.deletion).toMatchObject({ by: 'manager', type: 'S' });
    expect(stored?.updatedBy).toBe('admin');
    expect((await listDetails('USER_STATUS')).map((d) => d.detailCode)).toEqual(['LOCKED', 'LEFT']);
  });

  it('이미 삭제되었거나 없으면 404 DETAIL_NOT_FOUND, 그룹이 없으면 GROUP_NOT_FOUND', async () => {
    await deleteDetail('USER_STATUS', 'ACTIVE');
    expect((await failure(deleteDetail('USER_STATUS', 'ACTIVE'))).code).toBe('DETAIL_NOT_FOUND');
    expect((await failure(deleteDetail('NOPE', 'ACTIVE'))).code).toBe('GROUP_NOT_FOUND');
  });

  it('삭제 후 같은 코드를 다시 등록하면 복원된다(왕복)', async () => {
    addMockGroup('TMP', '임시');
    addMockDetail('TMP', 'X', '엑스');
    await deleteDetail('TMP', 'X');
    const response = await createDetail('TMP', {
      detailCode: 'X',
      detailName: '엑스2',
      useYn: 'Y',
    });
    expect(response.data.restored).toBe(true);
    expect((await listDetails('TMP')).map((d) => d.detailName)).toEqual(['엑스2']);
  });
});

describe('CSRF', () => {
  it('변경 요청에 CSRF 헤더가 없으면 403 AUTH_CSRF_INVALID', async () => {
    const response = await fetch('/api/groups/USER_STATUS/details/ACTIVE', { method: 'DELETE' });
    expect(response.status).toBe(403);
    expect((await response.json()).error.code).toBe('AUTH_CSRF_INVALID');
  });
});
