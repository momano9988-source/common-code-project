import { Navigate, Outlet } from 'react-router';
import { useAuth } from './AuthContext';
import AuthLoading from './AuthLoading';

/**
 * /login 전용 가드(DEC-046). 이미 로그인한 상태면 로그인 화면을 보여주지 않고
 * 변경 필요 → /password-change, 아니면 /codes로 이동한다(안내 문구 없음, replace).
 * 로그인 성공 직후의 이동(SCR-002/SCR-003 분기)도 이 규칙이 맡는다.
 */
export default function RedirectIfAuthenticated() {
  const { state } = useAuth();
  if (state.status === 'loading') return <AuthLoading />;
  if (state.status === 'authenticated') {
    return (
      <Navigate to={state.user.passwordChangeRequired ? '/password-change' : '/codes'} replace />
    );
  }
  return <Outlet />;
}
