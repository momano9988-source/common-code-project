package com.ccm.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import com.ccm.IntegrationTestSupport;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class LikeEscaperTest extends IntegrationTestSupport {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("REQ-007 %, _, 이스케이프 문자는 이스케이프된다")
    void 와일드카드가_이스케이프된다() {
        assertThat(LikeEscaper.escape("A_B%C\\D")).isEqualTo("A\\_B\\%C\\\\D");
        assertThat(LikeEscaper.escape("ABC")).isEqualTo("ABC");
        assertThat(LikeEscaper.contains("A_B")).isEqualTo("%A\\_B%");
    }

    private List<String> search(String keyword, String operator) {
        return jdbc.queryForList(
                "SELECT v FROM (VALUES ('A_B'), ('AXB'), ('50%'), ('500'), ('C\\D'), ('CXD')) t(v) WHERE v "
                        + operator + " ? ESCAPE '\\' ORDER BY v",
                String.class,
                LikeEscaper.contains(keyword));
    }

    @Test
    @DisplayName("REQ-007 PostgreSQL LIKE: 밑줄·퍼센트·역슬래시를 문자 그대로 검색한다")
    void LIKE는_문자_그대로_검색한다() {
        assertThat(search("A_B", "LIKE")).containsExactly("A_B");
        assertThat(search("50%", "LIKE")).containsExactly("50%");
        assertThat(search("C\\D", "LIKE")).containsExactly("C\\D");
        assertThat(search("_", "LIKE")).containsExactly("A_B");
    }

    @Test
    @DisplayName("REQ-007 PostgreSQL ILIKE: 대소문자를 구분하지 않고 와일드카드는 문자 그대로다")
    void ILIKE는_대소문자를_무시하고_문자_그대로_검색한다() {
        assertThat(search("a_b", "ILIKE")).containsExactly("A_B");
        assertThat(search("%", "ILIKE")).containsExactly("50%");
    }
}
