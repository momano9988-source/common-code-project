// 화면 즉시 검증. 오류가 없으면 null, 있으면 API_SPEC 2절 "검증 사유 표준 문구"를 반환한다.
// 서버가 최종 검증하므로 이 규칙은 서버(API_SPEC)와 같아야 한다.
import { toLoginId, toUpperCode } from './format';

export const MESSAGES = {
  required: '필수 입력 항목입니다.',
  code: '영문 대문자, 숫자, 밑줄(_)만 20자 이내로 입력할 수 있습니다.',
  maxLength: (n: number) => `${n}자 이내로 입력하세요.`,
  sortOrder: '0~9999 사이의 숫자를 입력하세요.',
  loginId: '영문과 숫자 4~20자로 입력하세요.',
  password: '영문과 숫자를 포함하여 8자 이상(64자 이하) 입력하세요.',
} as const;

const CODE_PATTERN = /^[A-Z0-9_]{1,20}$/;
const LOGIN_ID_PATTERN = /^[a-z0-9]{4,20}$/;
const NAME_MAX = 100;
const TEXT_MAX = 500;
const SORT_ORDER_MAX = 9999;
const PASSWORD_MIN = 8;
const PASSWORD_MAX = 64;

/** 그룹코드·상세코드. 대문자 변환 후 판정한다. */
export function validateCodeValue(value: string): string | null {
  const code = toUpperCode(value);
  if (code === '') return MESSAGES.required;
  return CODE_PATTERN.test(code) ? null : MESSAGES.code;
}

/** 그룹코드명·상세코드명: 필수(공백만 불가), 100자 이내. */
export function validateName(value: string): string | null {
  const name = value.trim();
  if (name === '') return MESSAGES.required;
  return name.length > NAME_MAX ? MESSAGES.maxLength(NAME_MAX) : null;
}

/** 설명·비고: 선택, 500자 이내. */
export function validateOptionalText(value: string): string | null {
  return value.trim().length > TEXT_MAX ? MESSAGES.maxLength(TEXT_MAX) : null;
}

/** 정렬순서: 비우면 0으로 처리(AQ-15)하므로 허용. 입력 시 0~9999 정수. */
export function validateSortOrder(value: string | number | null | undefined): string | null {
  if (value === null || value === undefined) return null;
  if (typeof value === 'number') {
    return Number.isInteger(value) && value >= 0 && value <= SORT_ORDER_MAX
      ? null
      : MESSAGES.sortOrder;
  }
  const text = value.trim();
  if (text === '') return null;
  return /^\d{1,4}$/.test(text) && Number(text) <= SORT_ORDER_MAX ? null : MESSAGES.sortOrder;
}

/** 아이디: 소문자 변환 후 판정. */
export function validateLoginId(value: string): string | null {
  const loginId = toLoginId(value);
  if (loginId === '') return MESSAGES.required;
  return LOGIN_ID_PATTERN.test(loginId) ? null : MESSAGES.loginId;
}

/** 비밀번호: 8~64자, 영문·숫자 각 1자 이상. 앞뒤 공백도 값의 일부이므로 trim하지 않는다. */
export function validatePassword(value: string): string | null {
  if (value === '') return MESSAGES.required;
  const ok =
    value.length >= PASSWORD_MIN &&
    value.length <= PASSWORD_MAX &&
    /[A-Za-z]/.test(value) &&
    /\d/.test(value);
  return ok ? null : MESSAGES.password;
}
