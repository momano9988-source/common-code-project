import { useQuery } from '@tanstack/react-query';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import CircularProgress from '@mui/material/CircularProgress';
import Dialog from '@mui/material/Dialog';
import DialogActions from '@mui/material/DialogActions';
import DialogContent from '@mui/material/DialogContent';
import DialogTitle from '@mui/material/DialogTitle';
import FormControl from '@mui/material/FormControl';
import FormControlLabel from '@mui/material/FormControlLabel';
import FormHelperText from '@mui/material/FormHelperText';
import FormLabel from '@mui/material/FormLabel';
import Radio from '@mui/material/Radio';
import RadioGroup from '@mui/material/RadioGroup';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { createGroup, getGroup, updateGroup } from '../../api/groups';
import { ApiError } from '../../api/client';
import type { CodeGroup, FieldError, YesNo } from '../../api/types';
import { useFeedback } from '../../components/FeedbackProvider';
import { formatDateTime, formatUser, toUpperCode } from '../../utils/format';
import {
  validateCodeValue,
  validateName,
  validateOptionalText,
  validateSortOrder,
} from '../../utils/validation';

type Field = 'groupCode' | 'groupName' | 'useYn' | 'sortOrder' | 'description' | 'remark';
const FIELDS: Field[] = ['groupCode', 'groupName', 'useYn', 'sortOrder', 'description', 'remark'];

interface FormValues {
  groupCode: string;
  groupName: string;
  useYn: YesNo;
  sortOrder: string;
  description: string;
  remark: string;
}

export type GroupSaveResult =
  | { kind: 'created'; group: CodeGroup; message: string }
  | { kind: 'restored'; group: CodeGroup; message: string }
  | { kind: 'updated'; group: CodeGroup; message: string };

export const GROUP_FORM_MESSAGES = {
  created: '등록되었습니다.',
  updated: '수정되었습니다.',
} as const;

interface GroupFormDialogProps {
  mode: 'create' | 'edit';
  /** 수정 모드의 대상 그룹코드. */
  groupCode?: string;
  onClose: () => void;
  onSaved: (result: GroupSaveResult) => void;
  /** 수정 대상이 이미 삭제되어 없음(404). 안내 후 호출되며 목록 재조회에 쓴다. */
  onGone: (groupCode: string) => void;
}

const INITIAL: FormValues = {
  groupCode: '',
  groupName: '',
  useYn: 'Y', // 기본 "사용"
  sortOrder: '0', // 기본 0
  description: '',
  remark: '',
};

function toValues(group: CodeGroup): FormValues {
  return {
    groupCode: group.groupCode,
    groupName: group.groupName,
    useYn: group.useYn,
    sortOrder: String(group.sortOrder),
    description: group.description ?? '',
    remark: group.remark ?? '',
  };
}

function validateField(field: Field, values: FormValues, mode: 'create' | 'edit'): string | null {
  switch (field) {
    case 'groupCode':
      return mode === 'create' ? validateCodeValue(values.groupCode) : null;
    case 'groupName':
      return validateName(values.groupName);
    case 'sortOrder':
      return validateSortOrder(values.sortOrder);
    case 'description':
      return validateOptionalText(values.description);
    case 'remark':
      return validateOptionalText(values.remark);
    case 'useYn':
      return null;
  }
}

/** SCR-003-P1 그룹코드 등록/수정 모달(SCREEN_DESIGN 7.4). 수정은 열 때 API-02로 최신 값을 조회한다. */
export default function GroupFormDialog({
  mode,
  groupCode,
  onClose,
  onSaved,
  onGone,
}: GroupFormDialogProps) {
  const { showApiError } = useFeedback();
  const edit = mode === 'edit';

  const latest = useQuery({
    queryKey: ['group', groupCode],
    queryFn: () => getGroup(groupCode ?? ''),
    enabled: edit,
    gcTime: 0, // 열 때마다 최신 조회
  });

  const loadError = latest.error;
  useEffect(() => {
    if (!loadError) return;
    // 5xx는 공통 처리가 안내했다. 404(삭제됨) 등은 여기서 안내하고 목록을 다시 조회하게 한다.
    if (loadError instanceof ApiError && loadError.handled) onClose();
    else {
      showApiError(loadError);
      onGone(groupCode ?? '');
    }
  }, [loadError, groupCode, showApiError, onGone, onClose]);

  return (
    <Dialog open onClose={onClose} fullWidth maxWidth="sm" aria-labelledby="group-form-title">
      <DialogTitle id="group-form-title">{edit ? '그룹코드 수정' : '그룹코드 등록'}</DialogTitle>
      {edit && !latest.data ? (
        <DialogContent>
          {latest.isError ? (
            <Typography color="error">그룹코드를 불러오지 못했습니다.</Typography>
          ) : (
            <Box sx={{ display: 'flex', justifyContent: 'center', p: 3 }}>
              <CircularProgress aria-label="불러오는 중" />
            </Box>
          )}
        </DialogContent>
      ) : (
        <GroupFormBody
          mode={mode}
          group={latest.data}
          onClose={onClose}
          onSaved={onSaved}
          onGone={onGone}
        />
      )}
    </Dialog>
  );
}

interface BodyProps {
  mode: 'create' | 'edit';
  group?: CodeGroup;
  onClose: () => void;
  onSaved: (result: GroupSaveResult) => void;
  onGone: (groupCode: string) => void;
}

function GroupFormBody({ mode, group, onClose, onSaved, onGone }: BodyProps) {
  const { showApiError } = useFeedback();
  const [values, setValues] = useState<FormValues>(group ? toValues(group) : INITIAL);
  // 입력란을 벗어났거나 제출을 시도한 뒤부터 즉시 검증 결과를 보인다(TASK-013과 같은 시점 — RV-010).
  const [touched, setTouched] = useState<Partial<Record<Field, boolean>>>({});
  const [serverErrors, setServerErrors] = useState<Partial<Record<Field, string>>>({});
  const [submitting, setSubmitting] = useState(false);
  const edit = mode === 'edit';

  function errorOf(field: Field): string | undefined {
    if (serverErrors[field]) return serverErrors[field];
    if (!touched[field]) return undefined;
    return validateField(field, values, mode) ?? undefined;
  }

  function change<K extends Field>(field: K, value: FormValues[K]) {
    setValues((prev) => ({ ...prev, [field]: value }));
    setServerErrors((prev) => ({ ...prev, [field]: undefined }));
  }

  function blur(field: Field) {
    setTouched((prev) => ({ ...prev, [field]: true }));
  }

  function applyFieldErrors(fieldErrors: FieldError[] | null) {
    const next: Partial<Record<Field, string>> = {};
    for (const fe of fieldErrors ?? []) {
      if ((FIELDS as string[]).includes(fe.field)) next[fe.field as Field] = fe.reason;
    }
    setServerErrors(next);
  }

  async function submit() {
    if (submitting) return;
    setTouched(Object.fromEntries(FIELDS.map((f) => [f, true])));
    setServerErrors({});
    if (FIELDS.some((field) => validateField(field, values, mode) !== null)) return;

    const sortText = values.sortOrder.trim();
    const common = {
      groupName: values.groupName.trim(),
      description: values.description.trim() === '' ? null : values.description.trim(),
      useYn: values.useYn,
      sortOrder: sortText === '' ? null : Number(sortText),
      remark: values.remark.trim() === '' ? null : values.remark.trim(),
    };

    setSubmitting(true);
    try {
      if (edit && group) {
        const response = await updateGroup(group.groupCode, common);
        onSaved({
          kind: 'updated',
          group: response.data,
          message: response.message || GROUP_FORM_MESSAGES.updated,
        });
      } else {
        const response = await createGroup({ groupCode: toUpperCode(values.groupCode), ...common });
        const { restored, group: saved } = response.data;
        onSaved(
          restored
            ? { kind: 'restored', group: saved, message: response.message ?? '' }
            : {
                kind: 'created',
                group: saved,
                message: response.message || GROUP_FORM_MESSAGES.created,
              },
        );
      }
    } catch (error) {
      if (error instanceof ApiError && error.code === 'GROUP_CODE_DUPLICATE') {
        setServerErrors({ groupCode: error.message });
      } else if (error instanceof ApiError && error.code === 'VALIDATION_FAILED') {
        applyFieldErrors(error.fieldErrors);
      } else if (group && error instanceof ApiError && error.code === 'GROUP_NOT_FOUND') {
        // 저장 시점에 대상이 삭제됨: 안내 후 목록 재조회(7.4).
        showApiError(error);
        onGone(group.groupCode);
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
    <Box component="form" noValidate onSubmit={handleSubmit}>
      <DialogContent sx={{ display: 'flex', flexDirection: 'column', gap: 2, pt: 1 }}>
        <TextField
          label="그룹코드"
          required
          value={values.groupCode}
          onChange={(e) => change('groupCode', e.target.value.toUpperCase())}
          onBlur={() => blur('groupCode')}
          error={Boolean(errorOf('groupCode'))}
          helperText={errorOf('groupCode')}
          slotProps={{ htmlInput: { readOnly: edit } }}
          autoFocus={!edit}
          fullWidth
        />
        <TextField
          label="그룹코드명"
          required
          value={values.groupName}
          onChange={(e) => change('groupName', e.target.value)}
          onBlur={() => blur('groupName')}
          error={Boolean(errorOf('groupName'))}
          helperText={errorOf('groupName')}
          autoFocus={edit}
          fullWidth
        />
        <FormControl error={Boolean(errorOf('useYn'))}>
          <FormLabel id="group-use-yn-label" required>
            사용여부
          </FormLabel>
          <RadioGroup
            row
            aria-labelledby="group-use-yn-label"
            value={values.useYn}
            onChange={(e) => change('useYn', e.target.value === 'N' ? 'N' : 'Y')}
          >
            <FormControlLabel value="Y" control={<Radio />} label="사용" />
            <FormControlLabel value="N" control={<Radio />} label="미사용" />
          </RadioGroup>
          {errorOf('useYn') && <FormHelperText>{errorOf('useYn')}</FormHelperText>}
        </FormControl>
        <TextField
          label="정렬순서"
          value={values.sortOrder}
          onChange={(e) => change('sortOrder', e.target.value)}
          onBlur={() => blur('sortOrder')}
          error={Boolean(errorOf('sortOrder'))}
          helperText={errorOf('sortOrder') ?? '0~9999'}
          slotProps={{ htmlInput: { inputMode: 'numeric' } }}
          fullWidth
        />
        <TextField
          label="설명"
          value={values.description}
          onChange={(e) => change('description', e.target.value)}
          onBlur={() => blur('description')}
          error={Boolean(errorOf('description'))}
          helperText={errorOf('description')}
          fullWidth
        />
        <TextField
          label="비고"
          value={values.remark}
          onChange={(e) => change('remark', e.target.value)}
          onBlur={() => blur('remark')}
          error={Boolean(errorOf('remark'))}
          helperText={errorOf('remark')}
          fullWidth
        />
        {edit && group && (
          <Typography variant="body2" color="text.secondary" data-testid="audit-info">
            등록 {formatUser(group.createdBy)} {formatDateTime(group.createdAt)} / 수정{' '}
            {formatUser(group.updatedBy)} {formatDateTime(group.updatedAt)}
          </Typography>
        )}
      </DialogContent>
      <DialogActions>
        <Button type="button" onClick={onClose} disabled={submitting}>
          취소
        </Button>
        <Button type="submit" variant="contained" disabled={submitting}>
          저장
        </Button>
      </DialogActions>
    </Box>
  );
}
