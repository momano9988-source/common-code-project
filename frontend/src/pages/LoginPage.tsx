import Alert from '@mui/material/Alert';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Paper from '@mui/material/Paper';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useState } from 'react';
import type { FormEvent } from 'react';
import { useNavigate } from 'react-router';
import { ApiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { useFeedback } from '../components/FeedbackProvider';
import { toLoginId } from '../utils/format';

export const LOGIN_MESSAGES = {
  loginIdRequired: '아이디를 입력하세요.',
  passwordRequired: '비밀번호를 입력하세요.',
} as const;

interface FieldMessages {
  loginId?: string;
  password?: string;
}

/** SCR-001 로그인(SCREEN_DESIGN 5절, API-15). 회원가입·비밀번호 찾기 링크 없음(DEC-021, DEC-023). */
export default function LoginPage() {
  const { login } = useAuth();
  const { showApiError } = useFeedback();
  const navigate = useNavigate();

  const [loginId, setLoginId] = useState('');
  const [password, setPassword] = useState('');
  const [fieldMessages, setFieldMessages] = useState<FieldMessages>({});
  const [failure, setFailure] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function submit() {
    if (submitting) return;
    const messages: FieldMessages = {};
    if (toLoginId(loginId) === '') messages.loginId = LOGIN_MESSAGES.loginIdRequired;
    if (password === '') messages.password = LOGIN_MESSAGES.passwordRequired;
    setFieldMessages(messages);
    setFailure(null);
    if (messages.loginId || messages.password) return;

    setSubmitting(true);
    try {
      const user = await login({ loginId, password });
      // 성공: 변경 필요 여부로 SCR-002 또는 SCR-003 분기(SCREEN_DESIGN 4절).
      await navigate(user.passwordChangeRequired ? '/password-change' : '/codes', {
        replace: true,
      });
    } catch (error) {
      setPassword('');
      if (error instanceof ApiError && error.code === 'AUTH_LOGIN_FAILED') {
        // 공통 처리 대상이 아니다(API_SPEC 1.6). 아이디·비밀번호 구분 없이 같은 문구.
        setFailure(error.message);
      } else if (error instanceof ApiError && error.code === 'VALIDATION_FAILED') {
        const next: FieldMessages = {};
        for (const fe of error.fieldErrors ?? []) {
          if (fe.field === 'loginId') next.loginId = fe.reason;
          if (fe.field === 'password') next.password = fe.reason;
        }
        setFieldMessages(next);
      } else {
        showApiError(error);
      }
    } finally {
      setSubmitting(false);
    }
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    void submit();
  }

  return (
    <Box sx={{ display: 'flex', justifyContent: 'center', pt: 6 }}>
      <Paper component="section" sx={{ p: 4, width: 400, maxWidth: '100%' }}>
        <Typography variant="h5" component="h1" gutterBottom>
          로그인
        </Typography>
        <Box
          component="form"
          noValidate
          onSubmit={handleSubmit}
          sx={{ display: 'flex', flexDirection: 'column', gap: 2 }}
        >
          <TextField
            label="아이디"
            value={loginId}
            onChange={(e) => {
              setLoginId(e.target.value);
              setFieldMessages((prev) => ({ ...prev, loginId: undefined }));
            }}
            error={Boolean(fieldMessages.loginId)}
            helperText={fieldMessages.loginId}
            autoComplete="username"
            autoFocus
            fullWidth
          />
          <TextField
            label="비밀번호"
            type="password"
            value={password}
            onChange={(e) => {
              setPassword(e.target.value);
              setFieldMessages((prev) => ({ ...prev, password: undefined }));
            }}
            error={Boolean(fieldMessages.password)}
            helperText={fieldMessages.password}
            autoComplete="current-password"
            fullWidth
          />
          {failure && <Alert severity="error">{failure}</Alert>}
          <Button type="submit" variant="contained" disabled={submitting}>
            로그인
          </Button>
        </Box>
      </Paper>
    </Box>
  );
}
