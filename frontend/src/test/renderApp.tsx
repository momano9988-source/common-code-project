import { QueryClientProvider } from '@tanstack/react-query';
import { render } from '@testing-library/react';
import { createMemoryRouter } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { createQueryClient } from '../api/queryClient';
import { mockDb } from '../mocks/db';
import { routes } from '../router';

/** 목 서버에 로그인된 세션을 만든다(테스트 준비용). 비밀번호는 다루지 않는다. */
export function signInMock(loginId: string): void {
  mockDb.sessionLoginId = loginId;
}

/** 실제 라우트 정의로 앱을 해당 경로에서 렌더링한다. */
export function renderApp(path: string) {
  const router = createMemoryRouter(routes, { initialEntries: [path] });
  render(
    <QueryClientProvider client={createQueryClient()}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
  return router;
}
