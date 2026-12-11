import Button from '@mui/material/Button';
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableContainer from '@mui/material/TableContainer';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import type { CodeDetail } from '../../api/types';
import { formatDateTime, formatUser } from '../../utils/format';

/**
 * 상세코드명 검색 조건과의 일치 판정(SCREEN_DESIGN 7.3, API_SPEC 4.1): 부분 일치, 영문 대소문자 무시.
 * 조건이 비어 있으면(공백뿐 포함) 강조하지 않는다. 조건은 마지막으로 [조회]한 상세코드명이다.
 */
export function matchesDetailName(detailName: string, condition: string): boolean {
  const term = condition.trim().toLowerCase();
  return term !== '' && detailName.toLowerCase().includes(term);
}

interface DetailTableProps {
  items: CodeDetail[];
  /** 마지막 [조회]의 상세코드명 조건. 일치하는 행을 강조한다. */
  highlightName: string;
  onEdit: (detail: CodeDetail) => void;
  onDelete: (detail: CodeDetail) => void;
}

/** 상세코드 목록(SCREEN_DESIGN 7.3). 미사용(N) 행은 흐린 글씨, 조건 일치 행은 강조. */
export default function DetailTable({ items, highlightName, onEdit, onDelete }: DetailTableProps) {
  return (
    <TableContainer>
      <Table size="small" aria-label="상세코드 목록">
        <TableHead>
          <TableRow>
            <TableCell>순서</TableCell>
            <TableCell>상세코드</TableCell>
            <TableCell>상세코드명</TableCell>
            <TableCell>사용</TableCell>
            <TableCell>수정자</TableCell>
            <TableCell>수정일시</TableCell>
            <TableCell>관리</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {items.length === 0 && (
            <TableRow>
              <TableCell colSpan={7} align="center">
                등록된 상세코드가 없습니다.
              </TableCell>
            </TableRow>
          )}
          {items.map((detail) => {
            const highlighted = matchesDetailName(detail.detailName, highlightName);
            return (
              <TableRow
                key={detail.detailCode}
                data-highlighted={highlighted ? 'true' : undefined}
                sx={{
                  ...(highlighted && { backgroundColor: 'warning.light' }),
                  ...(detail.useYn === 'N' && { '& td': { color: 'text.disabled' } }),
                }}
              >
                <TableCell>{detail.sortOrder}</TableCell>
                <TableCell>{detail.detailCode}</TableCell>
                <TableCell>{detail.detailName}</TableCell>
                <TableCell>{detail.useYn}</TableCell>
                <TableCell>{formatUser(detail.updatedBy)}</TableCell>
                <TableCell>{formatDateTime(detail.updatedAt)}</TableCell>
                <TableCell sx={{ whiteSpace: 'nowrap' }}>
                  <Button
                    size="small"
                    aria-label={`${detail.detailCode} 수정`}
                    onClick={() => onEdit(detail)}
                  >
                    수정
                  </Button>
                  <Button
                    size="small"
                    color="error"
                    aria-label={`${detail.detailCode} 삭제`}
                    onClick={() => onDelete(detail)}
                  >
                    삭제
                  </Button>
                </TableCell>
              </TableRow>
            );
          })}
        </TableBody>
      </Table>
    </TableContainer>
  );
}
