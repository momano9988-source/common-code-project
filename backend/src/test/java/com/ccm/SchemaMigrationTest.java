package com.ccm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class SchemaMigrationTest extends IntegrationTestSupport {

    private static final String ACTOR = "tester";

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private Environment environment;

    @Test
    @DisplayName("REQ-005 컨텍스트 기동: Flyway V1 적용 후 JPA validate 설정으로 PostgreSQL 18에 접속한다")
    void 컨텍스트가_기동된다() {
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(jdbc.queryForObject("SELECT current_setting('server_version')", String.class))
                .startsWith("18.");

        List<String> tables = jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'", String.class);
        assertThat(tables).contains("code_group", "code_detail", "account", "flyway_schema_history");
    }

    @Test
    @DisplayName("REQ-005 flyway_schema_history에 V1 성공 기록이 1건 있다")
    void V1_적용_이력이_1건이다() {
        List<Map<String, Object>> rows =
                jdbc.queryForList("SELECT version, success FROM flyway_schema_history WHERE version = '1'");

        assertThat(rows).hasSize(1);
        assertThat(rows.getFirst()).containsEntry("success", true);
    }

    @Test
    @DisplayName("REQ-001-1 REQ-005 소문자 그룹코드는 ck_code_group_code 위반이다 (DEC-003)")
    void 소문자_그룹코드는_거부된다() {
        assertViolates("ck_code_group_code", () -> insertGroup("abc"));
    }

    @Test
    @DisplayName("REQ-001-1 REQ-005 같은 그룹코드 2회 등록은 uk_code_group_code 위반이다 (DB_DESIGN 2.1)")
    void 중복_그룹코드는_거부된다() {
        insertGroup("DUP_CODE");

        assertViolates("uk_code_group_code", () -> insertGroup("DUP_CODE"));
    }

    @Test
    @DisplayName("REQ-004-1 REQ-013 삭제 그룹에 deleted_at이 없으면 ck_code_group_del_info 위반이다 (AQ-17)")
    void 삭제일시_없는_삭제_그룹은_거부된다() {
        assertViolates("ck_code_group_del_info", () -> jdbc.update(
                "INSERT INTO code_group (group_code, group_name, del_yn, deleted_by, created_by, updated_by)"
                        + " VALUES (?, ?, 'Y', ?, ?, ?)",
                "DEL_GROUP", "삭제 그룹", ACTOR, ACTOR, ACTOR));
    }

    @Test
    @DisplayName("REQ-004-2 REQ-013 삭제 상세코드에 del_type이 없으면 ck_code_detail_del_info 위반이다 (DEC-014)")
    void 삭제구분_없는_삭제_상세는_거부된다() {
        Long groupId = insertParentGroup();

        // PostgreSQL CHECK는 결과가 NULL이면 통과시키므로 del_type NULL이 실제로 거부되는지 확인한다.
        assertViolates("ck_code_detail_del_info", () -> insertDeletedDetail(groupId, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"S", "G"})
    @DisplayName("REQ-004-1 REQ-004-2 REQ-013 삭제구분 S·G인 삭제 상세코드는 저장된다 (DEC-014, DEC-040)")
    void 삭제구분이_S_G인_삭제_상세는_저장된다(String delType) {
        Long groupId = insertParentGroup();

        insertDeletedDetail(groupId, delType);

        assertThat(jdbc.queryForObject(
                        "SELECT del_type FROM code_detail WHERE group_id = ? AND del_yn = 'Y'",
                        String.class,
                        groupId))
                .isEqualTo(delType);
    }

    @Test
    @DisplayName("REQ-004-2 REQ-013 허용되지 않은 삭제구분 X는 ck_code_detail_del_info 위반이다 (DEC-014, DEC-040)")
    void 허용되지_않은_삭제구분은_거부된다() {
        Long groupId = insertParentGroup();

        assertViolates("ck_code_detail_del_info", () -> insertDeletedDetail(groupId, "X"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Admin", "#SYSTEM"})
    @DisplayName("REQ-011 REQ-012 대문자 아이디와 #SYSTEM은 ck_account_login_id 위반이다 (AQ-10)")
    void 허용되지_않은_아이디는_거부된다(String loginId) {
        assertViolates("ck_account_login_id", () -> jdbc.update(
                "INSERT INTO account (login_id, password_hash, created_by, updated_by) VALUES (?, ?, ?, ?)",
                loginId, UUID.randomUUID().toString(), ACTOR, ACTOR));
    }

    private void insertGroup(String groupCode) {
        jdbc.update(
                "INSERT INTO code_group (group_code, group_name, created_by, updated_by) VALUES (?, ?, ?, ?)",
                groupCode, "테스트 그룹", ACTOR, ACTOR);
    }

    private Long insertParentGroup() {
        insertGroup("PARENT");
        return jdbc.queryForObject("SELECT group_id FROM code_group WHERE group_code = 'PARENT'", Long.class);
    }

    /** 삭제일시·삭제자를 채운 삭제 상태(del_yn='Y') 상세코드를 등록한다. */
    private void insertDeletedDetail(Long groupId, String delType) {
        jdbc.update(
                "INSERT INTO code_detail (group_id, detail_code, detail_name, del_yn, del_type,"
                        + " deleted_at, deleted_by, created_by, updated_by)"
                        + " VALUES (?, ?, ?, 'Y', ?, now(), ?, ?, ?)",
                groupId, "D1", "삭제 상세", delType, ACTOR, ACTOR, ACTOR);
    }

    private void assertViolates(String constraintName, Runnable statement) {
        assertThatThrownBy(statement::run)
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("\"" + constraintName + "\"");
    }
}
