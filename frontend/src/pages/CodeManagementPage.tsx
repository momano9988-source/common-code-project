import { keepPreviousData, useQuery, useQueryClient } from '@tanstack/react-query';
import Alert from '@mui/material/Alert';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Paper from '@mui/material/Paper';
import Typography from '@mui/material/Typography';
import { useCallback, useState } from 'react';
import { ApiError } from '../api/client';
import { deleteGroup, listGroups } from '../api/groups';
import type { CodeGroup } from '../api/types';
import ConfirmDialog from '../components/ConfirmDialog';
import { useFeedback } from '../components/FeedbackProvider';
import NoticeDialog from '../components/NoticeDialog';
import PaginationBar from '../components/PaginationBar';
import GroupFormDialog, { type GroupSaveResult } from '../features/codes/GroupFormDialog';
import GroupSearchForm, {
  EMPTY_CONDITIONS,
  type SearchConditions,
} from '../features/codes/GroupSearchForm';
import GroupTable from '../features/codes/GroupTable';
import { DEFAULT_PAGE_SIZE } from '../utils/pagination';

type FormState = { mode: 'create' } | { mode: 'edit'; groupCode: string } | null;

export const CODE_PAGE_MESSAGES = {
  selectGroup: '그룹코드를 선택하세요.',
  restoredTitle: '복원 안내',
  deleted: '삭제되었습니다.',
} as const;

/** 삭제 확인 문구(SCREEN_DESIGN 7.5). 하위 상세코드가 없으면 하위 안내 문장은 생략한다. */
export function groupDeleteConfirmText(group: CodeGroup): string {
  const cascade =
    group.detailCount > 0 ? ` 하위 상세코드 ${group.detailCount}건도 함께 삭제됩니다.` : '';
  return (
    `그룹코드 ${group.groupCode}(${group.groupName})를 삭제하시겠습니까?${cascade}` +
    ' 삭제된 코드는 [삭제 코드 관리]에서 복원할 수 있습니다.'
  );
}

/** SCR-003 공통코드 관리 — 검색·그룹 영역(TASK-014). 상세 영역은 TASK-015에서 채운다. */
export default function CodeManagementPage() {
  const queryClient = useQueryClient();
  const { notify, showApiError } = useFeedback();

  // 마지막으로 [조회]한 조건. conditions.detailName은 TASK-015의 일치 행 강조에 쓴다.
  const [conditions, setConditions] = useState<SearchConditions>(EMPTY_CONDITIONS);
  // [조회]를 누를 때마다 올려 같은 조건이어도 다시 조회한다.
  const [searchSeq, setSearchSeq] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(DEFAULT_PAGE_SIZE);
  const [selected, setSelected] = useState<CodeGroup | null>(null);
  const [formState, setFormState] = useState<FormState>(null);
  const [restoreNotice, setRestoreNotice] = useState<string | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<CodeGroup | null>(null);
  const [deleting, setDeleting] = useState(false);

  const query = useQuery({
    queryKey: ['groups', conditions, page, size, searchSeq],
    queryFn: () =>
      listGroups({
        groupCode: conditions.groupCode,
        groupName: conditions.groupName,
        detailName: conditions.detailName,
        useYn: conditions.useYn || undefined,
        page,
        size,
      }),
    placeholderData: keepPreviousData,
  });

  const data = query.data;
  const items = data?.items ?? [];
  // 목록에 있으면 최신 값, 다른 페이지로 넘어가 보이지 않으면 선택 당시 값.
  const selectedGroup = selected
    ? (items.find((g) => g.groupCode === selected.groupCode) ?? selected)
    : null;

  const refresh = useCallback(
    () => queryClient.invalidateQueries({ queryKey: ['groups'] }),
    [queryClient],
  );

  function handleSearch(next: SearchConditions) {
    setConditions(next);
    setPage(1);
    setSelected(null); // 조회 시 그룹 선택 해제(7.2: 첫 행 자동 선택 안 함)
    setSearchSeq((n) => n + 1);
  }

  function handleSaved(result: GroupSaveResult) {
    setFormState(null);
    if (result.kind === 'restored') {
      // 재등록 복원: 서버 message를 대화상자로 안내하고 [확인] 후 재조회.
      setRestoreNotice(result.message);
      return;
    }
    notify(result.message);
    if (result.kind === 'updated') {
      setSelected((prev) => (prev?.groupCode === result.group.groupCode ? result.group : prev));
    }
    void refresh();
  }

  function closeRestoreNotice() {
    setRestoreNotice(null);
    void refresh();
  }

  // 수정 대상이 이미 삭제됨(404): 안내는 모달이 했고, 선택을 풀고 재조회한다.
  const handleGone = useCallback(
    (groupCode: string) => {
      setFormState(null);
      setSelected((prev) => (prev?.groupCode === groupCode ? null : prev));
      void refresh();
    },
    [refresh],
  );
  const closeForm = useCallback(() => setFormState(null), []);

  async function confirmDelete() {
    if (!deleteTarget || deleting) return;
    const target = deleteTarget;
    setDeleting(true);
    let gone = false; // 삭제됨(성공) 또는 이미 없음(404): 선택을 풀고 목록을 맞춘다
    try {
      const response = await deleteGroup(target.groupCode);
      // 결과 문구는 서버 message를 그대로 표시한다.
      notify(response.message || CODE_PAGE_MESSAGES.deleted);
      if (items.length === 1 && page > 1) setPage(page - 1); // 마지막 페이지의 마지막 행
      gone = true;
    } catch (error) {
      showApiError(error);
      gone = error instanceof ApiError && error.code === 'GROUP_NOT_FOUND';
    } finally {
      setDeleting(false);
      setDeleteTarget(null);
      if (gone) {
        // 삭제 대상이 선택 중이었으면 상세 영역을 비운다.
        setSelected((prev) => (prev?.groupCode === target.groupCode ? null : prev));
        void refresh();
      }
    }
  }

  return (
    <Box sx={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
      <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
        <Typography variant="h5" component="h1">
          공통코드 관리
        </Typography>
        {/* 삭제 코드 조회·복원 팝업은 TASK-016 */}
        <Button variant="outlined" disabled>
          삭제 코드 관리
        </Button>
      </Box>

      <GroupSearchForm onSearch={handleSearch} />

      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: 'minmax(0, 1fr) minmax(0, 1fr)',
          gap: 2,
          alignItems: 'start',
        }}
      >
        <Paper component="section" aria-label="그룹코드" sx={{ p: 2 }}>
          <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
            <Typography variant="h6" component="h2">
              그룹코드{data ? ` (총 ${data.totalElements}건)` : ''}
            </Typography>
            <Button
              variant="contained"
              size="small"
              onClick={() => setFormState({ mode: 'create' })}
            >
              등록
            </Button>
          </Box>
          {query.isError && !data ? (
            <Alert severity="error" sx={{ mt: 1 }}>
              그룹코드 목록을 불러오지 못했습니다. [조회]로 다시 시도하세요.
            </Alert>
          ) : (
            <>
              <GroupTable
                items={items}
                selectedGroupCode={selectedGroup?.groupCode ?? null}
                onSelect={setSelected}
              />
              <PaginationBar
                page={page}
                size={size}
                totalElements={data?.totalElements ?? 0}
                onChange={(nextPage, nextSize) => {
                  setPage(nextPage);
                  setSize(nextSize);
                }}
              />
            </>
          )}
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, mt: 1 }}>
            <Typography variant="body2">선택 그룹:</Typography>
            <Button
              size="small"
              disabled={!selectedGroup}
              onClick={() =>
                selectedGroup && setFormState({ mode: 'edit', groupCode: selectedGroup.groupCode })
              }
            >
              수정
            </Button>
            <Button
              size="small"
              color="error"
              disabled={!selectedGroup}
              onClick={() => setDeleteTarget(selectedGroup)}
            >
              삭제
            </Button>
          </Box>
        </Paper>

        {/* 상세코드 영역: TASK-015에서 구현. 지금은 선택 안내만 표시한다. */}
        <Paper component="section" aria-label="상세코드" sx={{ p: 2, minHeight: 160 }}>
          {selectedGroup ? (
            <Typography variant="h6" component="h2">
              상세코드 - {selectedGroup.groupCode} {selectedGroup.groupName}
            </Typography>
          ) : (
            <Typography color="text.secondary">{CODE_PAGE_MESSAGES.selectGroup}</Typography>
          )}
        </Paper>
      </Box>

      {formState && (
        <GroupFormDialog
          mode={formState.mode}
          groupCode={formState.mode === 'edit' ? formState.groupCode : undefined}
          onClose={closeForm}
          onSaved={handleSaved}
          onGone={handleGone}
        />
      )}

      <NoticeDialog
        open={restoreNotice !== null}
        title={CODE_PAGE_MESSAGES.restoredTitle}
        message={restoreNotice ?? ''}
        onClose={closeRestoreNotice}
      />

      <ConfirmDialog
        open={deleteTarget !== null}
        title="그룹코드 삭제"
        confirmLabel="삭제"
        busy={deleting}
        onConfirm={() => void confirmDelete()}
        onCancel={() => setDeleteTarget(null)}
      >
        {deleteTarget ? groupDeleteConfirmText(deleteTarget) : ''}
      </ConfirmDialog>
    </Box>
  );
}
