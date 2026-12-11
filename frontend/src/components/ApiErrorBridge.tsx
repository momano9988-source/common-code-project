import { useEffect, useRef } from 'react';
import { useNavigate } from 'react-router';
import { SESSION_EXPIRED_MESSAGE, setCommonErrorHandlers } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { useFeedback } from './FeedbackProvider';

/** api/client의 공통 오류 처리(API_SPEC 1.6)를 인증 상태·라우터·대화상자에 연결한다. 화면은 렌더링하지 않는다. */
export default function ApiErrorBridge() {
  const { state, markUnauthenticated, markPasswordChangeRequired } = useAuth();
  const { showError } = useFeedback();
  const navigate = useNavigate();

  // 동시에 실패한 여러 요청이 안내를 중복으로 띄우지 않도록 최신 상태를 참조한다.
  const statusRef = useRef(state.status);
  useEffect(() => {
    statusRef.current = state.status;
  }, [state.status]);

  useEffect(() => {
    setCommonErrorHandlers({
      onSessionExpired: () => {
        if (statusRef.current === 'unauthenticated') return;
        statusRef.current = 'unauthenticated';
        markUnauthenticated();
        void navigate('/login', { replace: true });
        showError(SESSION_EXPIRED_MESSAGE, { title: '안내' });
      },
      onPasswordChangeRequired: () => {
        markPasswordChangeRequired();
        void navigate('/password-change', { replace: true });
      },
      onMessage: (message) => showError(message),
    });
    return () => setCommonErrorHandlers(null);
  }, [markUnauthenticated, markPasswordChangeRequired, navigate, showError]);

  return null;
}
