import { readCsrfToken } from '../api/client';
import { errorResponse } from './errors';
import { mockDb, type MockAccount } from './db';

const CSRF_COOKIE = 'XSRF-TOKEN';

function writeCsrfCookie(): void {
  document.cookie = `${CSRF_COOKIE}=${crypto.randomUUID()}; path=/; SameSite=Lax`;
}

/** API_SPEC 1.5-1: 쿠키가 없으면 응답 상태와 무관하게 발급한다. */
export function ensureCsrfCookie(): void {
  if (readCsrfToken() === null) writeCsrfCookie();
}

/** 로그인·로그아웃 시 서버가 토큰을 재발급할 수 있다(1.5-3). */
export function rotateCsrfCookie(): void {
  writeCsrfCookie();
}

export interface GuardOptions {
  /** 로그인 필요 여부. 기본 true. 로그인·로그아웃은 false. */
  requireSession?: boolean;
  /** 비밀번호 변경 필요 상태에서도 허용(me, password, logout). */
  allowPasswordChangeRequired?: boolean;
}

export type GuardResult = { rejection: Response } | { account: MockAccount | null };

/**
 * 실제 서버의 필터 순서를 따른다: CSRF(POST/PUT/DELETE, 로그인·로그아웃 포함) → 인증 → 변경 필요 상태.
 * 거부되면 rejection(오류 응답)을, 통과하면 로그인 계정(없으면 null)을 돌려준다.
 */
export function guardRequest(request: Request, options: GuardOptions = {}): GuardResult {
  const { requireSession = true, allowPasswordChangeRequired = false } = options;

  if (request.method !== 'GET') {
    const header = request.headers.get('X-XSRF-TOKEN');
    const cookie = readCsrfToken();
    if (header === null || cookie === null || header !== cookie) {
      return { rejection: errorResponse('AUTH_CSRF_INVALID') };
    }
  }

  const account = mockDb.accounts.find((a) => a.loginId === mockDb.sessionLoginId) ?? null;
  if (requireSession) {
    if (!account) return { rejection: errorResponse('AUTH_UNAUTHENTICATED') };
    if (account.passwordChangeRequired && !allowPasswordChangeRequired) {
      return { rejection: errorResponse('AUTH_PASSWORD_CHANGE_REQUIRED') };
    }
  }
  return { account };
}
