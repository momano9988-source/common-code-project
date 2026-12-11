import Alert from '@mui/material/Alert';
import Snackbar from '@mui/material/Snackbar';

interface MessageSnackbarProps {
  open: boolean;
  message: string;
  severity?: 'success' | 'info' | 'warning' | 'error';
  onClose: () => void;
}

/** 처리 결과 안내(화면 하단 알림, SCREEN_DESIGN 3절). */
export default function MessageSnackbar({
  open,
  message,
  severity = 'success',
  onClose,
}: MessageSnackbarProps) {
  return (
    <Snackbar
      open={open}
      autoHideDuration={4000}
      onClose={(_event, reason) => {
        if (reason !== 'clickaway') onClose();
      }}
      anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}
    >
      <Alert severity={severity} variant="filled" onClose={onClose}>
        {message}
      </Alert>
    </Snackbar>
  );
}
