import { Navigate, Outlet } from 'react-router';
import { useAuth } from './AuthContext';

/**
 * /password-change 전용 가드(DEC-046). 변경 불필요 상태면 /codes로 이동한다(안내 문구 없음, replace).
 * 변경 성공으로 상태가 바뀌었을 때의 /codes 이동도 이 규칙이 맡는다. RequireAuth 안쪽에서 쓴다.
 */
export default function RequirePasswordChangePending() {
  const { state } = useAuth();
  if (state.status === 'authenticated' && !state.user.passwordChangeRequired) {
    return <Navigate to="/codes" replace />;
  }
  return <Outlet />;
}
