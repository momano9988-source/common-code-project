import type { ApiResponse, ErrorBody, ErrorCode, ErrorDetail, FieldError } from './types';

/** API_SPEC 1.6: 500 계열 일반 문구. */
export const SERVER_ERROR_MESSAGE = '처리 중 오류가 발생했습니다.';
export const SESSION_EXPIRED_MESSAGE = '세션이 만료되었습니다. 다시 로그인하세요.';

export function serverErrorMessage(traceId: string | null): string {
  // traceId가 없는 경우(JSON이 아닌 응답, 네트워크 오류)는 계약에 문구가 없어 추적번호 부분을 생략한다.
  return traceId ? `${SERVER_ERROR_MESSAGE} (추적번호: ${traceId})` : SERVER_ERROR_MESSAGE;
}

export class ApiError extends Error {
  readonly status: number;
  readonly code: ErrorCode;
  readonly fieldErrors: FieldError[] | null;
  readonly details: ErrorDetail[] | null;
  readonly traceId: string | null;
  /** 공통 처리(1.6)가 이미 사용자에게 안내했는지. true면 호출 화면은 추가로 표시하지 않는다. */
  handled = false;

  constructor(init: {
    status: number;
    code: ErrorCode;
    message: string;
    fieldErrors?: FieldError[] | null;
    details?: ErrorDetail[] | null;
    traceId?: string | null;
  }) {
    super(init.message);
    this.name = 'ApiError';
    this.status = init.status;
    this.code = init.code;
    this.fieldErrors = init.fieldErrors ?? null;
    this.details = init.details ?? null;
    this.traceId = init.traceId ?? null;
  }
}

/** 공통 오류 처리(1.6)가 화면에 알리는 방법. 앱 시작 시 한 번 등록한다. */
export interface CommonErrorHandlers {
  /** 401 AUTH_UNAUTHENTICATED(앱 시작 me 제외): 안내 후 SCR-001. */
  onSessionExpired: () => void;
  /** 403 AUTH_PASSWORD_CHANGE_REQUIRED: SCR-002로 이동. */
  onPasswordChangeRequired: () => void;
  /** 403 AUTH_CSRF_INVALID, 500: 메시지 대화상자. */
  onMessage: (message: string) => void;
}

let commonHandlers: CommonErrorHandlers | null = null;

export function setCommonErrorHandlers(handlers: CommonErrorHandlers | null): void {
  commonHandlers = handlers;
}

export interface RequestOptions {
  query?: object;
  body?: unknown;
  /** 앱 시작 시 로그인 상태 확인(API-17)용. 401이어도 안내하지 않는다(1.6). */
  silentUnauthorized?: boolean;
}

const CSRF_COOKIE = 'XSRF-TOKEN';
const CSRF_HEADER = 'X-XSRF-TOKEN';
const UNSAFE_METHODS = new Set(['POST', 'PUT', 'DELETE']);

/** 요청마다 쿠키에서 읽는다. 저장하지 않는다(1.5-3). 값은 가공하지 않는다. */
export function readCsrfToken(): string | null {
  for (const part of document.cookie.split(';')) {
    const trimmed = part.trim();
    const eq = trimmed.indexOf('=');
    if (eq > 0 && trimmed.slice(0, eq) === CSRF_COOKIE) {
      return trimmed.slice(eq + 1);
    }
  }
  return null;
}

/** undefined·null·빈 문자열은 조건 없음이므로 제외한다. */
export function buildQuery(query: object | undefined): string {
  if (!query) return '';
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query)) {
    if (value === undefined || value === null || value === '') continue;
    params.set(key, String(value));
  }
  const text = params.toString();
  return text ? `?${text}` : '';
}

function isErrorBody(value: unknown): value is ErrorBody {
  if (typeof value !== 'object' || value === null || !('error' in value)) return false;
  const error = (value as { error: unknown }).error;
  return (
    typeof error === 'object' &&
    error !== null &&
    typeof (error as { code?: unknown }).code === 'string' &&
    typeof (error as { message?: unknown }).message === 'string'
  );
}

function genericError(status: number): ApiError {
  return new ApiError({ status, code: 'INTERNAL_ERROR', message: SERVER_ERROR_MESSAGE });
}

async function toApiError(response: Response): Promise<ApiError> {
  let body: unknown;
  try {
    body = await response.json();
  } catch {
    return genericError(response.status);
  }
  if (!isErrorBody(body)) return genericError(response.status);
  const { code, message, fieldErrors, details, traceId } = body.error;
  return new ApiError({
    status: response.status,
    code,
    message,
    fieldErrors: fieldErrors ?? null,
    details: details ?? null,
    traceId: traceId ?? null,
  });
}

/** API_SPEC 1.6 표. 처리했으면 error.handled = true. VALIDATION_FAILED·400/404/409는 화면으로 넘긴다. */
function applyCommonHandling(error: ApiError, options: RequestOptions): void {
  const handlers = commonHandlers;
  if (error.status === 401 && error.code === 'AUTH_UNAUTHENTICATED') {
    error.handled = true;
    if (!options.silentUnauthorized) handlers?.onSessionExpired();
  } else if (error.status === 403 && error.code === 'AUTH_PASSWORD_CHANGE_REQUIRED') {
    error.handled = true;
    handlers?.onPasswordChangeRequired();
  } else if (error.status === 403 && error.code === 'AUTH_CSRF_INVALID') {
    error.handled = true;
    handlers?.onMessage(error.message);
  } else if (error.status >= 500 || error.status === 0 || error.code === 'INTERNAL_ERROR') {
    error.handled = true;
    handlers?.onMessage(serverErrorMessage(error.traceId));
  }
}

async function send(method: string, path: string, options: RequestOptions): Promise<Response> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  const init: RequestInit = { method, headers };
  if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json; charset=UTF-8';
    init.body = JSON.stringify(options.body);
  }
  if (UNSAFE_METHODS.has(method)) {
    const token = readCsrfToken();
    if (token !== null) headers[CSRF_HEADER] = token;
  }

  let response: Response;
  try {
    response = await fetch(`/api${path}${buildQuery(options.query)}`, init);
  } catch {
    // 네트워크 오류: 500과 같은 일반 문구.
    const error = genericError(0);
    applyCommonHandling(error, options);
    throw error;
  }

  if (!response.ok) {
    const error = await toApiError(response);
    applyCommonHandling(error, options);
    throw error;
  }
  return response;
}

async function sendJson<T>(
  method: string,
  path: string,
  options: RequestOptions,
): Promise<ApiResponse<T>> {
  const response = await send(method, path, options);
  try {
    return (await response.json()) as ApiResponse<T>;
  } catch {
    const error = genericError(response.status);
    applyCommonHandling(error, options);
    throw error;
  }
}

async function sendNoContent(method: string, path: string, options: RequestOptions) {
  await send(method, path, options);
}

/**
 * API 호출의 단일 진입점. 컴포넌트에서 fetch를 직접 호출하지 않는다(TECH_STACK 8.3).
 * path는 `/api` 이후 경로(예: `/groups`). 경로 변수는 호출 측에서 encodeURIComponent로 인코딩한다.
 * 204 응답 API(API-16·22)는 *NoContent를 쓴다.
 */
export const http = {
  get: <T>(path: string, options: RequestOptions = {}) => sendJson<T>('GET', path, options),
  post: <T>(path: string, options: RequestOptions = {}) => sendJson<T>('POST', path, options),
  put: <T>(path: string, options: RequestOptions = {}) => sendJson<T>('PUT', path, options),
  delete: <T>(path: string, options: RequestOptions = {}) => sendJson<T>('DELETE', path, options),
  postNoContent: (path: string, options: RequestOptions = {}) =>
    sendNoContent('POST', path, options),
  deleteNoContent: (path: string, options: RequestOptions = {}) =>
    sendNoContent('DELETE', path, options),
};
