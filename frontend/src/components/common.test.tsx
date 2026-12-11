import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import ConfirmDialog from './ConfirmDialog';
import ErrorDialog from './ErrorDialog';
import MessageSnackbar from './MessageSnackbar';
import PaginationBar from './PaginationBar';

describe('ConfirmDialog', () => {
  it('제목·문구를 표시하고 확인/취소 콜백을 호출한다', async () => {
    const onConfirm = vi.fn();
    const onCancel = vi.fn();
    render(
      <ConfirmDialog
        open
        title="삭제 확인"
        onConfirm={onConfirm}
        onCancel={onCancel}
        confirmLabel="삭제"
      >
        상세코드 3건도 함께 삭제됩니다.
      </ConfirmDialog>,
    );

    expect(screen.getByText('상세코드 3건도 함께 삭제됩니다.')).toBeDefined();
    await userEvent.click(screen.getByRole('button', { name: '삭제' }));
    expect(onConfirm).toHaveBeenCalledOnce();
    await userEvent.click(screen.getByRole('button', { name: '취소' }));
    expect(onCancel).toHaveBeenCalledOnce();
  });

  it('처리 중(busy)에는 버튼이 비활성화된다', () => {
    render(
      <ConfirmDialog open busy title="t" onConfirm={vi.fn()} onCancel={vi.fn()}>
        x
      </ConfirmDialog>,
    );

    expect((screen.getByRole('button', { name: '확인' }) as HTMLButtonElement).disabled).toBe(true);
    expect((screen.getByRole('button', { name: '취소' }) as HTMLButtonElement).disabled).toBe(true);
  });
});

describe('ErrorDialog', () => {
  it('message와 details 목록(그룹 / 상세 구분)을 표시한다', async () => {
    const onClose = vi.fn();
    render(
      <ErrorDialog
        open
        message="복원할 수 없는 항목이 있어 복원하지 않았습니다."
        details={[
          { groupCode: 'A_GROUP', reason: '이미 복원되었거나 존재하지 않습니다.' },
          { groupCode: 'B_GROUP', detailCode: 'D01', reason: '그룹코드가 삭제된 상태입니다.' },
        ]}
        onClose={onClose}
      />,
    );

    expect(screen.getByText('복원할 수 없는 항목이 있어 복원하지 않았습니다.')).toBeDefined();
    expect(screen.getAllByRole('listitem')).toHaveLength(2);
    expect(screen.getByText('A_GROUP')).toBeDefined();
    expect(screen.getByText('B_GROUP / D01')).toBeDefined();
    expect(screen.getByText('그룹코드가 삭제된 상태입니다.')).toBeDefined();
    await userEvent.click(screen.getByRole('button', { name: '확인' }));
    expect(onClose).toHaveBeenCalledOnce();
  });

  it('details가 없으면 목록을 표시하지 않는다', () => {
    render(<ErrorDialog open message="오류" details={null} onClose={vi.fn()} />);

    expect(screen.queryByRole('list')).toBeNull();
  });
});

describe('MessageSnackbar', () => {
  it('열려 있으면 문구를 표시하고 닫기 버튼으로 닫는다', async () => {
    const onClose = vi.fn();
    render(<MessageSnackbar open message="등록되었습니다." onClose={onClose} />);

    expect(screen.getByText('등록되었습니다.')).toBeDefined();
    await userEvent.click(screen.getByRole('button', { name: /close/i }));
    expect(onClose).toHaveBeenCalled();
  });
});

describe('PaginationBar', () => {
  it('다음 페이지 이동 시 1부터 시작하는 page를 전달한다', async () => {
    const onChange = vi.fn();
    render(<PaginationBar page={1} size={20} totalElements={135} onChange={onChange} />);

    expect(screen.getByText('1-20 / 총 135건')).toBeDefined();
    await userEvent.click(screen.getByRole('button', { name: /next page/i }));
    expect(onChange).toHaveBeenCalledWith(2, 20);
  });

  it('크기 선택지는 10/20/50이고 크기를 바꾸면 1페이지로 돌아간다', async () => {
    const onChange = vi.fn();
    render(<PaginationBar page={3} size={20} totalElements={135} onChange={onChange} />);

    await userEvent.click(screen.getByRole('combobox'));
    expect(screen.getAllByRole('option').map((o) => o.textContent)).toEqual(['10', '20', '50']);
    await userEvent.click(screen.getByRole('option', { name: '50' }));
    expect(onChange).toHaveBeenCalledWith(1, 50);
  });
});
