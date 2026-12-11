import type { Account, CodeDetail, CodeGroup } from '../api/types';

/** 목 계정. 비밀번호는 저장하지 않는다(DEC-028). */
export type MockAccount = Omit<Account, 'self'>;

export interface MockDb {
  accounts: MockAccount[];
  groups: CodeGroup[];
  details: CodeDetail[];
  /** 현재 로그인한 계정 아이디(목은 세션 1개). */
  sessionLoginId: string | null;
}

const SEED_AT = '2026-12-01T09:00:00+09:00';

function createInitialDb(): MockDb {
  return {
    accounts: [
      // 초기 admin은 최초 로그인 시 비밀번호 변경 강제(DEC-028).
      {
        loginId: 'admin',
        passwordChangeRequired: true,
        createdBy: '#SYSTEM',
        createdAt: SEED_AT,
        updatedBy: '#SYSTEM',
        updatedAt: SEED_AT,
      },
      // 변경 강제 없는 일반 상태를 확인하기 위한 계정.
      {
        loginId: 'manager',
        passwordChangeRequired: false,
        createdBy: 'admin',
        createdAt: SEED_AT,
        updatedBy: 'admin',
        updatedAt: SEED_AT,
      },
    ],
    groups: [],
    details: [],
    sessionLoginId: null,
  };
}

/** 목 저장소. 화면 TASK는 groups·details·accounts를 이 객체에서 읽고 바꾼다. */
export const mockDb: MockDb = createInitialDb();

/** 초기 상태로 되돌린다(테스트 간 격리, 필요 시 개발 중 초기화). */
export function resetMockDb(): void {
  Object.assign(mockDb, createInitialDb());
}
