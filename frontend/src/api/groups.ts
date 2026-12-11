import { http } from './client';
import type {
  ApiResponse,
  CodeGroup,
  GroupCreateRequest,
  GroupCreateResult,
  GroupDeleteResult,
  GroupListQuery,
  GroupUpdateRequest,
  PageResponse,
} from './types';

const path = (groupCode: string) => `/groups/${encodeURIComponent(groupCode)}`;

/** API-01 그룹코드 목록(서버 페이징). */
export async function listGroups(query: GroupListQuery): Promise<PageResponse<CodeGroup>> {
  return (await http.get<PageResponse<CodeGroup>>('/groups', { query })).data;
}

/** API-02 그룹코드 단건 조회. */
export async function getGroup(groupCode: string): Promise<CodeGroup> {
  return (await http.get<CodeGroup>(path(groupCode))).data;
}

/** API-03 그룹코드 등록. 삭제된 같은 코드가 있으면 서버가 복원(restored)하고 message를 준다. */
export function createGroup(request: GroupCreateRequest): Promise<ApiResponse<GroupCreateResult>> {
  return http.post<GroupCreateResult>('/groups', { body: request });
}

/** API-04 그룹코드 수정(코드값 변경 불가). */
export function updateGroup(
  groupCode: string,
  request: GroupUpdateRequest,
): Promise<ApiResponse<CodeGroup>> {
  return http.put<CodeGroup>(path(groupCode), { body: request });
}

/** API-05 그룹코드 삭제(하위 상세코드 연쇄 삭제). */
export function deleteGroup(groupCode: string): Promise<ApiResponse<GroupDeleteResult>> {
  return http.delete<GroupDeleteResult>(path(groupCode));
}
