import { Navigate, type RouteObject } from 'react-router';
import App from './App';
import AccountManagementPage from './pages/AccountManagementPage';
import CodeManagementPage from './pages/CodeManagementPage';
import LoginPage from './pages/LoginPage';
import PasswordChangePage from './pages/PasswordChangePage';

export const routes: RouteObject[] = [
  {
    element: <App />,
    children: [
      { path: '/', element: <Navigate to="/codes" replace /> },
      { path: '/login', element: <LoginPage /> },
      { path: '/password-change', element: <PasswordChangePage /> },
      { path: '/codes', element: <CodeManagementPage /> },
      { path: '/accounts', element: <AccountManagementPage /> },
      { path: '*', element: <Navigate to="/" replace /> },
    ],
  },
];
