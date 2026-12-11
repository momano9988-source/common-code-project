import { describe, expect, it } from 'vitest';
import { ApiError } from './client';
import { createQueryClient, shouldRetry } from './queryClient';

function apiError(status: number) {
  return new ApiError({ status, code: 'INTERNAL_ERROR', message: 'x' });
}

describe('TanStack Query 설정', () => {
  it('4xx는 재시도하지 않는다', () => {
    for (const status of [400, 401, 403, 404, 409]) {
      expect(shouldRetry(0, apiError(status))).toBe(false);
    }
  });

  it('5xx·네트워크 오류는 제한 횟수까지만 재시도한다', () => {
    expect(shouldRetry(0, apiError(500))).toBe(true);
    expect(shouldRetry(1, apiError(0))).toBe(true);
    expect(shouldRetry(2, apiError(500))).toBe(false);
  });

  it('변경 요청은 재시도하지 않고 변수를 캐시에 남기지 않는다(gcTime 0)', () => {
    const options = createQueryClient().getDefaultOptions();
    expect(options.mutations?.retry).toBe(false);
    expect(options.mutations?.gcTime).toBe(0);
  });
});
