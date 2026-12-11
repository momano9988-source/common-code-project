import { Navigate, Outlet } from 'react-router';
import { useAuth } from './AuthContext';

/** 비밀번호 변경 필요 상태에서는 다른 주소 직접 입력도 /password-change로 되돌린다(DEC-028 ②). RequireAuth 안쪽에서 쓴다. */
export default function RequirePasswordChanged() {
  const { state } = useAuth();
  if (state.status === 'authenticated' && state.user.passwordChangeRequired) {
    return <Navigate to="/password-change" replace />;
  }
  return <Outlet />;
}
