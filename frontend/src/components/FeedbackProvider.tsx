import { createContext, useCallback, useContext, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { ApiError } from '../api/client';
import type { ErrorDetail } from '../api/types';
import ErrorDialog from './ErrorDialog';
import MessageSnackbar from './MessageSnackbar';

interface SnackbarState {
  message: string;
  severity: 'success' | 'info' | 'warning' | 'error';
}

interface ErrorState {
  title?: string;
  message: string;
  details?: ErrorDetail[] | null;
}

export interface FeedbackContextValue {
  /** 처리 결과 안내(스낵바). */
  notify: (message: string, severity?: SnackbarState['severity']) => void;
  /** 오류 대화상자. */
  showError: (
    message: string,
    options?: { title?: string; details?: ErrorDetail[] | null },
  ) => void;
  /**
   * 호출 화면에서 잡은 ApiError를 표시한다. 공통 처리(1.6)가 이미 안내한 오류(handled)와
   * VALIDATION_FAILED(입력란 아래 표시 대상)는 표시하지 않는다.
   */
  showApiError: (error: unknown) => void;
}

const FeedbackContext = createContext<FeedbackContextValue | null>(null);

export function FeedbackProvider({ children }: { children: ReactNode }) {
  const [snackbar, setSnackbar] = useState<SnackbarState | null>(null);
  const [snackbarOpen, setSnackbarOpen] = useState(false);
  const [errorState, setErrorState] = useState<ErrorState | null>(null);
  const [errorOpen, setErrorOpen] = useState(false);

  const notify = useCallback((message: string, severity: SnackbarState['severity'] = 'success') => {
    setSnackbar({ message, severity });
    setSnackbarOpen(true);
  }, []);

  const showError = useCallback<FeedbackContextValue['showError']>((message, options) => {
    setErrorState({ message, title: options?.title, details: options?.details });
    setErrorOpen(true);
  }, []);

  const showApiError = useCallback(
    (error: unknown) => {
      if (error instanceof ApiError) {
        if (error.handled || error.code === 'VALIDATION_FAILED') return;
        showError(error.message, { details: error.details });
      } else {
        showError('처리 중 오류가 발생했습니다.');
      }
    },
    [showError],
  );

  const value = useMemo(
    () => ({ notify, showError, showApiError }),
    [notify, showError, showApiError],
  );

  return (
    <FeedbackContext.Provider value={value}>
      {children}
      <MessageSnackbar
        open={snackbarOpen}
        message={snackbar?.message ?? ''}
        severity={snackbar?.severity}
        onClose={() => setSnackbarOpen(false)}
      />
      <ErrorDialog
        open={errorOpen}
        title={errorState?.title}
        message={errorState?.message ?? ''}
        details={errorState?.details}
        onClose={() => setErrorOpen(false)}
      />
    </FeedbackContext.Provider>
  );
}

export function useFeedback(): FeedbackContextValue {
  const value = useContext(FeedbackContext);
  if (!value) throw new Error('useFeedback은 FeedbackProvider 안에서만 사용할 수 있습니다.');
  return value;
}
