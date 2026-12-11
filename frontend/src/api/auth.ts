import { http } from './client';
import type { ApiResponse, AuthUser, ChangePasswordRequest, LoginRequest } from './types';

// 비밀번호가 담기는 login·changePassword는 useMutation에 넘기지 않고 직접 호출한다(TECH_STACK 8.3).

/** API-15 로그인. */
export async function login(request: LoginRequest): Promise<AuthUser> {
  return (await http.post<AuthUser>('/auth/login', { body: request })).data;
}

/** API-16 로그아웃(204). */
export function logout(): Promise<void> {
  return http.postNoContent('/auth/logout');
}

/** API-17 로그인 사용자 조회. 앱 시작 시 호출이므로 401은 안내하지 않는다(1.6). */
export async function getMe(): Promise<AuthUser> {
  return (await http.get<AuthUser>('/auth/me', { silentUnauthorized: true })).data;
}

/** API-18 본인 비밀번호 변경. 화면 문구는 응답 message를 쓴다. */
export function changePassword(request: ChangePasswordRequest): Promise<ApiResponse<AuthUser>> {
  return http.put<AuthUser>('/auth/password', { body: request });
}
