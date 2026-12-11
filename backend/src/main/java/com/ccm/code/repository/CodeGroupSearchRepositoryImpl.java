package com.ccm.code.repository;

import com.ccm.code.domain.CodeDetail;
import com.ccm.code.domain.CodeGroup;
import com.ccm.common.api.PageQuery;
import com.ccm.common.util.LikeEscaper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;

/**
 * Criteria 기반 동적 검색. 부분 일치는 {@code %}·{@code _}·{@code \}를 이스케이프하고 ESCAPE 문자를 지정한다.
 * 코드값은 LIKE(대문자 변환 후 입력), 코드명은 PostgreSQL ILIKE(대소문자 무시).
 */
public class CodeGroupSearchRepositoryImpl implements CodeGroupSearchRepository {

    @PersistenceContext
    private EntityManager em;

    @Override
    public List<GroupWithDetailCount> search(GroupSearchCondition condition, PageQuery page) {
        HibernateCriteriaBuilder cb = (HibernateCriteriaBuilder) em.getCriteriaBuilder();
        CriteriaQuery<Tuple> query = cb.createTupleQuery();
        Root<CodeGroup> g = query.from(CodeGroup.class);

        Subquery<Long> detailCount = query.subquery(Long.class);
        Root<CodeDetail> d = detailCount.from(CodeDetail.class);
        detailCount.select(cb.count(d))
                .where(cb.equal(d.get("groupId"), g.get("id")), cb.isFalse(d.get("deleted")));

        query.multiselect(g.alias("g"), detailCount.alias("c"))
                .where(predicates(cb, query, g, condition).toArray(Predicate[]::new))
                .orderBy(cb.asc(g.get("sortOrder")), cb.asc(g.get("groupCode")));

        return em.createQuery(query)
                .setFirstResult((page.page() - 1) * page.size())
                .setMaxResults(page.size())
                .getResultList()
                .stream()
                .map(t -> new GroupWithDetailCount(t.get("g", CodeGroup.class), t.get("c", Long.class)))
                .toList();
    }

    @Override
    public long count(GroupSearchCondition condition) {
        HibernateCriteriaBuilder cb = (HibernateCriteriaBuilder) em.getCriteriaBuilder();
        CriteriaQuery<Long> query = cb.createQuery(Long.class);
        Root<CodeGroup> g = query.from(CodeGroup.class);
        query.select(cb.count(g)).where(predicates(cb, query, g, condition).toArray(Predicate[]::new));
        return em.createQuery(query).getSingleResult();
    }

    private static List<Predicate> predicates(
            HibernateCriteriaBuilder cb, CriteriaQuery<?> query, Root<CodeGroup> g, GroupSearchCondition c) {
        List<Predicate> list = new ArrayList<>();
        list.add(cb.isFalse(g.get("deleted"))); // 삭제 그룹 제외(DEC-015)
        if (c.groupCode() != null) {
            list.add(cb.like(g.get("groupCode"), LikeEscaper.contains(c.groupCode()), LikeEscaper.ESCAPE_CHAR));
        }
        if (c.groupName() != null) {
            list.add(cb.ilike(g.get("groupName"), LikeEscaper.contains(c.groupName()), LikeEscaper.ESCAPE_CHAR));
        }
        if (c.detailName() != null) {
            // DEC-027: 사용 중 상세코드 중 이름이 일치하는 것이 있는 그룹
            Subquery<Integer> exists = query.subquery(Integer.class);
            Root<CodeDetail> d = exists.from(CodeDetail.class);
            exists.select(cb.literal(1))
                    .where(
                            cb.equal(d.get("groupId"), g.get("id")),
                            cb.isFalse(d.get("deleted")),
                            cb.ilike(d.get("detailName"), LikeEscaper.contains(c.detailName()), LikeEscaper.ESCAPE_CHAR));
            list.add(cb.exists(exists));
        }
        if (c.use() != null) {
            list.add(c.use() ? cb.isTrue(g.get("use")) : cb.isFalse(g.get("use")));
        }
        return list;
    }
}
