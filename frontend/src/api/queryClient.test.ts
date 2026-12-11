import { describe, expect, it } from 'vitest';
import { createQueryClient } from './queryClient';

describe('TanStack Query 설정', () => {
  it('조회는 재시도하지 않는다 — 공통 오류 대화상자가 중복해서 열리지 않게 한다(RV-006-1)', () => {
    const retry = createQueryClient().getDefaultOptions().queries?.retry;
    expect(typeof retry).toBe('function');
    if (typeof retry === 'function') {
      for (const failureCount of [0, 1, 2]) expect(retry(failureCount, new Error('x'))).toBe(false);
    }
  });

  it('변경 요청은 재시도하지 않고 변수를 캐시에 남기지 않는다(gcTime 0)', () => {
    const options = createQueryClient().getDefaultOptions();
    expect(options.mutations?.retry).toBe(false);
    expect(options.mutations?.gcTime).toBe(0);
  });
});
