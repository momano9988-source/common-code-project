import { useQueryClient } from '@tanstack/react-query';
import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import * as authApi from '../api/auth';
import type { AuthUser, LoginRequest } from '../api/types';

export type AuthState =
  | { status: 'loading' }
  | { status: 'unauthenticated' }
  | { status: 'authenticated'; user: AuthUser };

export interface AuthContextValue {
  state: AuthState;
  /** API-15. 실패(401 AUTH_LOGIN_FAILED 등)는 ApiError로 호출 화면에 던진다. */
  login: (request: LoginRequest) => Promise<AuthUser>;
  /** API-16 후 비로그인 상태로 전환한다. 이동(/login)은 RequireAuth가 한다. */
  logout: () => Promise<void>;
  /** 비밀번호 변경 완료 등 서버가 돌려준 사용자 정보로 갱신한다. */
  setUser: (user: AuthUser) => void;
  /** 공통 오류 처리(401·403)용. */
  markUnauthenticated: () => void;
  markPasswordChangeRequired: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [state, setState] = useState<AuthState>({ status: 'loading' });

  // 앱 시작 시 API-17 호출(로그인 상태 복원 + CSRF 쿠키 발급 계기, 1.5절).
  useEffect(() => {
    let active = true;
    authApi.getMe().then(
      (user) => {
        if (active) setState({ status: 'authenticated', user });
      },
      () => {
        // 401은 안내 없이 비로그인. 그 외 오류는 client의 공통 처리가 안내하고 비로그인으로 둔다.
        if (active) setState({ status: 'unauthenticated' });
      },
    );
    return () => {
      active = false;
    };
  }, []);

  const markUnauthenticated = useCallback(() => {
    setState({ status: 'unauthenticated' });
    queryClient.clear();
  }, [queryClient]);

  const markPasswordChangeRequired = useCallback(() => {
    setState((prev) =>
      prev.status === 'authenticated'
        ? { status: 'authenticated', user: { ...prev.user, passwordChangeRequired: true } }
        : prev,
    );
  }, []);

  const login = useCallback(async (request: LoginRequest) => {
    const user = await authApi.login(request);
    setState({ status: 'authenticated', user });
    return user;
  }, []);

  const logout = useCallback(async () => {
    try {
      await authApi.logout();
    } finally {
      // 서버 오류여도 화면은 로그인 상태를 버린다(오류 안내는 공통 처리).
      markUnauthenticated();
    }
  }, [markUnauthenticated]);

  const setUser = useCallback((user: AuthUser) => {
    setState({ status: 'authenticated', user });
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({ state, login, logout, setUser, markUnauthenticated, markPasswordChangeRequired }),
    [state, login, logout, setUser, markUnauthenticated, markPasswordChangeRequired],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const value = useContext(AuthContext);
  if (!value) throw new Error('useAuth는 AuthProvider 안에서만 사용할 수 있습니다.');
  return value;
}
