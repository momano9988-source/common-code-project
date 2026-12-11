import { http } from './client';
import type {
  ApiResponse,
  CodeDetail,
  DetailCreateRequest,
  DetailCreateResult,
  DetailDeleteResult,
  DetailListResult,
  DetailUpdateRequest,
} from './types';

const base = (groupCode: string) => `/groups/${encodeURIComponent(groupCode)}/details`;
const path = (groupCode: string, detailCode: string) =>
  `${base(groupCode)}/${encodeURIComponent(detailCode)}`;

/** API-06 상세코드 목록(그룹 단위 전체, 페이징 없음). */
export async function listDetails(groupCode: string): Promise<CodeDetail[]> {
  return (await http.get<DetailListResult>(base(groupCode))).data.items;
}

/** API-07 상세코드 단건 조회. */
export async function getDetail(groupCode: string, detailCode: string): Promise<CodeDetail> {
  return (await http.get<CodeDetail>(path(groupCode, detailCode))).data;
}

/** API-08 상세코드 등록. 삭제된 같은 코드가 있으면 서버가 복원(restored)하고 message를 준다. */
export function createDetail(
  groupCode: string,
  request: DetailCreateRequest,
): Promise<ApiResponse<DetailCreateResult>> {
  return http.post<DetailCreateResult>(base(groupCode), { body: request });
}

/** API-09 상세코드 수정(코드값 변경 불가). */
export function updateDetail(
  groupCode: string,
  detailCode: string,
  request: DetailUpdateRequest,
): Promise<ApiResponse<CodeDetail>> {
  return http.put<CodeDetail>(path(groupCode, detailCode), { body: request });
}

/** API-10 상세코드 삭제(개별 논리 삭제). */
export function deleteDetail(
  groupCode: string,
  detailCode: string,
): Promise<ApiResponse<DetailDeleteResult>> {
  return http.delete<DetailDeleteResult>(path(groupCode, detailCode));
}
