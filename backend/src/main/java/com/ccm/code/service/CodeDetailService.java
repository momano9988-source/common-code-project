package com.ccm.code.service;

import com.ccm.code.domain.CodeDetail;
import com.ccm.code.domain.CodeGroup;
import com.ccm.code.dto.DetailCreateRequest;
import com.ccm.code.dto.DetailCreateResponse;
import com.ccm.code.dto.DetailDeleteResponse;
import com.ccm.code.dto.DetailListResponse;
import com.ccm.code.dto.DetailResponse;
import com.ccm.code.dto.DetailUpdateRequest;
import com.ccm.code.repository.CodeDetailRepository;
import com.ccm.code.repository.CodeGroupRepository;
import com.ccm.common.audit.AuditLogger;
import com.ccm.common.error.BusinessException;
import com.ccm.common.error.ErrorCode;
import com.ccm.common.util.InputNormalizer;
import java.sql.SQLException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 상세코드 처리 (ARCHITECTURE 6.1~6.4, 6.6). API 1회 = 트랜잭션 1개.
 *
 * <p>변경 API(등록·수정·삭제)는 먼저 소속 그룹 행을 잠그고(그룹 삭제와 같은 잠금 순서: 그룹 → 상세) 사용 중인지 확인한다.
 * 그룹 삭제 연쇄 UPDATE와 겹쳐 삭제된 그룹 아래에 사용 중 상세가 남는 일(ARCHITECTURE 6.2 불변식 위반)을 막기 위해서다.
 */
@Service
public class CodeDetailService {

    private static final String UNIQUE_VIOLATION = "23505";

    private final CodeGroupRepository groupRepository;
    private final CodeDetailRepository detailRepository;
    private final Clock clock;
    private final AuditLogger audit;

    public CodeDetailService(
            CodeGroupRepository groupRepository, CodeDetailRepository detailRepository, Clock clock,
            AuditLogger audit) {
        this.groupRepository = groupRepository;
        this.detailRepository = detailRepository;
        this.clock = clock;
        this.audit = audit;
    }

    /** API-06 목록: 그룹 단위 전체, 삭제 제외, 사용·미사용 모두. */
    @Transactional(readOnly = true)
    public DetailListResponse list(String groupCode) {
        CodeGroup group = activeGroup(groupCode);
        return new DetailListResponse(
                detailRepository.findByGroupIdAndDeletedFalseOrderBySortOrderAscDetailCodeAsc(group.getId()).stream()
                        .map(d -> DetailResponse.of(d, group.getGroupCode()))
                        .toList());
    }

    /** API-07 단건. 그룹 없음·삭제 → GROUP_NOT_FOUND, 상세 없음·삭제 → DETAIL_NOT_FOUND. */
    @Transactional(readOnly = true)
    public DetailResponse get(String groupCode, String detailCode) {
        CodeGroup group = activeGroup(groupCode);
        CodeDetail detail = detailRepository
                .findByGroupIdAndDetailCodeAndDeletedFalse(group.getId(), InputNormalizer.code(detailCode))
                .orElseThrow(() -> new BusinessException(ErrorCode.DETAIL_NOT_FOUND));
        return DetailResponse.of(detail, group.getGroupCode());
    }

    /** API-08 등록: 신규 / 사용 중 중복(409) / 삭제된 코드 복원(6.3). 삭제된 그룹이면 복원 포함 404. */
    @Transactional
    public DetailCreateResponse create(String groupCode, DetailCreateRequest request, String actor) {
        CodeGroup group = lockActiveGroup(groupCode);
        OffsetDateTime now = now();
        CodeDetail existing = detailRepository
                .findByGroupIdAndDetailCodeForUpdate(group.getId(), request.detailCode())
                .orElse(null);

        if (existing == null) {
            CodeDetail detail = CodeDetail.create(
                    group.getId(), request.detailCode(), request.detailName(), request.description(), request.use(),
                    request.sortOrderValue(), request.remark(), actor, now);
            try {
                detailRepository.saveAndFlush(detail);
            } catch (DataIntegrityViolationException e) {
                // 같은 신규 코드값이 동시에 INSERT된 경우(UNIQUE 위반)만 중복으로 변환한다.
                if (isUniqueViolation(e)) {
                    throw new BusinessException(ErrorCode.DETAIL_CODE_DUPLICATE);
                }
                throw e;
            }
            return new DetailCreateResponse(DetailResponse.of(detail, group.getGroupCode()), false);
        }
        if (!existing.isDeleted()) {
            throw new BusinessException(ErrorCode.DETAIL_CODE_DUPLICATE);
        }

        existing.restoreByReregistration(
                request.detailName(), request.description(), request.use(), request.sortOrderValue(),
                request.remark(), actor, now);
        detailRepository.flush();
        audit.info(
                "DETAIL_RESTORED", "actor", actor, "groupCode", group.getGroupCode(), "detailCode",
                existing.getDetailCode(), "via", "REREGISTER");
        return new DetailCreateResponse(DetailResponse.of(existing, group.getGroupCode()), true);
    }

    /** API-09 수정: 전체 덮어쓰기(마지막 저장 우선). 잠금 후 삭제 여부를 확인한다. */
    @Transactional
    public DetailResponse update(String groupCode, String detailCode, DetailUpdateRequest request, String actor) {
        CodeGroup group = lockActiveGroup(groupCode);
        CodeDetail detail = lockActiveDetail(group, detailCode);
        detail.overwrite(
                request.detailName(), request.description(), request.use(), request.sortOrderValue(),
                request.remark(), actor, now());
        detailRepository.flush();
        return DetailResponse.of(detail, group.getGroupCode());
    }

    /** API-10 삭제: {@code del_type='S'}, 삭제 정보 기록(수정자·수정일시 불변). */
    @Transactional
    public DetailDeleteResponse delete(String groupCode, String detailCode, String actor) {
        CodeGroup group = lockActiveGroup(groupCode);
        CodeDetail detail = lockActiveDetail(group, detailCode);
        detail.delete(actor, now());
        detailRepository.flush();
        audit.info(
                "DETAIL_DELETED", "actor", actor, "groupCode", group.getGroupCode(), "detailCode",
                detail.getDetailCode());
        return new DetailDeleteResponse(group.getGroupCode(), detail.getDetailCode());
    }

    private CodeGroup activeGroup(String groupCode) {
        return groupRepository
                .findByGroupCodeAndDeletedFalse(InputNormalizer.code(groupCode))
                .orElseThrow(() -> new BusinessException(ErrorCode.GROUP_NOT_FOUND));
    }

    private CodeGroup lockActiveGroup(String groupCode) {
        return groupRepository
                .findByGroupCodeForUpdate(InputNormalizer.code(groupCode))
                .filter(g -> !g.isDeleted())
                .orElseThrow(() -> new BusinessException(ErrorCode.GROUP_NOT_FOUND));
    }

    private CodeDetail lockActiveDetail(CodeGroup group, String detailCode) {
        return detailRepository
                .findByGroupIdAndDetailCodeForUpdate(group.getId(), InputNormalizer.code(detailCode))
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new BusinessException(ErrorCode.DETAIL_NOT_FOUND));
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
