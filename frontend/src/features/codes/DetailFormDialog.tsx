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
import { ApiError } from '../../api/client';
import { createDetail, getDetail, updateDetail } from '../../api/details';
import type { CodeDetail, FieldError, YesNo } from '../../api/types';
import { useFeedback } from '../../components/FeedbackProvider';
import { formatDateTime, formatUser, toUpperCode } from '../../utils/format';
import {
  validateCodeValue,
  validateName,
  validateOptionalText,
  validateSortOrder,
} from '../../utils/validation';

type Field = 'detailCode' | 'detailName' | 'useYn' | 'sortOrder' | 'description' | 'remark';
const FIELDS: Field[] = ['detailCode', 'detailName', 'useYn', 'sortOrder', 'description', 'remark'];

interface FormValues {
  detailCode: string;
  detailName: string;
  useYn: YesNo;
  sortOrder: string;
  description: string;
  remark: string;
}

export type DetailSaveResult =
  | { kind: 'created'; detail: CodeDetail; message: string }
  | { kind: 'restored'; detail: CodeDetail; message: string }
  | { kind: 'updated'; detail: CodeDetail; message: string };

/** 저장·조회 시점에 대상이 없음(404). 소속 그룹이 없는지, 상세만 없는지에 따라 후속 처리가 다르다. */
export type DetailGone = 'GROUP_NOT_FOUND' | 'DETAIL_NOT_FOUND';

export const DETAIL_FORM_MESSAGES = {
  created: '등록되었습니다.',
  updated: '수정되었습니다.',
} as const;

interface DetailFormDialogProps {
  mode: 'create' | 'edit';
  groupCode: string;
  groupName: string;
  /** 수정 모드의 대상 상세코드. */
  detailCode?: string;
  onClose: () => void;
  onSaved: (result: DetailSaveResult) => void;
  /** 대상이 이미 삭제되어 없음(404). 안내 후 호출되며 재조회·선택 해제에 쓴다. */
  onGone: (reason: DetailGone) => void;
}

const INITIAL: FormValues = {
  detailCode: '',
  detailName: '',
  useYn: 'Y', // 기본 "사용"
  sortOrder: '0', // 기본 0
  description: '',
  remark: '',
};

function toValues(detail: CodeDetail): FormValues {
  return {
    detailCode: detail.detailCode,
    detailName: detail.detailName,
    useYn: detail.useYn,
    sortOrder: String(detail.sortOrder),
    description: detail.description ?? '',
    remark: detail.remark ?? '',
  };
}

function validateField(field: Field, values: FormValues, mode: 'create' | 'edit'): string | null {
  switch (field) {
    case 'detailCode':
      return mode === 'create' ? validateCodeValue(values.detailCode) : null;
    case 'detailName':
      return validateName(values.detailName);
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

function goneReason(error: unknown): DetailGone | null {
  if (error instanceof ApiError && error.code === 'GROUP_NOT_FOUND') return 'GROUP_NOT_FOUND';
  if (error instanceof ApiError && error.code === 'DETAIL_NOT_FOUND') return 'DETAIL_NOT_FOUND';
  return null;
}

/** SCR-003-P2 상세코드 등록/수정 모달(SCREEN_DESIGN 7.4). 수정은 열 때 API-07로 최신 값을 조회한다. */
export default function DetailFormDialog({
  mode,
  groupCode,
  groupName,
  detailCode,
  onClose,
  onSaved,
  onGone,
}: DetailFormDialogProps) {
  const { showApiError } = useFeedback();
  const edit = mode === 'edit';

  const latest = useQuery({
    queryKey: ['detail', groupCode, detailCode],
    queryFn: () => getDetail(groupCode, detailCode ?? ''),
    enabled: edit,
    gcTime: 0, // 열 때마다 최신 조회
  });

  const loadError = latest.error;
  useEffect(() => {
    if (!loadError) return;
    // 5xx는 공통 처리가 안내했다. 404(삭제됨) 등은 여기서 안내하고 목록을 다시 조회하게 한다.
    if (loadError instanceof ApiError && loadError.handled) {
      onClose();
      return;
    }
    showApiError(loadError);
    onGone(goneReason(loadError) ?? 'DETAIL_NOT_FOUND');
  }, [loadError, showApiError, onGone, onClose]);

  return (
    <Dialog open onClose={onClose} fullWidth maxWidth="sm" aria-labelledby="detail-form-title">
      <DialogTitle id="detail-form-title">{edit ? '상세코드 수정' : '상세코드 등록'}</DialogTitle>
      {edit && !latest.data ? (
        <DialogContent>
          {latest.isError ? (
            <Typography color="error">상세코드를 불러오지 못했습니다.</Typography>
          ) : (
            <Box sx={{ display: 'flex', justifyContent: 'center', p: 3 }}>
              <CircularProgress aria-label="불러오는 중" />
            </Box>
          )}
        </DialogContent>
      ) : (
        <DetailFormBody
          mode={mode}
          groupCode={groupCode}
          groupName={groupName}
          detail={latest.data}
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
  groupCode: string;
  groupName: string;
  detail?: CodeDetail;
  onClose: () => void;
  onSaved: (result: DetailSaveResult) => void;
  onGone: (reason: DetailGone) => void;
}

function DetailFormBody({
  mode,
  groupCode,
  groupName,
  detail,
  onClose,
  onSaved,
  onGone,
}: BodyProps) {
  const { showApiError } = useFeedback();
  const [values, setValues] = useState<FormValues>(detail ? toValues(detail) : INITIAL);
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
      detailName: values.detailName.trim(),
      description: values.description.trim() === '' ? null : values.description.trim(),
      useYn: values.useYn,
      sortOrder: sortText === '' ? null : Number(sortText),
      remark: values.remark.trim() === '' ? null : values.remark.trim(),
    };

    setSubmitting(true);
    try {
      if (edit && detail) {
        const response = await updateDetail(groupCode, detail.detailCode, common);
        onSaved({
          kind: 'updated',
          detail: response.data,
          message: response.message || DETAIL_FORM_MESSAGES.updated,
        });
      } else {
        const response = await createDetail(groupCode, {
          detailCode: toUpperCode(values.detailCode),
          ...common,
        });
        const { restored, detail: saved } = response.data;
        onSaved(
          restored
            ? { kind: 'restored', detail: saved, message: response.message ?? '' }
            : {
                kind: 'created',
                detail: saved,
                message: response.message || DETAIL_FORM_MESSAGES.created,
              },
        );
      }
    } catch (error) {
      const gone = goneReason(error);
      if (error instanceof ApiError && error.code === 'DETAIL_CODE_DUPLICATE') {
        setServerErrors({ detailCode: error.message });
      } else if (error instanceof ApiError && error.code === 'VALIDATION_FAILED') {
        applyFieldErrors(error.fieldErrors);
      } else if (gone) {
        // 저장 시점에 그룹 또는 상세가 삭제됨: 안내 후 재조회(7.4).
        showApiError(error);
        onGone(gone);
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
        <Typography data-testid="detail-form-group">
          그룹코드: {groupCode} ({groupName})
        </Typography>
        <TextField
          label="상세코드"
          required
          value={values.detailCode}
          onChange={(e) => change('detailCode', e.target.value.toUpperCase())}
          onBlur={() => blur('detailCode')}
          error={Boolean(errorOf('detailCode'))}
          helperText={errorOf('detailCode')}
          slotProps={{ htmlInput: { readOnly: edit } }}
          autoFocus={!edit}
          fullWidth
        />
        <TextField
          label="상세코드명"
          required
          value={values.detailName}
          onChange={(e) => change('detailName', e.target.value)}
          onBlur={() => blur('detailName')}
          error={Boolean(errorOf('detailName'))}
          helperText={errorOf('detailName')}
          autoFocus={edit}
          fullWidth
        />
        <FormControl error={Boolean(errorOf('useYn'))}>
          <FormLabel id="detail-use-yn-label" required>
            사용여부
          </FormLabel>
          <RadioGroup
            row
            aria-labelledby="detail-use-yn-label"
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
        {edit && detail && (
          <Typography variant="body2" color="text.secondary" data-testid="audit-info">
            등록 {formatUser(detail.createdBy)} {formatDateTime(detail.createdAt)} / 수정{' '}
            {formatUser(detail.updatedBy)} {formatDateTime(detail.updatedAt)}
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
