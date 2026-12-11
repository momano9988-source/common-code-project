import { QueryClient } from '@tanstack/react-query';
import { ApiError } from './client';

const MAX_RETRIES = 2;

/** 4xx(공통 처리 대상 401·403 포함)는 다시 시도해도 같은 결과이므로 재시도하지 않는다. */
export function shouldRetry(failureCount: number, error: unknown): boolean {
  if (error instanceof ApiError && error.status >= 400 && error.status < 500) return false;
  return failureCount < MAX_RETRIES;
}

export function createQueryClient(): QueryClient {
  return new QueryClient({
    defaultOptions: {
      queries: { retry: shouldRetry, refetchOnWindowFocus: false },
      // 변경 요청은 재시도하지 않는다(중복 처리 방지). 변수가 캐시에 남지 않도록 보관 시간 0.
      // 비밀번호가 포함된 요청은 useMutation 자체를 쓰지 않는다(api/auth.ts).
      mutations: { retry: false, gcTime: 0 },
    },
  });
}
