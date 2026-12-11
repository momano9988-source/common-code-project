import Button from '@mui/material/Button';
import Dialog from '@mui/material/Dialog';
import DialogActions from '@mui/material/DialogActions';
import DialogContent from '@mui/material/DialogContent';
import DialogContentText from '@mui/material/DialogContentText';
import DialogTitle from '@mui/material/DialogTitle';
import List from '@mui/material/List';
import ListItem from '@mui/material/ListItem';
import ListItemText from '@mui/material/ListItemText';
import type { ErrorDetail } from '../api/types';

interface ErrorDialogProps {
  open: boolean;
  title?: string;
  message: string;
  /** 일괄 복원 실패 대상 목록(API_SPEC 5.3·5.4). */
  details?: ErrorDetail[] | null;
  onClose: () => void;
}

function detailTarget(detail: ErrorDetail): string {
  return detail.detailCode ? `${detail.groupCode} / ${detail.detailCode}` : detail.groupCode;
}

/** 오류 `message`와 선택적 `details` 목록을 보여 주는 대화상자. */
export default function ErrorDialog({
  open,
  title = '오류',
  message,
  details,
  onClose,
}: ErrorDialogProps) {
  return (
    <Dialog open={open} onClose={onClose} aria-labelledby="error-dialog-title">
      <DialogTitle id="error-dialog-title">{title}</DialogTitle>
      <DialogContent>
        <DialogContentText>{message}</DialogContentText>
        {details && details.length > 0 && (
          <List dense aria-label="상세 내역">
            {details.map((detail) => (
              <ListItem key={detailTarget(detail)} disableGutters>
                <ListItemText primary={detailTarget(detail)} secondary={detail.reason} />
              </ListItem>
            ))}
          </List>
        )}
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} autoFocus>
          확인
        </Button>
      </DialogActions>
    </Dialog>
  );
}
