import { Navigate, Outlet } from 'react-router';
import { useAuth } from './AuthContext';
import AuthLoading from './AuthLoading';

/** 비로그인 → /login. 로그인 상태 확인 중에는 로딩 표시(깜빡임·잘못된 이동 방지). */
export default function RequireAuth() {
  const { state } = useAuth();
  if (state.status === 'loading') return <AuthLoading />;
  if (state.status === 'unauthenticated') return <Navigate to="/login" replace />;
  return <Outlet />;
}
