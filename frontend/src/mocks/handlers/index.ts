import { http, HttpResponse, type RequestHandler } from 'msw';

// 예시 1개. 인증(API-15~18) 등 나머지 핸들러는 각 TASK에서 추가한다.
export const handlers: RequestHandler[] = [
  http.get('/api/auth/me', () =>
    HttpResponse.json(
      {
        error: {
          code: 'AUTH_UNAUTHENTICATED',
          message: '로그인이 필요합니다.',
          fieldErrors: null,
          details: null,
          traceId: null,
        },
      },
      { status: 401 },
    ),
  ),
];
