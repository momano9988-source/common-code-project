import { cleanup } from '@testing-library/react';
import { afterAll, afterEach, beforeAll } from 'vitest';
import { resetMockDb } from '../mocks/db';
import { server } from '../mocks/server';

// MSW 3: 처리되지 않은 요청 옵션 이름은 onUnhandledFrame이다(2.x의 onUnhandledRequest).
beforeAll(() => server.listen({ onUnhandledFrame: 'error' }));
afterEach(() => {
  cleanup();
  server.resetHandlers();
  resetMockDb();
  // 목 서버가 발급한 CSRF 쿠키가 다음 테스트로 넘어가지 않게 한다.
  document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/';
});
afterAll(() => server.close());
