import { http, HttpResponse } from 'msw';
import type { ApiResponse, CodeGroup, FieldError, PageResponse } from '../../api/types';
import { toUpperCode } from '../../utils/format';
import { PAGE_SIZE_OPTIONS } from '../../utils/pagination';
import { MESSAGES } from '../../utils/validation';
import { mockDb, type MockGroup } from '../db';
import { errorResponse } from '../errors';
import { guardRequest } from '../session';

// API-01~05 목. API_SPEC 3절의 요청·응답·오류를 그대로 재현한다.

const CODE_PATTERN = /^[A-Z0-9_]{1,20}$/;

/** 서버 시각 형식(1.1): 오프셋 포함 ISO-8601, Asia/Seoul. */
export function nowIso(): string {
  return new Date(Date.now() + 9 * 3600 * 1000).toISOString().replace(/\.\d{3}Z$/, '+09:00');
}

function toCodeGroup(group: MockGroup): CodeGroup {
  const { deletion: _deletion, ...rest } = group;
  void _deletion;
  const detailCount = mockDb.details.filter(
    (d) => d.groupCode === group.groupCode && d.deletion === null,
  ).length;
  return { ...rest, detailCount };
}

function findActive(groupCode: string): MockGroup | undefined {
  return mockDb.groups.find((g) => g.groupCode === groupCode && g.deletion === null);
}

function pageError(field: 'page' | 'size') {
  return errorResponse('VALIDATION_FAILED', {
    fieldErrors: [{ field, reason: MESSAGES.page }],
  });
}

interface GroupInput {
  groupName: string;
  description: string | null;
  useYn: 'Y' | 'N';
  sortOrder: number;
  remark: string | null;
}

type ParsedBody =
  { ok: true; groupCode: string; input: GroupInput } | { ok: false; response: Response };

function optionalText(value: unknown, field: string, errors: FieldError[]): string | null {
  if (value === undefined || value === null) return null;
  if (typeof value !== 'string') return null;
  const text = value.trim();
  if (text.length > 500) errors.push({ field, reason: MESSAGES.maxLength(500) });
  return text === '' ? null : text;
}

/** 요청 본문 검증(3.3). 본문 필드의 JSON 타입 불일치는 BAD_REQUEST, 규칙 위반은 VALIDATION_FAILED. */
async function parseBody(request: Request, withCode: boolean): Promise<ParsedBody> {
  let body: unknown;
  try {
    body = await request.json();
  } catch {
    return { ok: false, response: errorResponse('BAD_REQUEST') };
  }
  if (typeof body !== 'object' || body === null || Array.isArray(body)) {
    return { ok: false, response: errorResponse('BAD_REQUEST') };
  }
  const b = body as Record<string, unknown>;
  const stringFields = ['groupCode', 'groupName', 'description', 'useYn', 'remark'];
  for (const key of stringFields) {
    if (b[key] !== undefined && b[key] !== null && typeof b[key] !== 'string') {
      return { ok: false, response: errorResponse('BAD_REQUEST') };
    }
  }
  if (b.sortOrder !== undefined && b.sortOrder !== null && typeof b.sortOrder !== 'number') {
    return { ok: false, response: errorResponse('BAD_REQUEST') };
  }

  const errors: FieldError[] = [];
  const groupCode = typeof b.groupCode === 'string' ? toUpperCode(b.groupCode) : '';
  if (withCode) {
    if (groupCode === '') errors.push({ field: 'groupCode', reason: MESSAGES.required });
    else if (!CODE_PATTERN.test(groupCode)) {
      errors.push({ field: 'groupCode', reason: MESSAGES.code });
    }
  }
  const groupName = typeof b.groupName === 'string' ? b.groupName.trim() : '';
  if (groupName === '') errors.push({ field: 'groupName', reason: MESSAGES.required });
  else if (groupName.length > 100) {
    errors.push({ field: 'groupName', reason: MESSAGES.maxLength(100) });
  }
  const description = optionalText(b.description, 'description', errors);
  const remark = optionalText(b.remark, 'remark', errors);
  let useYn: 'Y' | 'N' = 'Y';
  if (b.useYn === 'Y' || b.useYn === 'N') useYn = b.useYn;
  else if (b.useYn === undefined || b.useYn === null || b.useYn === '') {
    errors.push({ field: 'useYn', reason: MESSAGES.required });
  } else errors.push({ field: 'useYn', reason: MESSAGES.useYn });
  let sortOrder = 0; // 생략·null이면 0(AQ-15)
  if (typeof b.sortOrder === 'number') {
    if (Number.isInteger(b.sortOrder) && b.sortOrder >= 0 && b.sortOrder <= 9999) {
      sortOrder = b.sortOrder;
    } else errors.push({ field: 'sortOrder', reason: MESSAGES.sortOrder });
  }

  if (errors.length > 0) {
    return { ok: false, response: errorResponse('VALIDATION_FAILED', { fieldErrors: errors }) };
  }
  return { ok: true, groupCode, input: { groupName, description, useYn, sortOrder, remark } };
}

export const groupHandlers = [
  // API-01
  http.get('/api/groups', ({ request }) => {
    const guard = guardRequest(request);
    if ('rejection' in guard) return guard.rejection;

    const params = new URL(request.url).searchParams;
    const pageParam = params.get('page');
    const sizeParam = params.get('size');
    let page = 1;
    let size = 20;
    if (pageParam !== null) {
      if (!/^\d+$/.test(pageParam) || Number(pageParam) < 1) return pageError('page');
      page = Number(pageParam);
    }
    if (sizeParam !== null) {
      const n = /^\d+$/.test(sizeParam) ? Number(sizeParam) : NaN;
      if (!(PAGE_SIZE_OPTIONS as readonly number[]).includes(n)) return pageError('size');
      size = n;
    }
    const useYn = params.get('useYn') ?? '';
    if (useYn !== '' && useYn !== 'Y' && useYn !== 'N') {
      return errorResponse('VALIDATION_FAILED', {
        fieldErrors: [{ field: 'useYn', reason: MESSAGES.useYn }],
      });
    }

    // 빈 문자열은 조건 없음. 조건은 AND. 코드값은 대문자 변환 후, 이름은 대소문자 무시 부분 일치.
    // includes는 %·_를 와일드카드가 아닌 문자 그대로 비교한다(이스케이프와 같은 결과).
    const groupCode = toUpperCode(params.get('groupCode') ?? '');
    const groupName = (params.get('groupName') ?? '').trim().toLowerCase();
    const detailName = (params.get('detailName') ?? '').trim().toLowerCase();

    const matched = mockDb.groups
      .filter((g) => g.deletion === null)
      .filter((g) => groupCode === '' || g.groupCode.includes(groupCode))
      .filter((g) => groupName === '' || g.groupName.toLowerCase().includes(groupName))
      .filter((g) => useYn === '' || g.useYn === useYn)
      .filter(
        (g) =>
          detailName === '' ||
          mockDb.details.some(
            (d) =>
              d.groupCode === g.groupCode &&
              d.deletion === null &&
              d.detailName.toLowerCase().includes(detailName),
          ),
      )
      .sort((a, b) => a.sortOrder - b.sortOrder || a.groupCode.localeCompare(b.groupCode));

    const totalElements = matched.length;
    const data: PageResponse<CodeGroup> = {
      items: matched.slice((page - 1) * size, page * size).map(toCodeGroup),
      page,
      size,
      totalElements,
      totalPages: Math.ceil(totalElements / size),
    };
    return HttpResponse.json({ data } satisfies ApiResponse<PageResponse<CodeGroup>>);
  }),

  // API-02
  http.get('/api/groups/:groupCode', ({ request, params }) => {
    const guard = guardRequest(request);
    if ('rejection' in guard) return guard.rejection;
    const group = findActive(toUpperCode(String(params.groupCode)));
    if (!group) return errorResponse('GROUP_NOT_FOUND');
    return HttpResponse.json({ data: toCodeGroup(group) } satisfies ApiResponse<CodeGroup>);
  }),

  // API-03
  http.post('/api/groups', async ({ request }) => {
    const guard = guardRequest(request);
    if ('rejection' in guard) return guard.rejection;
    const parsed = await parseBody(request, true);
    if (!parsed.ok) return parsed.response;
    const { groupCode, input } = parsed;
    const loginId = guard.account?.loginId ?? '';
    const now = nowIso();

    if (findActive(groupCode)) return errorResponse('GROUP_CODE_DUPLICATE');

    // 삭제된 같은 코드값 → 입력값으로 덮어쓰며 복원. 등록자·등록일시 유지, 수정자·수정일시 갱신(DEC-024).
    // 함께 삭제된(G) 하위만 복원(DEC-025).
    const deleted = mockDb.groups.find((g) => g.groupCode === groupCode && g.deletion !== null);
    if (deleted) {
      Object.assign(deleted, input, { updatedBy: loginId, updatedAt: now, deletion: null });
      let restoredDetailCount = 0;
      for (const detail of mockDb.details) {
        if (detail.groupCode === groupCode && detail.deletion?.type === 'G') {
          // 복원된 상세의 수정자·수정일시도 복원 계정·시각으로 갱신한다(RV-013-1, ARCHITECTURE 6.4 ③).
          detail.deletion = null;
          detail.updatedBy = loginId;
          detail.updatedAt = now;
          restoredDetailCount += 1;
        }
      }
      const message =
        `삭제되었던 그룹코드 ${groupCode}를 입력한 내용으로 복원했습니다.` +
        (restoredDetailCount > 0
          ? ` 함께 삭제되었던 상세코드 ${restoredDetailCount}건도 복원했습니다.`
          : '');
      return HttpResponse.json(
        {
          data: { group: toCodeGroup(deleted), restored: true, restoredDetailCount },
          message,
        },
        { status: 200 },
      );
    }

    const created: MockGroup = {
      groupCode,
      ...input,
      createdBy: loginId,
      createdAt: now,
      updatedBy: loginId,
      updatedAt: now,
      deletion: null,
    };
    mockDb.groups.push(created);
    return HttpResponse.json(
      {
        data: { group: toCodeGroup(created), restored: false, restoredDetailCount: 0 },
        message: '등록되었습니다.',
      },
      { status: 201 },
    );
  }),

  // API-04
  http.put('/api/groups/:groupCode', async ({ request, params }) => {
    const guard = guardRequest(request);
    if ('rejection' in guard) return guard.rejection;
    const parsed = await parseBody(request, false); // 본문의 groupCode는 무시
    if (!parsed.ok) return parsed.response;
    const group = findActive(toUpperCode(String(params.groupCode)));
    if (!group) return errorResponse('GROUP_NOT_FOUND');
    Object.assign(group, parsed.input, {
      updatedBy: guard.account?.loginId ?? '',
      updatedAt: nowIso(),
    });
    return HttpResponse.json({
      data: toCodeGroup(group),
      message: '수정되었습니다.',
    } satisfies ApiResponse<CodeGroup>);
  }),

  // API-05
  http.delete('/api/groups/:groupCode', ({ request, params }) => {
    const guard = guardRequest(request);
    if ('rejection' in guard) return guard.rejection;
    const groupCode = toUpperCode(String(params.groupCode));
    const group = findActive(groupCode);
    if (!group) return errorResponse('GROUP_NOT_FOUND');

    const by = guard.account?.loginId ?? '';
    const at = nowIso();
    group.deletion = { at, by };
    let cascadedDetailCount = 0;
    for (const detail of mockDb.details) {
      // 사용 중(삭제되지 않은) 하위 상세를 연쇄 삭제(G)한다.
      if (detail.groupCode === groupCode && detail.deletion === null) {
        detail.deletion = { at, by, type: 'G' };
        cascadedDetailCount += 1;
      }
    }
    const message =
      cascadedDetailCount > 0
        ? `삭제되었습니다. (상세코드 ${cascadedDetailCount}건 함께 삭제)`
        : '삭제되었습니다.';
    return HttpResponse.json({ data: { groupCode, cascadedDetailCount }, message });
  }),
];
