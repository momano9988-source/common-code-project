import Box from '@mui/material/Box';
import CircularProgress from '@mui/material/CircularProgress';

/** 로그인 상태(API-17) 확인 중 표시. 이 동안 라우트 가드는 이동하지 않는다. */
export default function AuthLoading() {
  return (
    <Box sx={{ display: 'flex', justifyContent: 'center', p: 6 }}>
      <CircularProgress aria-label="로딩 중" />
    </Box>
  );
}
