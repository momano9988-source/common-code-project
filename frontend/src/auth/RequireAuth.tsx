import Box from '@mui/material/Box';
import CircularProgress from '@mui/material/CircularProgress';
import { Navigate, Outlet } from 'react-router';
import { useAuth } from './AuthContext';

/** 비로그인 → /login. 로그인 상태 확인 중에는 로딩 표시(깜빡임·잘못된 이동 방지). */
export default function RequireAuth() {
  const { state } = useAuth();
  if (state.status === 'loading') {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', p: 6 }}>
        <CircularProgress aria-label="로딩 중" />
      </Box>
    );
  }
  if (state.status === 'unauthenticated') return <Navigate to="/login" replace />;
  return <Outlet />;
}
