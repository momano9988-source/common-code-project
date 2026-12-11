import type { RequestHandler } from 'msw';
import { authHandlers } from './auth';
import { detailHandlers } from './details';
import { groupHandlers } from './groups';

// 각 화면 TASK는 자기 API 핸들러를 추가한다(그룹·상세·삭제코드·계정). 저장소는 ../db.
export const handlers: RequestHandler[] = [...authHandlers, ...groupHandlers, ...detailHandlers];
