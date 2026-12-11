import { http, HttpResponse } from 'msw';
import type { ApiResponse, CodeDetail, FieldError } from '../../api/types';
import { toUpperCode } from '../../utils/format';
import { MESSAGES } from '../../utils/validation';
import { mockDb, type MockDetail } from '../db';
import { errorResponse } from '../errors';
import { guardRequest } from '../session';
import { nowIso } from './groups';

// API-06~10 목. API_SPEC 4절의 요청·응답·오류를 그대로 재현한다.

const CODE_PATTERN = /^[A-Z0-9_]{1,20}$/;

function toCodeDetail(detail: MockDetail): CodeDetail {
  const { deletion: _deletion, ...rest } = detail;
  void _deletion;
  return rest;
}

function groupExists(groupCode: string): boolean {
  return mockDb.groups.some((g) => g.groupCode === groupCode && g.deletion === null);
}

function findActive(groupCode: string, detailCode: string): MockDetail | undefined {
  return mockDb.details.find(
    (d) => d.groupCode === groupCode && d.detailCode === detailCode && d.deletion === null,
  );
}

interface DetailInput {
  detailName: string;
  description: string | null;
  useYn: 'Y' | 'N';
  sortOrder: number;
  remark: string | null;
}

type ParsedBody =
  { ok: true; detailCode: string; input: DetailInput } | { ok: false; response: Response };

function optionalText(value: unknown, field: string, errors: FieldError[]): string | null {
  if (typeof value !== 'string') return null;
  const text = value.trim();
  if (text.length > 500) errors.push({ field, reason: MESSAGES.maxLength(500) });
  return text === '' ? null : text;
}

/** 요청 본문 검증(3.3 규칙과 동일). 타입 불일치는 BAD_REQUEST, 규칙 위반은 VALIDATION_FAILED. */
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
  for (const key of ['detailCode', 'detailName', 'description', 'useYn', 'remark']) {
    if (b[key] !== undefined && b[key] !== null && typeof b[key] !== 'string') {
      return { ok: false, response: errorResponse('BAD_REQUEST') };
    }
  }
  if (b.sortOrder !== undefined && b.sortOrder !== null && typeof b.sortOrder !== 'number') {
    return { ok: false, response: errorResponse('BAD_REQUEST') };
  }

  const errors: FieldError[] = [];
  const detailCode = typeof b.detailCode === 'string' ? toUpperCode(b.detailCode) : '';
  if (withCode) {
    if (detailCode === '') errors.push({ field: 'detailCode', reason: MESSAGES.required });
    else if (!CODE_PATTERN.test(detailCode)) {
      errors.push({ field: 'detailCode', reason: MESSAGES.code });
    }
  }
  const detailName = typeof b.detailName === 'string' ? b.detailName.trim() : '';
  if (detailName === '') errors.push({ field: 'detailName', reason: MESSAGES.required });
  else if (detailName.length > 100) {
    errors.push({ field: 'detailName', reason: MESSAGES.maxLength(100) });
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
  return { ok: true, detailCode, input: { detailName, description, useYn, sortOrder, remark } };
}

export const detailHandlers = [
  // API-06
  http.get('/api/groups/:groupCode/details', ({ request, params }) => {
    const guard = guardRequest(request);
    if ('rejection' in guard) return guard.rejection;
    const groupCode = toUpperCode(String(params.groupCode));
    if (!groupExists(groupCode)) return errorResponse('GROUP_NOT_FOUND');

    // 삭제된 상세 제외, 사용·미사용 모두 반환. 정렬: sortOrder → detailCode.
    const items = mockDb.details
      .filter((d) => d.groupCode === groupCode && d.deletion === null)
      .sort((a, b) => a.sortOrder - b.sortOrder || a.detailCode.localeCompare(b.detailCode))
      .map(toCodeDetail);
    return HttpResponse.json({ data: { items } } satisfies ApiResponse<{ items: CodeDetail[] }>);
  }),

  // API-07
  http.get('/api/groups/:groupCode/details/:detailCode', ({ request, params }) => {
    const guard = guardRequest(request);
    if ('rejection' in guard) return guard.rejection;
    const groupCode = toUpperCode(String(params.groupCode));
    if (!groupExists(groupCode)) return errorResponse('GROUP_NOT_FOUND');
    const detail = findActive(groupCode, toUpperCode(String(params.detailCode)));
    if (!detail) return errorResponse('DETAIL_NOT_FOUND');
    return HttpResponse.json({ data: toCodeDetail(detail) } satisfies ApiResponse<CodeDetail>);
  }),

  // API-08
  http.post('/api/groups/:groupCode/details', async ({ request, params }) => {
    const guard = guardRequest(request);
    if ('rejection' in guard) return guard.rejection;
    const parsed = await parseBody(request, true);
    if (!parsed.ok) return parsed.response;
    const groupCode = toUpperCode(String(params.groupCode));
    // 그룹이 없거나 삭제 상태면 404(삭제된 그룹의 상세 재등록 복원 불가, DEC-025)
    if (!groupExists(groupCode)) return errorResponse('GROUP_NOT_FOUND');
    const { detailCode, input } = parsed;
    const loginId = guard.account?.loginId ?? '';
    const now = nowIso();

    if (findActive(groupCode, detailCode)) return errorResponse('DETAIL_CODE_DUPLICATE');

    // 삭제된 같은 코드값 → 입력값으로 덮어쓰며 복원. 등록 정보 유지, 수정자·수정일시 갱신(DEC-024).
    const deleted = mockDb.details.find(
      (d) => d.groupCode === groupCode && d.detailCode === detailCode && d.deletion !== null,
    );
    if (deleted) {
      Object.assign(deleted, input, { updatedBy: loginId, updatedAt: now, deletion: null });
      return HttpResponse.json(
        {
          data: { detail: toCodeDetail(deleted), restored: true },
          message: `삭제되었던 상세코드 ${detailCode}를 입력한 내용으로 복원했습니다.`,
        },
        { status: 200 },
      );
    }

    const created: MockDetail = {
      groupCode,
      detailCode,
      ...input,
      createdBy: loginId,
      createdAt: now,
      updatedBy: loginId,
      updatedAt: now,
      deletion: null,
    };
    mockDb.details.push(created);
    return HttpResponse.json(
      { data: { detail: toCodeDetail(created), restored: false }, message: '등록되었습니다.' },
      { status: 201 },
    );
  }),

  // API-09
  http.put('/api/groups/:groupCode/details/:detailCode', async ({ request, params }) => {
    const guard = guardRequest(request);
    if ('rejection' in guard) return guard.rejection;
    const parsed = await parseBody(request, false); // 본문의 detailCode는 무시
    if (!parsed.ok) return parsed.response;
    const groupCode = toUpperCode(String(params.groupCode));
    if (!groupExists(groupCode)) return errorResponse('GROUP_NOT_FOUND');
    const detail = findActive(groupCode, toUpperCode(String(params.detailCode)));
    if (!detail) return errorResponse('DETAIL_NOT_FOUND');
    Object.assign(detail, parsed.input, {
      updatedBy: guard.account?.loginId ?? '',
      updatedAt: nowIso(),
    });
    return HttpResponse.json({
      data: toCodeDetail(detail),
      message: '수정되었습니다.',
    } satisfies ApiResponse<CodeDetail>);
  }),

  // API-10
  http.delete('/api/groups/:groupCode/details/:detailCode', ({ request, params }) => {
    const guard = guardRequest(request);
    if ('rejection' in guard) return guard.rejection;
    const groupCode = toUpperCode(String(params.groupCode));
    if (!groupExists(groupCode)) return errorResponse('GROUP_NOT_FOUND');
    const detailCode = toUpperCode(String(params.detailCode));
    const detail = findActive(groupCode, detailCode);
    if (!detail) return errorResponse('DETAIL_NOT_FOUND');

    // 개별 논리 삭제(del_type=S). 수정자·수정일시는 바꾸지 않는다.
    detail.deletion = { at: nowIso(), by: guard.account?.loginId ?? '', type: 'S' };
    return HttpResponse.json({
      data: { groupCode, detailCode },
      message: '삭제되었습니다.',
    });
  }),
];
