import { describe, expect, it } from 'vitest';
import { formatDateTime, formatUser, toLoginId, toUpperCode } from './format';

describe('formatDateTime', () => {
  it('ISO 오프셋 일시를 서버 시간대(Asia/Seoul) 기준 YYYY-MM-DD HH:mm:ss로 표시한다', () => {
    expect(formatDateTime('2026-12-10T14:03:00+09:00')).toBe('2026-12-10 14:03:00');
    expect(formatDateTime('2026-12-10T05:03:09Z')).toBe('2026-12-10 14:03:09');
  });

  it('자정은 24시가 아니라 00시, 날짜 경계를 넘긴다', () => {
    expect(formatDateTime('2026-12-10T15:00:00Z')).toBe('2026-12-11 00:00:00');
    expect(formatDateTime('2026-01-01T00:00:00+09:00')).toBe('2026-01-01 00:00:00');
  });

  it('값이 없으면 빈 문자열, 해석할 수 없으면 원문을 돌려준다', () => {
    expect(formatDateTime(null)).toBe('');
    expect(formatDateTime(undefined)).toBe('');
    expect(formatDateTime('')).toBe('');
    expect(formatDateTime('not-a-date')).toBe('not-a-date');
  });
});

describe('formatUser', () => {
  it('#SYSTEM은 "시스템"으로 표시한다', () => {
    expect(formatUser('#SYSTEM')).toBe('시스템');
  });

  it('그 외 값은 그대로, 비어 있으면 빈 문자열', () => {
    expect(formatUser('admin')).toBe('admin');
    expect(formatUser('#system')).toBe('#system');
    expect(formatUser(null)).toBe('');
    expect(formatUser(undefined)).toBe('');
  });
});

describe('정규화', () => {
  it('코드값은 앞뒤 공백 제거 후 대문자로 변환한다', () => {
    expect(toUpperCode('  ab_c1 ')).toBe('AB_C1');
  });

  it('아이디는 앞뒤 공백 제거 후 소문자로 변환한다', () => {
    expect(toLoginId('  AdMin1 ')).toBe('admin1');
  });
});
