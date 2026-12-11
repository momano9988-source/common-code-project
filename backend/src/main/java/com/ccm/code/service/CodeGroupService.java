package com.ccm.code.service;

import com.ccm.code.domain.CodeGroup;
import com.ccm.code.domain.DeleteType;
import com.ccm.code.dto.GroupCreateRequest;
import com.ccm.code.dto.GroupCreateResponse;
import com.ccm.code.dto.GroupDeleteResponse;
import com.ccm.code.dto.GroupResponse;
import com.ccm.code.dto.GroupUpdateRequest;
import com.ccm.code.repository.CodeDetailRepository;
import com.ccm.code.repository.CodeGroupRepository;
import com.ccm.code.repository.GroupSearchCondition;
import com.ccm.code.repository.GroupWithDetailCount;
import com.ccm.common.api.PageQuery;
import com.ccm.common.api.PageResponse;
import com.ccm.common.audit.AuditLogger;
import com.ccm.common.error.BusinessException;
import com.ccm.common.error.ErrorCode;
import com.ccm.common.util.InputNormalizer;
import java.sql.SQLException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 그룹코드 처리 (ARCHITECTURE 6.1~6.4, 6.6). API 1회 = 트랜잭션 1개. 삭제·복원 시각은 트랜잭션당 한 번 취득한
 * 값을 그룹과 하위 상세코드에 동일하게 기록한다. 감사 사용자는 컨트롤러가 {@code CurrentUser}에서 얻어 넘긴다.
 */
@Service
public class CodeGroupService {

    private static final String UNIQUE_VIOLATION = "23505";

    private final CodeGroupRepository groupRepository;
    private final CodeDetailRepository detailRepository;
    private final Clock clock;
    private final AuditLogger audit;

    public CodeGroupService(
            CodeGroupRepository groupRepository, CodeDetailRepository detailRepository, Clock clock,
            AuditLogger audit) {
        this.groupRepository = groupRepository;
        this.detailRepository = detailRepository;
        this.clock = clock;
        this.audit = audit;
    }

    /** API-01 목록. */
    @Transactional(readOnly = true)
    public PageResponse<GroupResponse> search(GroupSearchCondition condition, PageQuery page) {
        long total = groupRepository.count(condition);
        List<GroupResponse> items = total == 0
                ? List.of()
                : groupRepository.search(condition, page).stream()
                        .map(r -> GroupResponse.of(r.group(), r.detailCount()))
                        .toList();
        return PageResponse.of(items, page, total);
    }

    /** API-02 단건. 없음·삭제 → 404. */
    @Transactional(readOnly = true)
    public GroupResponse get(String groupCode) {
        CodeGroup group = groupRepository
                .findByGroupCodeAndDeletedFalse(InputNormalizer.code(groupCode))
                .orElseThrow(() -> new BusinessException(ErrorCode.GROUP_NOT_FOUND));
        return GroupResponse.of(group, detailRepository.countByGroupIdAndDeletedFalse(group.getId()));
    }

    /** API-03 등록: 신규 / 사용 중 중복(409) / 삭제된 코드 복원(6.3). */
    @Transactional
    public GroupCreateResponse create(GroupCreateRequest request, String actor) {
        OffsetDateTime now = now();
        CodeGroup existing = groupRepository.findByGroupCodeForUpdate(request.groupCode()).orElse(null);

        if (existing == null) {
            CodeGroup group = CodeGroup.create(
                    request.groupCode(), request.groupName(), request.description(), request.use(),
                    request.sortOrderValue(), request.remark(), actor, now);
            try {
                groupRepository.saveAndFlush(group);
            } catch (DataIntegrityViolationException e) {
                // 동시에 같은 신규 코드값이 INSERT된 경우(UNIQUE 위반)만 중복으로 변환한다.
                if (isUniqueViolation(e)) {
                    throw new BusinessException(ErrorCode.GROUP_CODE_DUPLICATE);
                }
                throw e;
            }
            return new GroupCreateResponse(GroupResponse.of(group, 0), false, 0);
        }
        if (!existing.isDeleted()) {
            throw new BusinessException(ErrorCode.GROUP_CODE_DUPLICATE);
        }

        existing.restoreByReregistration(
                request.groupName(), request.description(), request.use(), request.sortOrderValue(),
                request.remark(), actor, now);
        // 벌크 UPDATE는 그룹 변경을 먼저 flush하고, 실행 후 영속성 컨텍스트를 비운다.
        int restored = detailRepository.restoreCascaded(existing.getId(), DeleteType.GROUP, actor, now);
        long detailCount = detailRepository.countByGroupIdAndDeletedFalse(existing.getId());
        audit.info(
                "GROUP_RESTORED", "actor", actor, "groupCode", existing.getGroupCode(), "via", "REREGISTER",
                "restoredDetailCount", restored);
        return new GroupCreateResponse(GroupResponse.of(existing, detailCount), true, restored);
    }

    /** API-04 수정: 전체 덮어쓰기(마지막 저장 우선). 잠금 후 삭제 여부를 확인한다. */
    @Transactional
    public GroupResponse update(String groupCode, GroupUpdateRequest request, String actor) {
        CodeGroup group = lockActive(groupCode);
        group.overwrite(
                request.groupName(), request.description(), request.use(), request.sortOrderValue(),
                request.remark(), actor, now());
        groupRepository.flush();
        return GroupResponse.of(group, detailRepository.countByGroupIdAndDeletedFalse(group.getId()));
    }

    /** API-05 삭제: 그룹 논리 삭제 + 사용 중 상세 {@code G} 연쇄 삭제. */
    @Transactional
    public GroupDeleteResponse delete(String groupCode, String actor) {
        CodeGroup group = lockActive(groupCode);
        group.delete(actor, now());
        int cascaded = detailRepository.cascadeDelete(group.getId(), DeleteType.GROUP, actor, group.getDeletedAt());
        audit.info(
                "GROUP_DELETED", "actor", actor, "groupCode", group.getGroupCode(), "cascadedDetailCount", cascaded);
        return new GroupDeleteResponse(group.getGroupCode(), cascaded);
    }

    private CodeGroup lockActive(String groupCode) {
        return groupRepository
                .findByGroupCodeForUpdate(InputNormalizer.code(groupCode))
                .filter(g -> !g.isDeleted())
                .orElseThrow(() -> new BusinessException(ErrorCode.GROUP_NOT_FOUND));
    }

    /** 트랜잭션당 한 번 취득. DB(timestamptz)의 마이크로초 정밀도에 맞춰 자른다. */
    private OffsetDateTime now() {
        return OffsetDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    private static boolean isUniqueViolation(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && UNIQUE_VIOLATION.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
