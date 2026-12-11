import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import FormControl from '@mui/material/FormControl';
import FormControlLabel from '@mui/material/FormControlLabel';
import FormLabel from '@mui/material/FormLabel';
import Paper from '@mui/material/Paper';
import Radio from '@mui/material/Radio';
import RadioGroup from '@mui/material/RadioGroup';
import TextField from '@mui/material/TextField';
import { useState } from 'react';
import type { FormEvent } from 'react';
import { toUpperCode } from '../../utils/format';

/** 마지막으로 [조회]한 조건. detailName은 TASK-015의 일치 행 강조에 쓴다. */
export interface SearchConditions {
  groupCode: string;
  groupName: string;
  detailName: string;
  /** '' = 전체 */
  useYn: '' | 'Y' | 'N';
}

export const EMPTY_CONDITIONS: SearchConditions = {
  groupCode: '',
  groupName: '',
  detailName: '',
  useYn: '',
};

interface GroupSearchFormProps {
  onSearch: (conditions: SearchConditions) => void;
}

/** SCR-003 검색 영역(SCREEN_DESIGN 7.1). [조회]·Enter → 검색, [초기화] → 조건을 비우고 재조회. */
export default function GroupSearchForm({ onSearch }: GroupSearchFormProps) {
  const [draft, setDraft] = useState<SearchConditions>(EMPTY_CONDITIONS);

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    onSearch({
      groupCode: toUpperCode(draft.groupCode),
      groupName: draft.groupName.trim(),
      detailName: draft.detailName.trim(),
      useYn: draft.useYn,
    });
  }

  function handleReset() {
    setDraft(EMPTY_CONDITIONS);
    onSearch(EMPTY_CONDITIONS);
  }

  return (
    <Paper
      component="form"
      role="search"
      aria-label="검색 조건"
      onSubmit={handleSubmit}
      sx={{ p: 2, display: 'flex', flexWrap: 'wrap', gap: 2, alignItems: 'center' }}
    >
      <TextField
        label="그룹코드"
        size="small"
        value={draft.groupCode}
        onChange={(e) => setDraft((d) => ({ ...d, groupCode: e.target.value.toUpperCase() }))}
      />
      <TextField
        label="그룹코드명"
        size="small"
        value={draft.groupName}
        onChange={(e) => setDraft((d) => ({ ...d, groupName: e.target.value }))}
      />
      <TextField
        label="상세코드명"
        size="small"
        value={draft.detailName}
        onChange={(e) => setDraft((d) => ({ ...d, detailName: e.target.value }))}
      />
      <FormControl sx={{ flexDirection: 'row', alignItems: 'center', gap: 1 }}>
        <FormLabel id="search-use-yn-label">사용여부</FormLabel>
        <RadioGroup
          row
          aria-labelledby="search-use-yn-label"
          value={draft.useYn}
          onChange={(e) =>
            setDraft((d) => ({ ...d, useYn: e.target.value as SearchConditions['useYn'] }))
          }
        >
          <FormControlLabel value="" control={<Radio size="small" />} label="전체" />
          <FormControlLabel value="Y" control={<Radio size="small" />} label="사용" />
          <FormControlLabel value="N" control={<Radio size="small" />} label="미사용" />
        </RadioGroup>
      </FormControl>
      <Box sx={{ ml: 'auto', display: 'flex', gap: 1 }}>
        <Button type="button" onClick={handleReset}>
          초기화
        </Button>
        <Button type="submit" variant="contained">
          조회
        </Button>
      </Box>
    </Paper>
  );
}
