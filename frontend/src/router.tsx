import { Navigate, type RouteObject } from 'react-router';
import App from './App';
import RedirectIfAuthenticated from './auth/RedirectIfAuthenticated';
import RequireAuth from './auth/RequireAuth';
import RequirePasswordChangePending from './auth/RequirePasswordChangePending';
import RequirePasswordChanged from './auth/RequirePasswordChanged';
import AccountManagementPage from './pages/AccountManagementPage';
import CodeManagementPage from './pages/CodeManagementPage';
import LoginPage from './pages/LoginPage';
import PasswordChangePage from './pages/PasswordChangePage';

export const routes: RouteObject[] = [
  {
    element: <App />,
    children: [
      {
        // 로그인 상태면 /login을 보여주지 않는다(DEC-046)
        element: <RedirectIfAuthenticated />,
        children: [{ path: '/login', element: <LoginPage /> }],
      },
      {
        // 로그인 필요
        element: <RequireAuth />,
        children: [
          {
            // 변경 불필요 상태에서는 SCR-002를 보여주지 않는다(DEC-046)
            element: <RequirePasswordChangePending />,
            children: [{ path: '/password-change', element: <PasswordChangePage /> }],
          },
          {
            // 비밀번호 변경 필요 상태에서는 접근 불가(DEC-028 ②)
            element: <RequirePasswordChanged />,
            children: [
              { path: '/codes', element: <CodeManagementPage /> },
              { path: '/accounts', element: <AccountManagementPage /> },
            ],
          },
        ],
      },
      { path: '/', element: <Navigate to="/codes" replace /> },
      { path: '*', element: <Navigate to="/" replace /> },
    ],
  },
];
