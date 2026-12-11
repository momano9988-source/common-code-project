const SYSTEM_USER = '#SYSTEM';

// 서버 기준 시간대(API_SPEC 1.1)로 표시한다. 브라우저 시간대에 따라 달라지지 않는다.
const dateTimeFormat = new Intl.DateTimeFormat('en-CA', {
  timeZone: 'Asia/Seoul',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hourCycle: 'h23',
});

/** ISO-8601 일시 → `YYYY-MM-DD HH:mm:ss`(TECH_STACK 8.1). 값이 없으면 빈 문자열, 해석 불가면 원문. */
export function formatDateTime(value: string | null | undefined): string {
  if (!value) return '';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  const parts: Record<string, string> = {};
  for (const part of dateTimeFormat.formatToParts(date)) parts[part.type] = part.value;
  return `${parts.year}-${parts.month}-${parts.day} ${parts.hour}:${parts.minute}:${parts.second}`;
}

/** 감사 필드의 예약값 `#SYSTEM`은 "시스템"으로 표시한다(API_SPEC 1.1, SCREEN_DESIGN 9절). */
export function formatUser(value: string | null | undefined): string {
  if (!value) return '';
  return value === SYSTEM_USER ? '시스템' : value;
}

/** 코드값 입력 정규화: 앞뒤 공백 제거 + 대문자(DEC-003). */
export function toUpperCode(value: string): string {
  return value.trim().toUpperCase();
}

/** 아이디 입력 정규화: 앞뒤 공백 제거 + 소문자(AQ-10 (A)). */
export function toLoginId(value: string): string {
  return value.trim().toLowerCase();
}
