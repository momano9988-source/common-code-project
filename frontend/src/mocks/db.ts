import type { Account, CodeDetail, CodeGroup, YesNo } from '../api/types';

/** 목 계정. 비밀번호는 저장하지 않는다(DEC-028). */
export type MockAccount = Omit<Account, 'self'>;

/** 논리 삭제 정보. 상세는 type 'S'(단독 삭제)·'G'(그룹 삭제에 따른 연쇄 삭제). */
export interface MockDeletion {
  at: string;
  by: string;
  type?: 'S' | 'G';
}

/** 저장 형태. detailCount는 저장하지 않고 응답할 때 계산한다. */
export type MockGroup = Omit<CodeGroup, 'detailCount'> & { deletion: MockDeletion | null };
export type MockDetail = CodeDetail & { deletion: MockDeletion | null };

export interface MockDb {
  accounts: MockAccount[];
  groups: MockGroup[];
  details: MockDetail[];
  /** 현재 로그인한 계정 아이디(목은 세션 1개). */
  sessionLoginId: string | null;
}

const SEED_AT = '2026-12-01T09:00:00+09:00';

function seedGroup(
  groupCode: string,
  groupName: string,
  useYn: YesNo,
  sortOrder: number,
): MockGroup {
  return {
    groupCode,
    groupName,
    description: null,
    useYn,
    sortOrder,
    remark: null,
    createdBy: 'admin',
    createdAt: SEED_AT,
    updatedBy: 'admin',
    updatedAt: SEED_AT,
    deletion: null,
  };
}

function seedDetail(
  groupCode: string,
  detailCode: string,
  detailName: string,
  useYn: YesNo,
  sortOrder: number,
): MockDetail {
  return {
    groupCode,
    detailCode,
    detailName,
    description: null,
    useYn,
    sortOrder,
    remark: null,
    createdBy: 'admin',
    createdAt: SEED_AT,
    updatedBy: 'admin',
    updatedAt: SEED_AT,
    deletion: null,
  };
}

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
    groups: [
      seedGroup('USER_STATUS', '사용자상태', 'Y', 1),
      seedGroup('ORDER_TYPE', '주문유형', 'Y', 2),
      seedGroup('OLD_CODE', '구코드', 'N', 3),
    ],
    details: [
      seedDetail('USER_STATUS', 'ACTIVE', '활성', 'Y', 1),
      seedDetail('USER_STATUS', 'LOCKED', '잠금', 'Y', 2),
      seedDetail('USER_STATUS', 'LEFT', '탈퇴', 'N', 3),
      seedDetail('ORDER_TYPE', 'NORMAL', '일반', 'Y', 1),
      seedDetail('ORDER_TYPE', 'RETURN', '반품', 'Y', 2),
    ],
    sessionLoginId: null,
  };
}

/** 목 저장소. 화면 TASK는 groups·details·accounts를 이 객체에서 읽고 바꾼다. */
export const mockDb: MockDb = createInitialDb();

/** 초기 상태로 되돌린다(테스트 간 격리, 필요 시 개발 중 초기화). */
export function resetMockDb(): void {
  Object.assign(mockDb, createInitialDb());
}

/** 테스트·개발용: 그룹을 추가한다. */
export function addMockGroup(
  groupCode: string,
  groupName: string,
  useYn: YesNo = 'Y',
  sortOrder = 0,
): void {
  mockDb.groups.push(seedGroup(groupCode, groupName, useYn, sortOrder));
}

/** 테스트·개발용: 상세를 추가한다. */
export function addMockDetail(
  groupCode: string,
  detailCode: string,
  detailName: string,
  useYn: YesNo = 'Y',
  sortOrder = 0,
): void {
  mockDb.details.push(seedDetail(groupCode, detailCode, detailName, useYn, sortOrder));
}
