import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableContainer from '@mui/material/TableContainer';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import type { KeyboardEvent } from 'react';
import type { CodeGroup } from '../../api/types';

interface GroupTableProps {
  items: CodeGroup[];
  selectedGroupCode: string | null;
  onSelect: (group: CodeGroup) => void;
}

/** 그룹코드 목록(SCREEN_DESIGN 7.2). 미사용(N) 행은 흐린 글씨, 행 클릭 시 선택. */
export default function GroupTable({ items, selectedGroupCode, onSelect }: GroupTableProps) {
  function handleKeyDown(event: KeyboardEvent, group: CodeGroup) {
    if (event.key === 'Enter' || event.key === ' ') {
      event.preventDefault();
      onSelect(group);
    }
  }

  return (
    <TableContainer>
      <Table size="small" aria-label="그룹코드 목록">
        <TableHead>
          <TableRow>
            <TableCell>순서</TableCell>
            <TableCell>그룹코드</TableCell>
            <TableCell>그룹코드명</TableCell>
            <TableCell>사용</TableCell>
            <TableCell align="right">상세수</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {items.length === 0 && (
            <TableRow>
              <TableCell colSpan={5} align="center">
                조회된 그룹코드가 없습니다.
              </TableCell>
            </TableRow>
          )}
          {items.map((group) => {
            const selected = group.groupCode === selectedGroupCode;
            return (
              <TableRow
                key={group.groupCode}
                hover
                selected={selected}
                aria-selected={selected}
                tabIndex={0}
                onClick={() => onSelect(group)}
                onKeyDown={(event) => handleKeyDown(event, group)}
                sx={{
                  cursor: 'pointer',
                  ...(group.useYn === 'N' && { '& td': { color: 'text.disabled' } }),
                }}
              >
                <TableCell>{group.sortOrder}</TableCell>
                <TableCell>{group.groupCode}</TableCell>
                <TableCell>{group.groupName}</TableCell>
                <TableCell>{group.useYn}</TableCell>
                <TableCell align="right">{group.detailCount}</TableCell>
              </TableRow>
            );
          })}
        </TableBody>
      </Table>
    </TableContainer>
  );
}
