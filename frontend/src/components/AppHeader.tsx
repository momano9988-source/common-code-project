import AppBar from '@mui/material/AppBar';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Toolbar from '@mui/material/Toolbar';
import Typography from '@mui/material/Typography';
import { NavLink } from 'react-router';

/**
 * SCREEN_DESIGN 3절.
 * anonymous: 시스템명만(SCR-001) / passwordChange: 시스템명 + [로그아웃](SCR-002) / full: 메뉴·사용자·[로그아웃]
 */
export type AppHeaderMode = 'anonymous' | 'passwordChange' | 'full';

interface AppHeaderProps {
  mode: AppHeaderMode;
  loginId?: string;
  onLogout: () => void;
}

export const SYSTEM_NAME = '공통코드 관리 시스템';

export default function AppHeader({ mode, loginId, onLogout }: AppHeaderProps) {
  return (
    <AppBar position="static" component="header">
      <Toolbar>
        <Typography variant="h6" component="div" sx={{ mr: 4 }}>
          {SYSTEM_NAME}
        </Typography>
        {mode === 'full' && (
          <Box component="nav" aria-label="주 메뉴" sx={{ display: 'flex', gap: 1 }}>
            <Button
              color="inherit"
              component={NavLink}
              to="/codes"
              sx={{ '&.active': { bgcolor: 'rgba(255,255,255,0.2)' } }}
            >
              공통코드 관리
            </Button>
            <Button
              color="inherit"
              component={NavLink}
              to="/accounts"
              sx={{ '&.active': { bgcolor: 'rgba(255,255,255,0.2)' } }}
            >
              계정 관리
            </Button>
          </Box>
        )}
        <Box sx={{ flexGrow: 1 }} />
        {mode === 'full' && loginId && (
          <Typography component="span" sx={{ mr: 2 }}>
            {loginId} 님
          </Typography>
        )}
        {mode !== 'anonymous' && (
          <Button color="inherit" variant="outlined" onClick={onLogout}>
            로그아웃
          </Button>
        )}
      </Toolbar>
    </AppBar>
  );
}
