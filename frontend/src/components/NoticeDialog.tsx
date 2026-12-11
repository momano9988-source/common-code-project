import Button from '@mui/material/Button';
import Dialog from '@mui/material/Dialog';
import DialogActions from '@mui/material/DialogActions';
import DialogContent from '@mui/material/DialogContent';
import DialogContentText from '@mui/material/DialogContentText';
import DialogTitle from '@mui/material/DialogTitle';

interface NoticeDialogProps {
  open: boolean;
  title: string;
  message: string;
  onClose: () => void;
}

/** 안내 문구와 [확인]만 있는 대화상자(재등록 복원 안내 등). 닫을 때 후속 동작(재조회)을 연결한다. */
export default function NoticeDialog({ open, title, message, onClose }: NoticeDialogProps) {
  return (
    <Dialog open={open} onClose={onClose} aria-labelledby="notice-dialog-title">
      <DialogTitle id="notice-dialog-title">{title}</DialogTitle>
      <DialogContent>
        <DialogContentText>{message}</DialogContentText>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} variant="contained" autoFocus>
          확인
        </Button>
      </DialogActions>
    </Dialog>
  );
}
