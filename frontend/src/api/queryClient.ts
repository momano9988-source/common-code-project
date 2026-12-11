import { QueryClient } from '@tanstack/react-query';

/**
 * 조회(useQuery)는 어떤 오류도 자동 재시도하지 않는다(RV-006-1).
 * 공통 오류 처리(500·네트워크 오류 대화상자, 1.6)가 요청 시도마다 호출되므로, 재시도하면
 * 같은 대화상자가 여러 번 열린다. 다시 조회는 사용자가 [조회]를 누르거나 화면을 다시 열어 한다.
 */
export function shouldRetry(): boolean {
  return false;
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
