import Box from '@mui/material/Box';
import { Outlet, useNavigate } from 'react-router';
import ApiErrorBridge from './components/ApiErrorBridge';
import AppHeader, { type AppHeaderMode } from './components/AppHeader';
import { FeedbackProvider } from './components/FeedbackProvider';
import { AuthProvider, useAuth } from './auth/AuthContext';

function Layout() {
  const { state, logout } = useAuth();
  const navigate = useNavigate();

  let mode: AppHeaderMode = 'anonymous';
  let loginId: string | undefined;
  if (state.status === 'authenticated') {
    loginId = state.user.loginId;
    mode = state.user.passwordChangeRequired ? 'passwordChange' : 'full';
  }

  async function handleLogout() {
    try {
      await logout();
    } catch {
      // 오류 안내는 api/client의 공통 처리가 한다. 어떤 경우에도 로그인 화면으로 이동한다.
    }
    await navigate('/login', { replace: true });
  }

  return (
    <>
      <AppHeader mode={mode} loginId={loginId} onLogout={() => void handleLogout()} />
      <Box component="main" sx={{ p: 3 }}>
        <Outlet />
      </Box>
    </>
  );
}

/** 모든 화면의 공통 틀: 피드백(스낵바·오류 대화상자), 인증 상태, 헤더. */
export default function App() {
  return (
    <FeedbackProvider>
      <AuthProvider>
        <ApiErrorBridge />
        <Layout />
      </AuthProvider>
    </FeedbackProvider>
  );
}
