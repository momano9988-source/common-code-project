package com.ccm.code.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ccm.common.support.CommonWebTestSupport;
import com.ccm.common.support.TestAuth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 그룹코드 API(API-01~05) 통합 테스트. 테스트마다 고유 접두어의 코드만 만들고 끝나면 지운다. */
class CodeGroupApiTest extends CommonWebTestSupport {

    @Autowired
    private JdbcTemplate jdbc;

    /** 이 테스트가 만드는 그룹코드의 공통 접두어(7자). 목록 검색은 이 접두어로 범위를 좁힌다. */
    private String prefix;

    @BeforeEach
    void setUpPrefix() {
        prefix = "Z" + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }

    @AfterEach
    void cleanUpCodes() {
        jdbc.update(
                "DELETE FROM code_detail WHERE group_id IN (SELECT group_id FROM code_group WHERE group_code LIKE ?)",
                prefix + "%");
        jdbc.update("DELETE FROM code_group WHERE group_code LIKE ?", prefix + "%");
    }

    // ---------- 도우미 ----------

    private String code(String suffix) {
        return prefix + suffix;
    }

    private static String q(String v) {
        if (v == null) {
            return "null";
        }
        return "\"" + v.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\t", "\\t")
                .replace("\r", "\\r") + "\"";
    }

    /** sortOrder는 JSON 원문으로 넣는다(숫자는 그대로, 문자열은 따옴표 포함해서 전달). */
    private static String json(String code, String name, String useYn, Object sortOrder) {
        return "{\"groupCode\":%s,\"groupName\":%s,\"useYn\":%s,\"sortOrder\":%s}"
                .formatted(q(code), q(name), q(useYn), sortOrder);
    }

    private ResultActions postGroup(String body) throws Exception {
        return mockMvc.perform(post("/api/groups").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions putGroup(String code, String body) throws Exception {
        return mockMvc.perform(put("/api/groups/" + code).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long insertGroup(String code, String name, String useYn, int sort, boolean deleted) {
        String del = deleted ? "Y" : "N";
        jdbc.update(
                "INSERT INTO code_group (group_code, group_name, use_yn, sort_order, del_yn, deleted_at, deleted_by,"
                        + " created_by, created_at, updated_by, updated_at)"
                        + " VALUES (?, ?, ?, ?, ?, CASE WHEN ? = 'Y' THEN now() END,"
                        + " CASE WHEN ? = 'Y' THEN 'deleter' END,"
                        + " 'seeder', now() - interval '1 day', 'seeder', now() - interval '1 day')",
                code, name, useYn, sort, del, del, del);
        return jdbc.queryForObject("SELECT group_id FROM code_group WHERE group_code = ?", Long.class, code);
    }

    /** delType이 null이면 사용 중, "S"/"G"이면 해당 구분으로 삭제된 상세. */
    private void insertDetail(long groupId, String detailCode, String name, String useYn, String delType) {
        boolean del = delType != null;
        jdbc.update(
                "INSERT INTO code_detail (group_id, detail_code, detail_name, use_yn, del_yn, del_type, deleted_at,"
                        + " deleted_by, created_by, created_at, updated_by, updated_at)"
                        + " VALUES (?, ?, ?, ?, ?, ?, CASE WHEN ? THEN now() - interval '1 hour' END,"
                        + " CASE WHEN ? THEN 'olddeleter' END, 'seeder', now() - interval '2 day', 'seeder',"
                        + " now() - interval '2 day')",
                groupId, detailCode, name, useYn, del ? "Y" : "N", delType, del, del);
    }

    private Map<String, Object> groupRow(String code) {
        return jdbc.queryForMap("SELECT * FROM code_group WHERE group_code = ?", code);
    }

    private List<Map<String, Object>> detailRows(String groupCode) {
        return jdbc.queryForList(
                "SELECT d.* FROM code_detail d JOIN code_group g ON g.group_id = d.group_id"
                        + " WHERE g.group_code = ? ORDER BY d.detail_code",
                groupCode);
    }

    private MockHttpServletRequestBuilder listBy(String... params) {
        MockHttpServletRequestBuilder b = get("/api/groups");
        for (int i = 0; i < params.length; i += 2) {
            b.param(params[i], params[i + 1]);
        }
        return b;
    }

    // ---------- API-03 등록 ----------

    @Test
    @DisplayName("REQ-001-1 REQ-008 신규 등록: 201, restored=false, 정규화(공백 제거·대문자·빈 설명 null), 감사 컬럼=로그인 아이디")
    void 신규_등록() throws Exception {
        String lower = " " + prefix.toLowerCase() + "a_1 ";
        postGroup("{\"groupCode\":%s,\"groupName\":\"  이름  \",\"description\":\"  \",\"useYn\":\"Y\",\"remark\":\" 비고 \"}"
                        .formatted(q(lower)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("등록되었습니다."))
                .andExpect(jsonPath("$.data.restored").value(false))
                .andExpect(jsonPath("$.data.restoredDetailCount").value(0))
                .andExpect(jsonPath("$.data.group.groupCode").value(code("A_1")))
                .andExpect(jsonPath("$.data.group.groupName").value("이름"))
                .andExpect(jsonPath("$.data.group.description").value(nullValue()))
                .andExpect(jsonPath("$.data.group.remark").value("비고"))
                .andExpect(jsonPath("$.data.group.useYn").value("Y"))
                .andExpect(jsonPath("$.data.group.sortOrder").value(0))
                .andExpect(jsonPath("$.data.group.detailCount").value(0))
                .andExpect(jsonPath("$.data.group.createdBy").value(defaultAccount.loginId()))
                .andExpect(jsonPath("$.data.group.updatedBy").value(defaultAccount.loginId()))
                .andExpect(jsonPath("$.data.group.createdAt").value(endsWith("+09:00")));

        Map<String, Object> row = groupRow(code("A_1"));
        assertThat(row.get("created_by")).isEqualTo(defaultAccount.loginId());
        assertThat(row.get("created_at")).isEqualTo(row.get("updated_at"));
        assertThat(row.get("del_yn")).isEqualTo("N");
    }

    @Test
    @DisplayName("REQ-001-1 등록 검증: 코드 형식·길이·필수는 VALIDATION_FAILED, 사유는 표준 문구(필수는 1건만)")
    void 등록_코드_검증() throws Exception {
        for (String bad : new String[] {"AB-C", "AB C", "가나", "A".repeat(21)}) {
            postGroup(json(bad, "n", "Y", 0))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("groupCode"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason")
                            .value("영문 대문자, 숫자, 밑줄(_)만 20자 이내로 입력할 수 있습니다."));
        }
        for (String empty : new String[] {null, "", "   "}) {
            postGroup(json(empty, "n", "Y", 0))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.fieldErrors.length()").value(1))
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("groupCode"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("필수 입력 항목입니다."));
        }
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM code_group WHERE group_code LIKE ?", Long.class, prefix + "%"))
                .isZero();
    }

    @Test
    @DisplayName("REQ-001-1 REQ-003-1 RV-001-4 이름이 공백·탭·줄바꿈뿐이면 거부(등록·수정), 100자는 허용·101자는 거부")
    void 이름_검증() throws Exception {
        String c = code("N1");
        for (String blank : new String[] {"", "   ", "\t", "\n", " \t\r\n ", null}) {
            postGroup(json(c, blank, "Y", 0))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("groupName"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("필수 입력 항목입니다."));
        }
        postGroup(json(c, "가".repeat(101), "Y", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("100자 이내로 입력하세요."));
        postGroup(json(c, "가".repeat(100), "Y", 0)).andExpect(status().isCreated());

        for (String blank : new String[] {"\t", "\n", " \t\r\n "}) {
            putGroup(c, "{\"groupName\":%s,\"useYn\":\"Y\"}".formatted(q(blank)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("groupName"));
        }
        assertThat(groupRow(c).get("group_name")).isEqualTo("가".repeat(100));
    }

    @Test
    @DisplayName("REQ-001-1 설명·비고 500자 제한, 사용여부는 문자열로 받아 Y/N 외 값은 VALIDATION_FAILED(BAD_REQUEST 아님)")
    void 설명_비고_사용여부_검증() throws Exception {
        String tooLong = "{\"groupCode\":%s,\"groupName\":\"n\",\"useYn\":\"Y\",\"description\":%s,\"remark\":%s}"
                .formatted(q(code("D1")), q("a".repeat(501)), q("b".repeat(501)));
        postGroup(tooLong)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors.length()").value(2));
        String ok = "{\"groupCode\":%s,\"groupName\":\"n\",\"useYn\":\"Y\",\"description\":%s,\"remark\":%s}"
                .formatted(q(code("D1")), q("a".repeat(500)), q("b".repeat(500)));
        postGroup(ok).andExpect(status().isCreated());

        for (String bad : new String[] {"X", "y", "YN", " Y"}) {
            postGroup(json(code("U1"), "n", bad, 0))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("useYn"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("Y 또는 N을 입력하세요."));
        }
        postGroup(json(code("U1"), "n", null, 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("필수 입력 항목입니다."));
        // JSON 타입 불일치(문자열 자리에 객체)는 BAD_REQUEST
        postGroup("{\"groupCode\":\"" + code("U1") + "\",\"groupName\":\"n\",\"useYn\":{\"a\":1}}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    @Test
    @DisplayName("REQ-006 정렬순서: 0~9999 정수, 생략·null은 0, 범위 밖·소수는 VALIDATION_FAILED, 문자열 abc는 BAD_REQUEST")
    void 정렬순서_검증() throws Exception {
        for (Object bad : new Object[] {-1, 10000, 1.5, 99999999999L}) {
            postGroup(json(code("S1"), "n", "Y", bad))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("sortOrder"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("0~9999 사이의 숫자를 입력하세요."));
        }
        postGroup(json(code("S1"), "n", "Y", "\"abc\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));

        postGroup(json(code("S1"), "n", "Y", 9999)).andExpect(jsonPath("$.data.group.sortOrder").value(9999));
        postGroup(json(code("S2"), "n", "Y", 0)).andExpect(jsonPath("$.data.group.sortOrder").value(0));
        postGroup(json(code("S3"), "n", "Y", 7.0)).andExpect(jsonPath("$.data.group.sortOrder").value(7));
        postGroup(json(code("S4"), "n", "Y", "null")).andExpect(jsonPath("$.data.group.sortOrder").value(0));
        postGroup("{\"groupCode\":\"" + code("S5") + "\",\"groupName\":\"n\",\"useYn\":\"N\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.group.sortOrder").value(0))
                .andExpect(jsonPath("$.data.group.useYn").value("N"));
    }

    @Test
    @DisplayName("REQ-001-1 사용 중인 같은 코드값(대소문자·공백 무시) 등록은 409 GROUP_CODE_DUPLICATE, 기존 행 불변")
    void 사용_중_중복은_409() throws Exception {
        insertGroup(code("DUP"), "기존", "Y", 3, false);

        postGroup(json(" " + code("DUP").toLowerCase() + " ", "새이름", "N", 9))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("GROUP_CODE_DUPLICATE"))
                .andExpect(jsonPath("$.error.message").value("이미 등록된 그룹코드입니다."));

        Map<String, Object> row = groupRow(code("DUP"));
        assertThat(row.get("group_name")).isEqualTo("기존");
        assertThat(row.get("sort_order")).isEqualTo(3);
    }

    @Test
    @DisplayName("REQ-001-1 DEC-013 DEC-024 DEC-025 삭제된 코드 재등록: 입력값 덮어쓰기 복원, G만 복원·S는 삭제 유지, 등록 정보 유지·수정 정보 갱신")
    void 삭제된_그룹_재등록은_복원한다() throws Exception {
        String c = code("RST");
        long id = insertGroup(c, "옛이름", "N", 5, true);
        insertDetail(id, "G1", "그룹연동1", "Y", "G");
        insertDetail(id, "G2", "그룹연동2", "N", "G");
        insertDetail(id, "S1", "개별삭제", "Y", "S");
        Map<String, Object> before = groupRow(c);

        postGroup("{\"groupCode\":%s,\"groupName\":\"새이름\",\"description\":\"새설명\",\"useYn\":\"Y\","
                        .formatted(q(c.toLowerCase())) + "\"sortOrder\":2,\"remark\":\"새비고\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(
                        "삭제되었던 그룹코드 " + c + "를 입력한 내용으로 복원했습니다. 함께 삭제되었던 상세코드 2건도 복원했습니다."))
                .andExpect(jsonPath("$.data.restored").value(true))
                .andExpect(jsonPath("$.data.restoredDetailCount").value(2))
                .andExpect(jsonPath("$.data.group.groupName").value("새이름"))
                .andExpect(jsonPath("$.data.group.description").value("새설명"))
                .andExpect(jsonPath("$.data.group.useYn").value("Y"))
                .andExpect(jsonPath("$.data.group.sortOrder").value(2))
                .andExpect(jsonPath("$.data.group.remark").value("새비고"))
                .andExpect(jsonPath("$.data.group.detailCount").value(2))
                .andExpect(jsonPath("$.data.group.createdBy").value("seeder"))
                .andExpect(jsonPath("$.data.group.updatedBy").value(defaultAccount.loginId()));

        Map<String, Object> after = groupRow(c);
        assertThat(after.get("group_id")).isEqualTo(before.get("group_id")); // 새 행이 아니라 기존 행 복원
        assertThat(after.get("del_yn")).isEqualTo("N");
        assertThat(after.get("deleted_at")).isNull();
        assertThat(after.get("deleted_by")).isNull();
        assertThat(after.get("created_at")).isEqualTo(before.get("created_at"));
        assertThat(after.get("created_by")).isEqualTo("seeder");
        assertThat(after.get("updated_by")).isEqualTo(defaultAccount.loginId());
        assertThat(after.get("updated_at")).isNotEqualTo(before.get("updated_at"));

        List<Map<String, Object>> details = detailRows(c);
        assertThat(details).hasSize(3);
        Map<String, Object> g1 = details.get(0);
        assertThat(g1.get("del_yn")).isEqualTo("N");
        assertThat(g1.get("del_type")).isNull();
        assertThat(g1.get("deleted_at")).isNull();
        assertThat(g1.get("deleted_by")).isNull();
        assertThat(g1.get("updated_by")).isEqualTo(defaultAccount.loginId());
        assertThat(g1.get("updated_at")).isEqualTo(after.get("updated_at")); // 같은 시각
        assertThat(g1.get("created_by")).isEqualTo("seeder");
        assertThat(details.get(1).get("del_yn")).isEqualTo("N");
        Map<String, Object> s1 = details.get(2);
        assertThat(s1.get("del_yn")).isEqualTo("Y");
        assertThat(s1.get("del_type")).isEqualTo("S");
        assertThat(s1.get("deleted_by")).isEqualTo("olddeleter");
        assertThat(s1.get("updated_by")).isEqualTo("seeder");
    }

    @Test
    @DisplayName("REQ-001-1 복원 메시지: 함께 복원된 상세가 0건이면 뒷문장을 생략한다(S만 있는 경우)")
    void 복원_메시지_n이_0이면_뒷문장_생략() throws Exception {
        String c = code("RS0");
        long id = insertGroup(c, "옛", "Y", 0, true);
        insertDetail(id, "S1", "개별", "Y", "S");

        postGroup(json(c, "새", "Y", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("삭제되었던 그룹코드 " + c + "를 입력한 내용으로 복원했습니다."))
                .andExpect(jsonPath("$.data.restoredDetailCount").value(0))
                .andExpect(jsonPath("$.data.group.detailCount").value(0));
        assertThat(detailRows(c).getFirst().get("del_yn")).isEqualTo("Y");
    }

    @Test
    @DisplayName("REQ-001-1 동시 신규 등록 2건(같은 코드) → 201 1건 + 409 1건, 그룹 1행")
    void 동시_신규_등록() throws Exception {
        String c = code("PAR");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                Callable<Integer> task = () -> {
                    start.await();
                    return postGroup(json(c, "동시", "Y", 0)).andReturn().getResponse().getStatus();
                };
                futures.add(pool.submit(task));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> f : futures) {
                statuses.add(f.get(30, TimeUnit.SECONDS));
            }
            assertThat(statuses).containsExactlyInAnyOrder(201, 409);
        } finally {
            pool.shutdownNow();
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM code_group WHERE group_code = ?", Long.class, c))
                .isEqualTo(1);
    }

    // ---------- API-02 단건 ----------

    @Test
    @DisplayName("REQ-002-1 단건 조회: 대소문자 무관, detailCount는 사용 중 상세만, 없음·삭제는 404 GROUP_NOT_FOUND")
    void 단건_조회() throws Exception {
        long id = insertGroup(code("ONE"), "하나", "Y", 1, false);
        insertDetail(id, "A", "a", "Y", null);
        insertDetail(id, "B", "b", "N", null); // 미사용도 사용 중(삭제 아님)으로 센다
        insertDetail(id, "C", "c", "Y", "S");
        insertDetail(id, "D", "d", "Y", "G");
        insertGroup(code("DEL"), "삭제", "Y", 1, true);

        mockMvc.perform(get("/api/groups/" + code("ONE").toLowerCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.groupCode").value(code("ONE")))
                .andExpect(jsonPath("$.data.groupName").value("하나"))
                .andExpect(jsonPath("$.data.detailCount").value(2))
                .andExpect(jsonPath("$.data.createdBy").value("seeder"));
        for (String missing : new String[] {code("DEL"), code("NONE")}) {
            mockMvc.perform(get("/api/groups/" + missing))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("GROUP_NOT_FOUND"))
                    .andExpect(jsonPath("$.error.message").value("그룹코드를 찾을 수 없습니다."));
        }
    }

    // ---------- API-01 목록 ----------

    @Test
    @DisplayName("REQ-002-1 REQ-007 목록: 조건 없음 = 삭제 제외 전체, 정렬순서 → 그룹코드, detailCount, 응답 형식")
    void 목록_정렬과_형식() throws Exception {
        long b = insertGroup(code("B"), "비", "Y", 2, false);
        insertGroup(code("A"), "에이", "N", 2, false);
        insertGroup(code("C"), "씨", "Y", 1, false);
        insertGroup(code("X"), "삭제됨", "Y", 0, true);
        insertDetail(b, "D1", "d", "Y", null);
        insertDetail(b, "D2", "d", "Y", "S");

        mockMvc.perform(listBy("groupCode", prefix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.totalPages").value(1))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(20))
                .andExpect(jsonPath("$.data.items[0].groupCode").value(code("C")))
                .andExpect(jsonPath("$.data.items[1].groupCode").value(code("A")))
                .andExpect(jsonPath("$.data.items[2].groupCode").value(code("B")))
                .andExpect(jsonPath("$.data.items[2].detailCount").value(1))
                .andExpect(jsonPath("$.data.items[0].detailCount").value(0))
                .andExpect(jsonPath("$.data.items[1].useYn").value("N"));
    }

    @Test
    @DisplayName("REQ-007 검색 groupCode: 소문자 입력도 대문자 변환 후 부분 일치, '_'는 와일드카드가 아니라 문자 그대로")
    void 검색_그룹코드() throws Exception {
        insertGroup(code("A_B"), "n", "Y", 0, false);
        insertGroup(code("AXB"), "n", "Y", 0, false);

        mockMvc.perform(listBy("groupCode", (prefix + "A_B").toLowerCase()))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].groupCode").value(code("A_B")));
        mockMvc.perform(listBy("groupCode", prefix + "AX")).andExpect(jsonPath("$.data.totalElements").value(1));
        mockMvc.perform(listBy("groupCode", prefix)).andExpect(jsonPath("$.data.totalElements").value(2));
        // '%'는 와일드카드가 아니므로 코드값에 없는 문자 → 0건
        mockMvc.perform(listBy("groupCode", "%")).andExpect(jsonPath("$.data.totalElements").value(0));
        mockMvc.perform(listBy("groupCode", prefix + "A_")).andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    @DisplayName("REQ-007 검색 groupName: 대소문자 무시 부분 일치, % _ \\ 는 문자 그대로")
    void 검색_그룹코드명() throws Exception {
        insertGroup(code("N1"), "Hello World", "Y", 1, false);
        insertGroup(code("N2"), "100% done", "Y", 2, false);
        insertGroup(code("N3"), "a_b", "Y", 3, false);
        insertGroup(code("N4"), "axb", "Y", 4, false);
        insertGroup(code("N5"), "back\\slash", "Y", 5, false);

        mockMvc.perform(listBy("groupCode", prefix, "groupName", "hello WORLD"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].groupCode").value(code("N1")));
        mockMvc.perform(listBy("groupCode", prefix, "groupName", "0% d"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].groupCode").value(code("N2")));
        mockMvc.perform(listBy("groupCode", prefix, "groupName", "a_b"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].groupCode").value(code("N3")));
        mockMvc.perform(listBy("groupCode", prefix, "groupName", "k\\s"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].groupCode").value(code("N5")));
        // 단독 % 는 "100% done" 하나만, 단독 _ 는 "a_b" 하나만 일치
        mockMvc.perform(listBy("groupCode", prefix, "groupName", "%"))
                .andExpect(jsonPath("$.data.totalElements").value(1));
        mockMvc.perform(listBy("groupCode", prefix, "groupName", "_"))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    @DisplayName("REQ-007 DEC-027 검색 detailName: 사용 중 상세 중 일치(대소문자 무시)하는 그룹만, 삭제된 상세(S·G)는 대상 아님")
    void 검색_상세코드명() throws Exception {
        long g1 = insertGroup(code("G1"), "g1", "Y", 1, false);
        long g2 = insertGroup(code("G2"), "g2", "Y", 2, false);
        long g3 = insertGroup(code("G3"), "g3", "Y", 3, false);
        long g4 = insertGroup(code("G4"), "g4", "Y", 4, false);
        insertDetail(g1, "D1", "Alpha 100%", "N", null); // 미사용 상세도 대상(사용 중 = 삭제 아님)
        insertDetail(g1, "D2", "alphabet", "Y", null); // 한 그룹에 둘 일치해도 그룹은 1건
        insertDetail(g2, "D1", "ALPHA", "Y", "S");
        insertDetail(g3, "D1", "alpha", "Y", "G");
        insertDetail(g4, "D1", "beta", "Y", null);

        mockMvc.perform(listBy("groupCode", prefix, "detailName", "ALPHA"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].groupCode").value(code("G1")))
                .andExpect(jsonPath("$.data.items[0].detailCount").value(2));
        mockMvc.perform(listBy("groupCode", prefix, "detailName", "0%"))
                .andExpect(jsonPath("$.data.totalElements").value(1));
        mockMvc.perform(listBy("groupCode", prefix, "detailName", "%"))
                .andExpect(jsonPath("$.data.totalElements").value(1)); // 'Alpha 100%' 만 '%' 포함
    }

    @Test
    @DisplayName("REQ-006 REQ-007 검색 useYn: Y/N 필터, 생략·빈 값은 전체, 그 외 값은 400 VALIDATION_FAILED")
    void 검색_사용여부() throws Exception {
        insertGroup(code("Y1"), "y", "Y", 1, false);
        insertGroup(code("Y2"), "y", "Y", 2, false);
        insertGroup(code("N1"), "n", "N", 3, false);

        mockMvc.perform(listBy("groupCode", prefix, "useYn", "Y")).andExpect(jsonPath("$.data.totalElements").value(2));
        mockMvc.perform(listBy("groupCode", prefix, "useYn", "N")).andExpect(jsonPath("$.data.totalElements").value(1));
        mockMvc.perform(listBy("groupCode", prefix, "useYn", "")).andExpect(jsonPath("$.data.totalElements").value(3));
        mockMvc.perform(listBy("groupCode", prefix)).andExpect(jsonPath("$.data.totalElements").value(3));
        for (String bad : new String[] {"X", "y", "true"}) {
            mockMvc.perform(listBy("useYn", bad))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("useYn"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("Y 또는 N을 입력하세요."));
        }
    }

    @Test
    @DisplayName("REQ-007 검색 조건 조합(AND)과 빈 문자열·공백 = 조건 없음")
    void 검색_조합과_빈_조건() throws Exception {
        long a = insertGroup(code("A1"), "공통코드", "Y", 1, false);
        long b = insertGroup(code("A2"), "공통코드", "N", 2, false);
        insertGroup(code("B1"), "다른코드", "Y", 3, false);
        insertDetail(a, "D", "상세", "Y", null);
        insertDetail(b, "D", "상세", "Y", null);

        mockMvc.perform(listBy("groupCode", prefix + "A", "groupName", "공통", "detailName", "상세", "useYn", "Y"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].groupCode").value(code("A1")));
        mockMvc.perform(listBy("groupCode", prefix, "groupName", "  ", "detailName", "", "useYn", ""))
                .andExpect(jsonPath("$.data.totalElements").value(3));
        mockMvc.perform(listBy("groupCode", prefix, "groupName", "공통", "useYn", "N"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].groupCode").value(code("A2")));
        mockMvc.perform(listBy("groupCode", prefix, "groupName", "없는이름"))
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.data.totalPages").value(0))
                .andExpect(jsonPath("$.data.items.length()").value(0));
    }

    @Test
    @DisplayName("REQ-007 서버 페이징: size 10, 마지막 페이지 일부, 범위 밖 page는 빈 items, 잘못된 page·size는 400")
    void 페이징() throws Exception {
        for (int i = 0; i < 23; i++) {
            insertGroup(code(String.format("P%02d", i)), "p", "Y", i % 3, false);
        }
        mockMvc.perform(listBy("groupCode", prefix, "size", "10"))
                .andExpect(jsonPath("$.data.items.length()").value(10))
                .andExpect(jsonPath("$.data.totalElements").value(23))
                .andExpect(jsonPath("$.data.totalPages").value(3))
                .andExpect(jsonPath("$.data.items[0].groupCode").value(code("P00")));
        mockMvc.perform(listBy("groupCode", prefix, "size", "10", "page", "3"))
                .andExpect(jsonPath("$.data.items.length()").value(3))
                .andExpect(jsonPath("$.data.page").value(3));
        mockMvc.perform(listBy("groupCode", prefix, "size", "10", "page", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0))
                .andExpect(jsonPath("$.data.totalElements").value(23));
        mockMvc.perform(listBy("groupCode", prefix, "size", "50"))
                .andExpect(jsonPath("$.data.items.length()").value(23))
                .andExpect(jsonPath("$.data.totalPages").value(1));

        // 페이지를 이어 붙이면 정렬 순서 그대로 중복·누락이 없다.
        List<String> all = new ArrayList<>();
        Pattern codePattern = Pattern.compile("\"groupCode\":\"(" + prefix + "P\\d\\d)\"");
        for (int p = 1; p <= 3; p++) {
            String body = mockMvc.perform(listBy("groupCode", prefix, "size", "10", "page", String.valueOf(p)))
                    .andReturn().getResponse().getContentAsString();
            Matcher m = codePattern.matcher(body);
            while (m.find()) {
                all.add(m.group(1));
            }
        }
        List<String> expected = jdbc.queryForList(
                "SELECT group_code FROM code_group WHERE group_code LIKE ? ORDER BY sort_order, group_code",
                String.class, prefix + "%");
        assertThat(all).hasSize(23).containsExactlyElementsOf(expected);

        for (String[] bad : new String[][] {{"page", "0"}, {"page", "abc"}, {"size", "15"}, {"size", "abc"}}) {
            mockMvc.perform(listBy(bad))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value(bad[0]))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("허용되지 않은 값입니다."));
        }
    }

    // ---------- API-04 수정 ----------

    @Test
    @DisplayName("REQ-003-1 DEC-006 DEC-008 수정: 전체 덮어쓰기, 본문 groupCode 무시, 수정자·수정일시 갱신·등록 정보 유지")
    void 수정() throws Exception {
        String c = code("UPD");
        long id = insertGroup(c, "옛", "Y", 5, false);
        insertDetail(id, "D1", "d", "Y", null);
        jdbc.update("UPDATE code_group SET description = '옛설명', remark = '옛비고' WHERE group_id = ?", id);
        Map<String, Object> before = groupRow(c);

        putGroup(c.toLowerCase(), "{\"groupCode\":\"OTHER\",\"groupName\":\" 새 \",\"useYn\":\"N\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("수정되었습니다."))
                .andExpect(jsonPath("$.data.groupCode").value(c))
                .andExpect(jsonPath("$.data.groupName").value("새"))
                .andExpect(jsonPath("$.data.useYn").value("N"))
                .andExpect(jsonPath("$.data.sortOrder").value(0)) // 생략 = 0 (전체 덮어쓰기)
                .andExpect(jsonPath("$.data.description").value(nullValue()))
                .andExpect(jsonPath("$.data.remark").value(nullValue()))
                .andExpect(jsonPath("$.data.detailCount").value(1))
                .andExpect(jsonPath("$.data.createdBy").value("seeder"))
                .andExpect(jsonPath("$.data.updatedBy").value(defaultAccount.loginId()));

        Map<String, Object> after = groupRow(c);
        assertThat(after.get("group_code")).isEqualTo(c);
        assertThat(after.get("created_at")).isEqualTo(before.get("created_at"));
        assertThat(after.get("updated_at")).isNotEqualTo(before.get("updated_at"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM code_group WHERE group_code = 'OTHER'", Long.class))
                .isZero();
    }

    @Test
    @DisplayName("REQ-003-1 수정 검증: useYn·정렬순서·길이 위반은 VALIDATION_FAILED, 없음·삭제 그룹은 404 GROUP_NOT_FOUND")
    void 수정_오류() throws Exception {
        String c = code("UP2");
        insertGroup(c, "이름", "Y", 1, false);
        insertGroup(code("UP3"), "삭제", "Y", 1, true);

        putGroup(c, "{\"groupName\":\"n\",\"useYn\":\"Q\",\"sortOrder\":10000}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors.length()").value(2));
        assertThat(groupRow(c).get("group_name")).isEqualTo("이름");

        for (String missing : new String[] {code("UP3"), code("UP4")}) {
            putGroup(missing, "{\"groupName\":\"n\",\"useYn\":\"Y\"}")
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("GROUP_NOT_FOUND"));
        }
        assertThat(groupRow(code("UP3")).get("group_name")).isEqualTo("삭제");
    }

    // ---------- API-05 삭제 ----------

    @Test
    @DisplayName("REQ-004-1 DEC-014 DEC-025 삭제: 그룹 삭제 + 사용 중 상세만 G 연쇄(같은 삭제일시·삭제자), S 불변, updated_* 불변, 불변식")
    void 삭제_연쇄() throws Exception {
        String c = code("DLT");
        long id = insertGroup(c, "삭제대상", "Y", 1, false);
        insertDetail(id, "A", "a", "Y", null);
        insertDetail(id, "B", "b", "N", null); // 미사용이어도 사용 중(삭제 아님)이라 연쇄 대상
        insertDetail(id, "S", "s", "Y", "S");
        String otherCode = code("OTH");
        long other = insertGroup(otherCode, "다른그룹", "Y", 1, false);
        insertDetail(other, "A", "a", "Y", null);
        Map<String, Object> beforeGroup = groupRow(c);
        Map<Object, Object> beforeUpdatedAt = new java.util.HashMap<>();
        detailRows(c).forEach(r -> beforeUpdatedAt.put(r.get("detail_code"), r.get("updated_at")));

        mockMvc.perform(delete("/api/groups/" + c.toLowerCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("삭제되었습니다. (상세코드 2건 함께 삭제)"))
                .andExpect(jsonPath("$.data.groupCode").value(c))
                .andExpect(jsonPath("$.data.cascadedDetailCount").value(2));

        Map<String, Object> group = groupRow(c);
        assertThat(group.get("del_yn")).isEqualTo("Y");
        assertThat(group.get("deleted_by")).isEqualTo(defaultAccount.loginId());
        assertThat(group.get("deleted_at")).isNotNull();
        assertThat(group.get("updated_at")).isEqualTo(beforeGroup.get("updated_at"));
        assertThat(group.get("updated_by")).isEqualTo("seeder");

        List<Map<String, Object>> details = detailRows(c);
        for (String detailCode : new String[] {"A", "B"}) {
            Map<String, Object> d = details.stream()
                    .filter(r -> detailCode.equals(r.get("detail_code")))
                    .findFirst()
                    .orElseThrow();
            assertThat(d.get("del_yn")).isEqualTo("Y");
            assertThat(d.get("del_type")).isEqualTo("G");
            assertThat(d.get("deleted_at")).isEqualTo(group.get("deleted_at"));
            assertThat(d.get("deleted_by")).isEqualTo(defaultAccount.loginId());
            assertThat(d.get("updated_at")).isEqualTo(beforeUpdatedAt.get(detailCode));
            assertThat(d.get("updated_by")).isEqualTo("seeder");
        }
        Map<String, Object> s = details.stream()
                .filter(r -> "S".equals(r.get("detail_code")))
                .findFirst()
                .orElseThrow();
        assertThat(s.get("del_type")).isEqualTo("S");
        assertThat(s.get("deleted_by")).isEqualTo("olddeleter");
        assertThat(detailRows(otherCode).getFirst().get("del_yn")).isEqualTo("N"); // 다른 그룹 영향 없음

        // 불변식(ARCHITECTURE 6.2): del_type='G' 상세의 그룹은 항상 삭제 상태
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM code_detail d JOIN code_group g ON g.group_id = d.group_id"
                                + " WHERE d.del_type = 'G' AND g.del_yn = 'N' AND g.group_code LIKE ?",
                        Long.class, prefix + "%"))
                .isZero();

        // 삭제된 그룹은 관리 기능 대상이 아니다
        mockMvc.perform(get("/api/groups/" + c)).andExpect(status().isNotFound());
        mockMvc.perform(listBy("groupCode", c)).andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    @DisplayName("REQ-004-1 삭제 메시지: 연쇄 0건이면 \"삭제되었습니다.\", 없음·이미 삭제는 404")
    void 삭제_메시지와_404() throws Exception {
        insertGroup(code("EMP"), "빈그룹", "Y", 1, false);
        mockMvc.perform(delete("/api/groups/" + code("EMP")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("삭제되었습니다."))
                .andExpect(jsonPath("$.data.cascadedDetailCount").value(0));
        mockMvc.perform(delete("/api/groups/" + code("EMP")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("GROUP_NOT_FOUND"));
        mockMvc.perform(delete("/api/groups/" + code("NO")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("GROUP_NOT_FOUND"));
    }

    @Test
    @DisplayName("REQ-004-1 REQ-001-1 삭제 → 재등록 왕복: 삭제 때 G가 된 상세만 복원되고 그 전의 S는 삭제 유지")
    void 삭제_후_재등록_왕복() throws Exception {
        String c = code("RTR");
        long id = insertGroup(c, "원본", "Y", 1, false);
        insertDetail(id, "A", "a", "Y", null);
        insertDetail(id, "S", "s", "Y", "S");

        mockMvc.perform(delete("/api/groups/" + c)).andExpect(jsonPath("$.data.cascadedDetailCount").value(1));
        postGroup(json(c, "재등록", "Y", 4))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.restoredDetailCount").value(1))
                .andExpect(jsonPath("$.data.group.detailCount").value(1));

        List<Map<String, Object>> details = detailRows(c);
        assertThat(details.get(0).get("del_yn")).isEqualTo("N");
        assertThat(details.get(1).get("del_yn")).isEqualTo("Y");
        assertThat(details.get(1).get("del_type")).isEqualTo("S");
        mockMvc.perform(get("/api/groups/" + c))
                .andExpect(jsonPath("$.data.groupName").value("재등록"))
                .andExpect(jsonPath("$.data.detailCount").value(1));
    }

    // ---------- 인증·CSRF·본문 ----------

    @Test
    @DisplayName("REQ-012 그룹 API는 로그인 필요(비로그인 401)이고 변경 요청은 CSRF 토큰이 필요하다(403)")
    void 인증과_CSRF() throws Exception {
        mockMvc.perform(get("/api/groups").with(TestAuth.anonymous()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_UNAUTHENTICATED"));
        mockMvc.perform(post("/api/groups")
                        .with(TestAuth.noCsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(code("CS"), "n", "Y", 0)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_CSRF_INVALID"));
        mockMvc.perform(delete("/api/groups/" + code("CS")).with(TestAuth.noCsrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("REQ-001-1 해석 불가 본문(JSON 오류·본문 없음)은 BAD_REQUEST, Content-Type 없음은 415")
    void 본문_오류() throws Exception {
        mockMvc.perform(post("/api/groups").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
        mockMvc.perform(post("/api/groups").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
        mockMvc.perform(post("/api/groups").content("{}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }
}
