import TablePagination from '@mui/material/TablePagination';
import { PAGE_SIZE_OPTIONS } from '../utils/pagination';

interface PaginationBarProps {
  /** 1부터(API_SPEC 1.3). */
  page: number;
  size: number;
  totalElements: number;
  onChange: (page: number, size: number) => void;
}

/** 페이지네이션 래퍼. 크기 10/20/50, API의 1부터 시작하는 page를 MUI의 0부터 시작으로 변환한다. */
export default function PaginationBar({ page, size, totalElements, onChange }: PaginationBarProps) {
  return (
    <TablePagination
      component="div"
      count={totalElements}
      page={Math.max(page - 1, 0)}
      rowsPerPage={size}
      rowsPerPageOptions={[...PAGE_SIZE_OPTIONS]}
      labelRowsPerPage="페이지당 행 수"
      labelDisplayedRows={({ from, to, count }) => `${from}-${to} / 총 ${count}건`}
      onPageChange={(_event, zeroBasedPage) => onChange(zeroBasedPage + 1, size)}
      onRowsPerPageChange={(event) => onChange(1, Number(event.target.value))}
    />
  );
}
