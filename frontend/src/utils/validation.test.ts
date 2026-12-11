import { describe, expect, it } from 'vitest';
import {
  MESSAGES,
  validateCodeValue,
  validateLoginId,
  validateName,
  validateOptionalText,
  validatePassword,
  validateSortOrder,
} from './validation';

describe('validateCodeValue (^[A-Z0-9_]{1,20}$, 대문자 변환 후)', () => {
  it('소문자 입력은 대문자 변환 후 통과, 1자·20자는 통과', () => {
    expect(validateCodeValue('abc_01')).toBeNull();
    expect(validateCodeValue('A')).toBeNull();
    expect(validateCodeValue('A'.repeat(20))).toBeNull();
    expect(validateCodeValue('  a1  ')).toBeNull();
  });

  it('빈 값은 필수, 21자·허용 외 문자는 형식 문구', () => {
    expect(validateCodeValue('')).toBe('필수 입력 항목입니다.');
    expect(validateCodeValue('   ')).toBe('필수 입력 항목입니다.');
    expect(validateCodeValue('A'.repeat(21))).toBe(MESSAGES.code);
    expect(validateCodeValue('A-B')).toBe(MESSAGES.code);
    expect(validateCodeValue('A B')).toBe(MESSAGES.code);
    expect(validateCodeValue('가나')).toBe(MESSAGES.code);
  });
});

describe('validateName (필수, 100자)', () => {
  it('1자·100자는 통과', () => {
    expect(validateName('a')).toBeNull();
    expect(validateName('가'.repeat(100))).toBeNull();
  });

  it('공백만·빈 값은 필수, 101자는 길이 문구', () => {
    expect(validateName('')).toBe('필수 입력 항목입니다.');
    expect(validateName(' \t ')).toBe('필수 입력 항목입니다.');
    expect(validateName('가'.repeat(101))).toBe('100자 이내로 입력하세요.');
  });

  it('앞뒤 공백은 길이에서 제외한다', () => {
    expect(validateName(` ${'a'.repeat(100)} `)).toBeNull();
  });
});

describe('validateOptionalText (설명·비고 500자)', () => {
  it('빈 값·500자는 통과, 501자는 길이 문구', () => {
    expect(validateOptionalText('')).toBeNull();
    expect(validateOptionalText('a'.repeat(500))).toBeNull();
    expect(validateOptionalText('a'.repeat(501))).toBe('500자 이내로 입력하세요.');
  });
});

describe('validateSortOrder (0~9999 정수)', () => {
  it('경계값 0·9999와 빈 값(0 처리)은 통과', () => {
    expect(validateSortOrder('0')).toBeNull();
    expect(validateSortOrder('9999')).toBeNull();
    expect(validateSortOrder(0)).toBeNull();
    expect(validateSortOrder(9999)).toBeNull();
    expect(validateSortOrder('')).toBeNull();
    expect(validateSortOrder('  ')).toBeNull();
    expect(validateSortOrder(null)).toBeNull();
    expect(validateSortOrder(undefined)).toBeNull();
  });

  it('10000, 음수, 소수, 숫자 외 문자는 표준 문구', () => {
    for (const value of ['10000', '-1', '1.5', 'abc', '1e3', '+5', 10000, -1, 1.5, Number.NaN]) {
      expect(validateSortOrder(value)).toBe('0~9999 사이의 숫자를 입력하세요.');
    }
  });
});

describe('validateLoginId (^[a-z0-9]{4,20}$, 소문자 변환 후)', () => {
  it('대문자 입력은 소문자 변환 후 통과, 4자·20자 통과', () => {
    expect(validateLoginId('Admin')).toBeNull();
    expect(validateLoginId('ab12')).toBeNull();
    expect(validateLoginId('a'.repeat(20))).toBeNull();
    expect(validateLoginId(' user01 ')).toBeNull();
  });

  it('3자·21자·허용 외 문자는 표준 문구, 빈 값은 필수', () => {
    expect(validateLoginId('abc')).toBe('영문과 숫자 4~20자로 입력하세요.');
    expect(validateLoginId('a'.repeat(21))).toBe('영문과 숫자 4~20자로 입력하세요.');
    expect(validateLoginId('ab_cd')).toBe('영문과 숫자 4~20자로 입력하세요.');
    expect(validateLoginId('한글한글한글')).toBe('영문과 숫자 4~20자로 입력하세요.');
    expect(validateLoginId('')).toBe('필수 입력 항목입니다.');
  });
});

describe('validatePassword (8~64자, 영문·숫자 포함)', () => {
  // 값은 코드로 생성한다(소스에 비밀번호 문자열을 두지 않음).
  const letters = (n: number) => 'a'.repeat(n);
  const digits = (n: number) => '1'.repeat(n);
  const make = (length: number) => letters(length - 1) + digits(1);

  it('8자·64자 경계는 통과', () => {
    expect(validatePassword(make(8))).toBeNull();
    expect(validatePassword(make(64))).toBeNull();
    expect(validatePassword(`${letters(6)}${digits(1)}!`)).toBeNull();
  });

  it('7자·65자는 표준 문구', () => {
    expect(validatePassword(make(7))).toBe(MESSAGES.password);
    expect(validatePassword(make(65))).toBe(MESSAGES.password);
  });

  it('영문만·숫자만이면 표준 문구', () => {
    expect(validatePassword(letters(10))).toBe(MESSAGES.password);
    expect(validatePassword(digits(10))).toBe(MESSAGES.password);
    expect(validatePassword('가나다라마바사아1')).toBe(MESSAGES.password);
  });

  it('빈 값은 필수', () => {
    expect(validatePassword('')).toBe('필수 입력 항목입니다.');
  });

  it('공백은 앞뒤·중간 모두 허용하지 않는다(정규화 없음)', () => {
    expect(validatePassword(` ${letters(5)}${digits(1)} `)).toBe(MESSAGES.password);
    expect(validatePassword(`${letters(4)} ${letters(3)}${digits(1)}`)).toBe(MESSAGES.password);
    expect(validatePassword(`${letters(7)}${digits(1)}\t`)).toBe(MESSAGES.password);
  });

  it('ASCII 0x21~0x7E 경계 문자는 허용, 0x20·0x7F·비ASCII는 위반', () => {
    const base = `${letters(6)}${digits(1)}`;
    expect(validatePassword(`${base}${String.fromCharCode(0x21)}`)).toBeNull();
    expect(validatePassword(`${base}${String.fromCharCode(0x7e)}`)).toBeNull();
    expect(validatePassword(`${base}${String.fromCharCode(0x20)}`)).toBe(MESSAGES.password);
    expect(validatePassword(`${base}${String.fromCharCode(0x7f)}`)).toBe(MESSAGES.password);
    expect(validatePassword(`${base}${String.fromCharCode(0xac00)}`)).toBe(MESSAGES.password);
    expect(validatePassword(`${base}${String.fromCharCode(0xff21)}`)).toBe(MESSAGES.password);
  });

  it('길이는 코드 포인트로 센다: 보조 평면 문자 1개는 1자(UTF-16 2단위), 비ASCII는 어느 경우든 위반', () => {
    const emoji = String.fromCodePoint(0x1f600);
    expect(emoji.length).toBe(2);
    expect(Array.from(emoji)).toHaveLength(1);
    // 보조 평면 문자가 있으면 길이와 무관하게 허용 문자 위반
    expect(validatePassword(`${letters(6)}${digits(1)}${emoji}`)).toBe(MESSAGES.password);
    expect(validatePassword(`${make(63)}${emoji}`)).toBe(MESSAGES.password);
    // 가장자리: ASCII 64자는 통과, 65자는 위반(UTF-16 길이와 코드 포인트 길이가 같은 경우)
    expect(validatePassword(make(64))).toBeNull();
    expect(validatePassword(make(65))).toBe(MESSAGES.password);
  });

  it('위반 문구는 API_SPEC 2절 비밀번호 사유와 글자 단위로 같다', () => {
    expect(MESSAGES.password).toBe(
      '영문과 숫자를 포함하여 8~64자로 입력하세요. (영문·숫자·특수문자만 사용할 수 있습니다)',
    );
  });
});
