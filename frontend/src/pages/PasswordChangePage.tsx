import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Paper from '@mui/material/Paper';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useState } from 'react';
import type { FormEvent } from 'react';
import { changePassword } from '../api/auth';
import { ApiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { useFeedback } from '../components/FeedbackProvider';
import { MESSAGES, validatePassword } from '../utils/validation';

export const PASSWORD_CHANGE_MESSAGES = {
  guide: '비밀번호를 변경해야 이용할 수 있습니다.',
  hint: '영문과 숫자를 포함하여 8~64자 (영문·숫자·특수문자만, 공백 불가)',
  mismatch: '새 비밀번호가 일치하지 않습니다.',
  sameAsCurrent: '현재 비밀번호와 다른 비밀번호를 입력하세요.',
  changed: '비밀번호가 변경되었습니다.',
} as const;

type Field = 'current' | 'next' | 'confirm';

/** 화면 즉시 검증(SCREEN_DESIGN 6절). 오류가 없으면 null. */
function validateField(field: Field, values: Record<Field, string>): string | null {
  switch (field) {
    case 'current':
      return values.current === '' ? MESSAGES.required : null;
    case 'next': {
      const rule = validatePassword(values.next);
      if (rule) return rule;
      return values.current !== '' && values.next === values.current
        ? PASSWORD_CHANGE_MESSAGES.sameAsCurrent
        : null;
    }
    case 'confirm':
      if (values.confirm === '') return MESSAGES.required;
      return values.confirm === values.next ? null : PASSWORD_CHANGE_MESSAGES.mismatch;
  }
}

const FIELDS: Field[] = ['current', 'next', 'confirm'];

/** SCR-002 비밀번호 변경 — 변경 강제(SCREEN_DESIGN 6절, API-18). */
export default function PasswordChangePage() {
  const { setUser } = useAuth();
  const { notify, showApiError } = useFeedback();

  const [values, setValues] = useState<Record<Field, string>>({
    current: '',
    next: '',
    confirm: '',
  });
  // 입력란을 벗어났거나 제출을 시도한 뒤부터 즉시 검증 결과를 보인다.
  const [touched, setTouched] = useState<Record<Field, boolean>>({
    current: false,
    next: false,
    confirm: false,
  });
  // 서버가 돌려준 입력란별 오류. 해당 입력란을 고치면 지운다.
  const [serverErrors, setServerErrors] = useState<Partial<Record<Field, string>>>({});
  const [submitting, setSubmitting] = useState(false);

  function errorOf(field: Field): string | undefined {
    if (serverErrors[field]) return serverErrors[field];
    if (!touched[field]) return undefined;
    return validateField(field, values) ?? undefined;
  }

  function change(field: Field, value: string) {
    setValues((prev) => ({ ...prev, [field]: value }));
    setServerErrors((prev) => ({ ...prev, [field]: undefined }));
  }

  function blur(field: Field) {
    setTouched((prev) => ({ ...prev, [field]: true }));
  }

  async function submit() {
    if (submitting) return;
    setTouched({ current: true, next: true, confirm: true });
    setServerErrors({});
    if (FIELDS.some((field) => validateField(field, values) !== null)) return;

    setSubmitting(true);
    try {
      const response = await changePassword({
        currentPassword: values.current,
        newPassword: values.next,
      });
      notify(response.message || PASSWORD_CHANGE_MESSAGES.changed);
      // 상태가 "변경 불필요"가 되면 라우트 가드(RequirePasswordChangePending)가 /codes로 replace 이동한다
      // (DEC-046). 여기서 따로 이동하지 않아 스낵바·이동이 한 번씩만 일어난다.
      setUser(response.data);
    } catch (error) {
      if (error instanceof ApiError && error.code === 'AUTH_CURRENT_PASSWORD_MISMATCH') {
        setServerErrors({ current: error.message });
      } else if (error instanceof ApiError && error.code === 'AUTH_PASSWORD_SAME_AS_CURRENT') {
        setServerErrors({ next: error.message });
      } else if (error instanceof ApiError && error.code === 'VALIDATION_FAILED') {
        const next: Partial<Record<Field, string>> = {};
        for (const fe of error.fieldErrors ?? []) {
          if (fe.field === 'currentPassword') next.current = fe.reason;
          if (fe.field === 'newPassword') next.next = fe.reason;
        }
        setServerErrors(next);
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
    <Box sx={{ display: 'flex', justifyContent: 'center', pt: 4 }}>
      <Paper component="section" sx={{ p: 4, width: 480, maxWidth: '100%' }}>
        <Typography variant="h5" component="h1" gutterBottom>
          비밀번호 변경
        </Typography>
        <Typography sx={{ mb: 2 }}>{PASSWORD_CHANGE_MESSAGES.guide}</Typography>
        <Box
          component="form"
          noValidate
          onSubmit={handleSubmit}
          sx={{ display: 'flex', flexDirection: 'column', gap: 2 }}
        >
          <TextField
            label="현재 비밀번호"
            type="password"
            value={values.current}
            onChange={(e) => change('current', e.target.value)}
            onBlur={() => blur('current')}
            error={Boolean(errorOf('current'))}
            helperText={errorOf('current')}
            autoComplete="current-password"
            autoFocus
            fullWidth
          />
          <TextField
            label="새 비밀번호"
            type="password"
            value={values.next}
            onChange={(e) => change('next', e.target.value)}
            onBlur={() => blur('next')}
            error={Boolean(errorOf('next'))}
            helperText={errorOf('next')}
            autoComplete="new-password"
            fullWidth
          />
          <TextField
            label="새 비밀번호 확인"
            type="password"
            value={values.confirm}
            onChange={(e) => change('confirm', e.target.value)}
            onBlur={() => blur('confirm')}
            error={Boolean(errorOf('confirm'))}
            helperText={errorOf('confirm')}
            autoComplete="new-password"
            fullWidth
          />
          <Typography variant="body2" color="text.secondary">
            * {PASSWORD_CHANGE_MESSAGES.hint}
          </Typography>
          <Box sx={{ display: 'flex', justifyContent: 'flex-end' }}>
            <Button type="submit" variant="contained" disabled={submitting}>
              변경
            </Button>
          </Box>
        </Box>
      </Paper>
    </Box>
  );
}
