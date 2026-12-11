// API_SPEC.md와 1:1 대응하는 요청·응답 타입. 계약 변경은 AA를 거친다.

// ---------- 공통 (1절) ----------
export type YesNo = 'Y' | 'N';

/** 성공 응답(1.2). 본문 없는 성공은 204라 이 형식을 쓰지 않는다. */
export interface ApiResponse<T> {
  data: T;
  message?: string | null;
}

/** 페이지 응답(1.3). */
export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

/** 페이징 요청 쿼리(1.3). size 허용값 10·20·50. */
export interface PageQuery {
  page?: number;
  size?: number;
}

export type ErrorCode =
  | 'VALIDATION_FAILED'
  | 'BAD_REQUEST'
  | 'API_NOT_FOUND'
  | 'METHOD_NOT_ALLOWED'
  | 'NOT_ACCEPTABLE'
  | 'UNSUPPORTED_MEDIA_TYPE'
  | 'INTERNAL_ERROR'
  | 'AUTH_UNAUTHENTICATED'
  | 'AUTH_LOGIN_FAILED'
  | 'AUTH_PASSWORD_CHANGE_REQUIRED'
  | 'AUTH_CSRF_INVALID'
  | 'AUTH_CURRENT_PASSWORD_MISMATCH'
  | 'AUTH_PASSWORD_SAME_AS_CURRENT'
  | 'GROUP_NOT_FOUND'
  | 'GROUP_CODE_DUPLICATE'
  | 'DETAIL_NOT_FOUND'
  | 'DETAIL_CODE_DUPLICATE'
  | 'DETAIL_GROUP_DELETED'
  | 'RESTORE_TARGET_INVALID'
  | 'ACCOUNT_NOT_FOUND'
  | 'ACCOUNT_ID_DUPLICATE'
  | 'ACCOUNT_DELETE_SELF'
  | 'ACCOUNT_DELETE_LAST';

export interface FieldError {
  field: string;
  reason: string;
}

/** 일괄 복원 실패 대상(5.3·5.4). 그룹 복원은 groupCode만, 상세 복원은 둘 다 있다. */
export interface ErrorDetail {
  groupCode: string;
  detailCode?: string;
  reason: string;
}

/** 오류 본문(1.4). */
export interface ErrorBody {
  error: {
    code: ErrorCode;
    message: string;
    fieldErrors: FieldError[] | null;
    details: ErrorDetail[] | null;
    traceId: string | null;
  };
}

// ---------- 그룹코드 (3절) ----------
export interface CodeGroup {
  groupCode: string;
  groupName: string;
  description: string | null;
  useYn: YesNo;
  sortOrder: number;
  remark: string | null;
  detailCount: number;
  createdBy: string;
  createdAt: string;
  updatedBy: string;
  updatedAt: string;
}

/** API-01 쿼리. */
export interface GroupListQuery extends PageQuery {
  groupCode?: string;
  groupName?: string;
  detailName?: string;
  useYn?: YesNo;
}

/** API-03 요청. */
export interface GroupCreateRequest {
  groupCode: string;
  groupName: string;
  description?: string | null;
  useYn: YesNo;
  sortOrder?: number | null;
  remark?: string | null;
}

/** API-04 요청. groupCode 필드 없음. */
export type GroupUpdateRequest = Omit<GroupCreateRequest, 'groupCode'>;

/** API-03 응답 data. 201 신규 / 200 복원. */
export interface GroupCreateResult {
  group: CodeGroup;
  restored: boolean;
  restoredDetailCount: number;
}

/** API-05 응답 data. */
export interface GroupDeleteResult {
  groupCode: string;
  cascadedDetailCount: number;
}

// ---------- 상세코드 (4절) ----------
export interface CodeDetail {
  groupCode: string;
  detailCode: string;
  detailName: string;
  description: string | null;
  useYn: YesNo;
  sortOrder: number;
  remark: string | null;
  createdBy: string;
  createdAt: string;
  updatedBy: string;
  updatedAt: string;
}

/** API-06 응답 data(페이징 없음). */
export interface DetailListResult {
  items: CodeDetail[];
}

/** API-08 요청. */
export interface DetailCreateRequest {
  detailCode: string;
  detailName: string;
  description?: string | null;
  useYn: YesNo;
  sortOrder?: number | null;
  remark?: string | null;
}

/** API-09 요청. detailCode 필드 없음. */
export type DetailUpdateRequest = Omit<DetailCreateRequest, 'detailCode'>;

/** API-08 응답 data. 201 신규 / 200 복원. */
export interface DetailCreateResult {
  detail: CodeDetail;
  restored: boolean;
}

/** API-10 응답 data. */
export interface DetailDeleteResult {
  groupCode: string;
  detailCode: string;
}

// ---------- 삭제 코드 (5절) ----------
export interface DeletedGroup {
  groupCode: string;
  groupName: string;
  useYn: YesNo;
  deletedAt: string;
  deletedBy: string;
  cascadedDetailCount: number;
}

export interface DeletedDetail {
  groupCode: string;
  groupName: string;
  groupDeleted: boolean;
  detailCode: string;
  detailName: string;
  useYn: YesNo;
  deleteType: 'S' | 'G';
  deletedAt: string;
  deletedBy: string;
}

/** API-11 쿼리. */
export interface DeletedGroupListQuery extends PageQuery {
  groupCode?: string;
  groupName?: string;
}

/** API-12 쿼리. */
export interface DeletedDetailListQuery extends PageQuery {
  groupCode?: string;
  detailCode?: string;
  detailName?: string;
}

/** API-13 요청(1~100건). */
export interface GroupRestoreRequest {
  groupCodes: string[];
}

/** API-13 응답 data. */
export interface GroupRestoreResult {
  restoredGroupCount: number;
  restoredDetailCount: number;
}

export interface DetailRestoreItem {
  groupCode: string;
  detailCode: string;
}

/** API-14 요청(1~100건). */
export interface DetailRestoreRequest {
  items: DetailRestoreItem[];
}

/** API-14 응답 data. */
export interface DetailRestoreResult {
  restoredDetailCount: number;
}

// ---------- 인증 (6절) ----------
/** API-15·17·18 응답 data. */
export interface AuthUser {
  loginId: string;
  passwordChangeRequired: boolean;
}

/** API-15 요청. */
export interface LoginRequest {
  loginId: string;
  password: string;
}

/** API-18 요청. */
export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

// ---------- 계정 (7절) ----------
export interface Account {
  loginId: string;
  self: boolean;
  passwordChangeRequired: boolean;
  createdBy: string;
  createdAt: string;
  updatedBy: string;
  updatedAt: string;
}

/** API-19 응답 data. 전체 본문은 `{ data: { items } }`(API_SPEC 7.1절 확정). */
export interface AccountListResult {
  items: Account[];
}

/** API-20 요청. */
export interface AccountCreateRequest {
  loginId: string;
  password: string;
}

/** API-21 요청. currentPassword는 대상이 로그인 본인일 때만 필수. */
export interface AccountPasswordChangeRequest {
  newPassword: string;
  currentPassword?: string;
}
