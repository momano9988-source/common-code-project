import { cleanup, configure } from '@testing-library/react';
import { afterAll, afterEach, beforeAll } from 'vitest';
import { resetMockDb } from '../mocks/db';
import { server } from '../mocks/server';

// 로그인 상태 확인(API-17)을 거쳐 화면이 나타나므로, 파일 병렬 실행 부하에서 기본 1초는 간헐적으로 모자란다.
// 테스트 기본 제한(5초)보다 짧게 둔다.
configure({ asyncUtilTimeout: 4000 });

// 테스트가 끝날 때 아직 응답이 오지 않은 요청. 다음 테스트로 넘어가 응답이 처리되면(목 DB 초기화 뒤의 401 등)
// 다음 테스트 화면에 공통 오류 대화상자가 뜨는 간헐 실패가 생기므로, 화면을 내린 뒤 모두 끝날 때까지 기다린다.
const pendingRequests = new Set<Promise<unknown>>();

// MSW 3: 처리되지 않은 요청 옵션 이름은 onUnhandledFrame이다(2.x의 onUnhandledRequest).
beforeAll(() => {
  server.listen({ onUnhandledFrame: 'error' });
  const mswFetch = globalThis.fetch;
  globalThis.fetch = (...args: Parameters<typeof fetch>) => {
    const request = mswFetch(...args);
    pendingRequests.add(request);
    const done = () => pendingRequests.delete(request);
    request.then(done, done);
    return request;
  };
});
afterEach(async () => {
  cleanup(); // 화면을 내리면 공통 오류 처리 연결(ApiErrorBridge)도 해제된다
  await Promise.allSettled([...pendingRequests]);
  await new Promise((resolve) => setTimeout(resolve, 0)); // 응답 본문 처리(json) 등 후속 작업
  server.resetHandlers();
  resetMockDb();
  // 목 서버가 발급한 CSRF 쿠키가 다음 테스트로 넘어가지 않게 한다.
  document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/';
});
afterAll(() => server.close());
