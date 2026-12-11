import { keepPreviousData, useQuery, useQueryClient } from '@tanstack/react-query';
import Alert from '@mui/material/Alert';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Paper from '@mui/material/Paper';
import Typography from '@mui/material/Typography';
import CircularProgress from '@mui/material/CircularProgress';
import { useCallback, useState } from 'react';
import { ApiError } from '../api/client';
import { deleteDetail, listDetails } from '../api/details';
import { deleteGroup, listGroups } from '../api/groups';
import type { CodeDetail, CodeGroup } from '../api/types';
import ConfirmDialog from '../components/ConfirmDialog';
import { useFeedback } from '../components/FeedbackProvider';
import NoticeDialog from '../components/NoticeDialog';
import PaginationBar from '../components/PaginationBar';
import DetailFormDialog, {
  type DetailGone,
  type DetailSaveResult,
} from '../features/codes/DetailFormDialog';
import DetailTable from '../features/codes/DetailTable';
import GroupFormDialog, { type GroupSaveResult } from '../features/codes/GroupFormDialog';
import GroupSearchForm, {
  EMPTY_CONDITIONS,
  type SearchConditions,
} from '../features/codes/GroupSearchForm';
import GroupTable from '../features/codes/GroupTable';
import { DEFAULT_PAGE_SIZE } from '../utils/pagination';

type FormState = { mode: 'create' } | { mode: 'edit'; groupCode: string } | null;
type DetailFormState = { mode: 'create' } | { mode: 'edit'; detailCode: string } | null;

export const CODE_PAGE_MESSAGES = {
  selectGroup: '그룹코드를 선택하세요.',
  restoredTitle: '복원 안내',
  deleted: '삭제되었습니다.',
  detailLoadFailed: '상세코드 목록을 불러오지 못했습니다. 그룹코드를 다시 선택하세요.',
} as const;

/** 상세코드 삭제 확인 문구(SCREEN_DESIGN 7.5). */
export function detailDeleteConfirmText(detail: CodeDetail): string {
  return (
    `상세코드 ${detail.detailCode}(${detail.detailName})를 삭제하시겠습니까?` +
    ' 삭제된 코드는 [삭제 코드 관리]에서 복원할 수 있습니다.'
  );
}

/** 삭제 확인 문구(SCREEN_DESIGN 7.5). 하위 상세코드가 없으면 하위 안내 문장은 생략한다. */
export function groupDeleteConfirmText(group: CodeGroup): string {
  const cascade =
    group.detailCount > 0 ? ` 하위 상세코드 ${group.detailCount}건도 함께 삭제됩니다.` : '';
  return (
    `그룹코드 ${group.groupCode}(${group.groupName})를 삭제하시겠습니까?${cascade}` +
    ' 삭제된 코드는 [삭제 코드 관리]에서 복원할 수 있습니다.'
  );
}

/** SCR-003 공통코드 관리 — 검색·그룹 영역(TASK-014)과 상세 영역(TASK-015). */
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
  const [detailForm, setDetailForm] = useState<DetailFormState>(null);
  const [detailRestoreNotice, setDetailRestoreNotice] = useState<string | null>(null);
  const [detailDeleteTarget, setDetailDeleteTarget] = useState<CodeDetail | null>(null);
  const [detailDeleting, setDetailDeleting] = useState(false);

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

  // 상세코드 목록(API-06): 선택한 그룹의 전체. 선택이 없으면 조회하지 않는다.
  const detailGroupCode = selectedGroup?.groupCode ?? null;
  const detailQuery = useQuery({
    queryKey: ['details', detailGroupCode],
    queryFn: async () => {
      const groupCode = detailGroupCode ?? '';
      try {
        return await listDetails(groupCode);
      } catch (error) {
        // 5xx 등은 공통 처리가 안내했다. 그룹이 이미 삭제된 경우(404)는 안내 후 선택을 풀고 그룹 목록을 맞춘다.
        if (error instanceof ApiError && error.code === 'GROUP_NOT_FOUND') {
          showApiError(error);
          setSelected((prev) => (prev?.groupCode === groupCode ? null : prev));
          void queryClient.invalidateQueries({ queryKey: ['groups'] });
        } else if (!(error instanceof ApiError && error.handled)) {
          showApiError(error);
        }
        throw error;
      }
    },
    enabled: detailGroupCode !== null,
    gcTime: 0, // 그룹을 다시 선택할 때 이전 목록을 잠깐 보이지 않게 한다(항상 최신 조회)
  });
  const details = detailQuery.data;

  // 상세 변경(등록·수정·삭제·복원) 뒤: 상세 목록과 그룹 목록(상세수)을 다시 조회한다.
  const refreshDetails = useCallback(() => {
    void queryClient.invalidateQueries({ queryKey: ['details'] });
    void queryClient.invalidateQueries({ queryKey: ['groups'] });
  }, [queryClient]);

  function handleDetailSaved(result: DetailSaveResult) {
    setDetailForm(null);
    if (result.kind === 'restored') {
      // 재등록 복원: 서버 message를 대화상자로 안내하고 [확인] 후 재조회.
      setDetailRestoreNotice(result.message);
      return;
    }
    notify(result.message);
    refreshDetails();
  }

  function closeDetailRestoreNotice() {
    setDetailRestoreNotice(null);
    refreshDetails();
  }

  // 대상이 이미 삭제됨(404): 안내는 호출한 쪽이 했다. 그룹이 없으면 선택을 풀고, 아니면 상세만 다시 조회한다.
  const handleDetailGone = useCallback(
    (reason: DetailGone) => {
      setDetailForm(null);
      if (reason === 'GROUP_NOT_FOUND') setSelected(null);
      void queryClient.invalidateQueries({ queryKey: ['details'] });
      void queryClient.invalidateQueries({ queryKey: ['groups'] });
    },
    [queryClient],
  );
  const closeDetailForm = useCallback(() => setDetailForm(null), []);

  async function confirmDeleteDetail() {
    if (!detailDeleteTarget || detailDeleting) return;
    const target = detailDeleteTarget;
    setDetailDeleting(true);
    let changed = false;
    try {
      const response = await deleteDetail(target.groupCode, target.detailCode);
      // 결과 문구는 서버 message를 그대로 표시한다.
      notify(response.message || CODE_PAGE_MESSAGES.deleted);
      changed = true;
    } catch (error) {
      showApiError(error);
      if (error instanceof ApiError && error.code === 'GROUP_NOT_FOUND') {
        setSelected((prev) => (prev?.groupCode === target.groupCode ? null : prev));
        changed = true;
      } else if (error instanceof ApiError && error.code === 'DETAIL_NOT_FOUND') {
        changed = true;
      }
    } finally {
      setDetailDeleting(false);
      setDetailDeleteTarget(null);
      if (changed) refreshDetails();
    }
  }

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

        {/* 상세코드 영역(SCREEN_DESIGN 7.3) */}
        <Paper component="section" aria-label="상세코드" sx={{ p: 2, minHeight: 160 }}>
          {selectedGroup ? (
            <>
              <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                <Typography variant="h6" component="h2">
                  상세코드 - {selectedGroup.groupCode} {selectedGroup.groupName}
                  {details ? ` (${details.length}건)` : ''}
                </Typography>
                {/* 그룹 [등록]과 구분되도록 접근 가능한 이름을 따로 둔다 */}
                <Button
                  variant="contained"
                  size="small"
                  aria-label="상세코드 등록"
                  onClick={() => setDetailForm({ mode: 'create' })}
                >
                  등록
                </Button>
              </Box>
              {details ? (
                <DetailTable
                  items={details}
                  highlightName={conditions.detailName}
                  onEdit={(detail) =>
                    setDetailForm({ mode: 'edit', detailCode: detail.detailCode })
                  }
                  onDelete={setDetailDeleteTarget}
                />
              ) : detailQuery.isError ? (
                <Alert severity="error" sx={{ mt: 1 }}>
                  {CODE_PAGE_MESSAGES.detailLoadFailed}
                </Alert>
              ) : (
                <Box sx={{ display: 'flex', justifyContent: 'center', p: 3 }}>
                  <CircularProgress aria-label="상세코드 불러오는 중" />
                </Box>
              )}
            </>
          ) : (
            <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
              <Typography color="text.secondary">{CODE_PAGE_MESSAGES.selectGroup}</Typography>
              {/* 그룹 선택 시에만 활성 */}
              <Button variant="contained" size="small" aria-label="상세코드 등록" disabled>
                등록
              </Button>
            </Box>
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

      {detailForm && selectedGroup && (
        <DetailFormDialog
          mode={detailForm.mode}
          groupCode={selectedGroup.groupCode}
          groupName={selectedGroup.groupName}
          detailCode={detailForm.mode === 'edit' ? detailForm.detailCode : undefined}
          onClose={closeDetailForm}
          onSaved={handleDetailSaved}
          onGone={handleDetailGone}
        />
      )}

      <NoticeDialog
        open={detailRestoreNotice !== null}
        title={CODE_PAGE_MESSAGES.restoredTitle}
        message={detailRestoreNotice ?? ''}
        onClose={closeDetailRestoreNotice}
      />

      <ConfirmDialog
        open={detailDeleteTarget !== null}
        title="상세코드 삭제"
        confirmLabel="삭제"
        busy={detailDeleting}
        onConfirm={() => void confirmDeleteDetail()}
        onCancel={() => setDetailDeleteTarget(null)}
      >
        {detailDeleteTarget ? detailDeleteConfirmText(detailDeleteTarget) : ''}
      </ConfirmDialog>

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
