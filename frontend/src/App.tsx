import Box from '@mui/material/Box';
import { Outlet } from 'react-router';

/** 모든 화면의 공통 틀. 헤더 등 레이아웃은 TASK-012에서 추가한다. */
export default function App() {
  return (
    <Box component="main" sx={{ p: 3 }}>
      <Outlet />
    </Box>
  );
}
