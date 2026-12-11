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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

/** 상세코드 API(API-06~10) 통합 테스트. 테스트마다 고유 접두어의 그룹만 만들고 끝나면 지운다. */
class CodeDetailApiTest extends CommonWebTestSupport {

    private static final String REQUIRED = "필수 입력 항목입니다.";
    private static final String CODE_FORMAT = "영문 대문자, 숫자, 밑줄(_)만 20자 이내로 입력할 수 있습니다.";

    @Autowired
    private JdbcTemplate jdbc;

    private String prefix;

    @BeforeEach
    void setUpPrefix() {
        prefix = "Y" + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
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

    private static String json(String code, String name, String useYn, Object sortOrder) {
        return "{\"detailCode\":%s,\"detailName\":%s,\"useYn\":%s,\"sortOrder\":%s}"
                .formatted(q(code), q(name), q(useYn), sortOrder);
    }

    private static String updateJson(String name, String useYn, Object sortOrder) {
        return "{\"detailName\":%s,\"useYn\":%s,\"sortOrder\":%s}".formatted(q(name), q(useYn), sortOrder);
    }

    private ResultActions postDetail(String groupCode, String body) throws Exception {
        return mockMvc.perform(
                post("/api/groups/" + groupCode + "/details").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions putDetail(String groupCode, String detailCode, String body) throws Exception {
        return mockMvc.perform(put("/api/groups/" + groupCode + "/details/" + detailCode)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private long insertGroup(String code, boolean deleted) {
        String del = deleted ? "Y" : "N";
        jdbc.update(
                "INSERT INTO code_group (group_code, group_name, use_yn, sort_order, del_yn, deleted_at, deleted_by,"
                        + " created_by, created_at, updated_by, updated_at)"
                        + " VALUES (?, '그룹', 'Y', 0, ?, CASE WHEN ? = 'Y' THEN now() END,"
                        + " CASE WHEN ? = 'Y' THEN 'deleter' END,"
                        + " 'seeder', now() - interval '1 day', 'seeder', now() - interval '1 day')",
                code, del, del, del);
        return jdbc.queryForObject("SELECT group_id FROM code_group WHERE group_code = ?", Long.class, code);
    }

    /** delType이 null이면 사용 중, "S"/"G"이면 해당 구분으로 삭제된 상세. */
    private void insertDetail(long groupId, String detailCode, String name, String useYn, int sort, String delType) {
        boolean del = delType != null;
        jdbc.update(
                "INSERT INTO code_detail (group_id, detail_code, detail_name, use_yn, sort_order, del_yn, del_type,"
                        + " deleted_at, deleted_by, created_by, created_at, updated_by, updated_at)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, CASE WHEN ? THEN now() - interval '1 hour' END,"
                        + " CASE WHEN ? THEN 'olddeleter' END, 'seeder', now() - interval '2 day', 'seeder',"
                        + " now() - interval '2 day')",
                groupId, detailCode, name, useYn, sort, del ? "Y" : "N", delType, del, del);
    }

    private Map<String, Object> detailRow(String groupCode, String detailCode) {
        return jdbc.queryForMap(
                "SELECT d.* FROM code_detail d JOIN code_group g ON g.group_id = d.group_id"
                        + " WHERE g.group_code = ? AND d.detail_code = ?",
                groupCode, detailCode);
    }

    private long detailCount(String groupCode) {
        return jdbc.queryForObject(
                "SELECT count(*) FROM code_detail d JOIN code_group g ON g.group_id = d.group_id"
                        + " WHERE g.group_code = ?",
                Long.class, groupCode);
    }

    // ---------- API-06 목록 ----------

    @Test
    @DisplayName("REQ-002-2 목록: 삭제(S·G) 제외, 사용·미사용 모두, sortOrder → detailCode 정렬, 대소문자 무관 경로, 필드 형식")
    void 목록() throws Exception {
        String g = code("LST");
        long id = insertGroup(g, false);
        insertDetail(id, "B", "비", "Y", 1, null);
        insertDetail(id, "A", "에이", "N", 1, null); // 미사용도 반환
        insertDetail(id, "C", "씨", "Y", 0, null);
        insertDetail(id, "S1", "개별삭제", "Y", 0, "S");
        insertDetail(id, "G1", "연동삭제", "Y", 0, "G");
        long other = insertGroup(code("OTH"), false);
        insertDetail(other, "Z", "다른그룹", "Y", 0, null);

        mockMvc.perform(get("/api/groups/" + g.toLowerCase() + "/details"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(3))
                .andExpect(jsonPath("$.data.items[0].detailCode").value("C"))
                .andExpect(jsonPath("$.data.items[1].detailCode").value("A"))
                .andExpect(jsonPath("$.data.items[1].useYn").value("N"))
                .andExpect(jsonPath("$.data.items[2].detailCode").value("B"))
                .andExpect(jsonPath("$.data.items[0].groupCode").value(g))
                .andExpect(jsonPath("$.data.items[0].detailName").value("씨"))
                .andExpect(jsonPath("$.data.items[0].description").value(nullValue()))
                .andExpect(jsonPath("$.data.items[0].remark").value(nullValue()))
                .andExpect(jsonPath("$.data.items[0].sortOrder").value(0))
                .andExpect(jsonPath("$.data.items[0].createdBy").value("seeder"))
                .andExpect(jsonPath("$.data.items[0].createdAt").value(endsWith("+09:00")))
                .andExpect(jsonPath("$.data.page").doesNotExist())
                .andExpect(jsonPath("$.data.totalElements").doesNotExist());
    }

    @Test
    @DisplayName("REQ-002-2 목록: 상세가 없으면 빈 배열, 그룹 없음·삭제는 404 GROUP_NOT_FOUND")
    void 목록_빈_그룹과_404() throws Exception {
        insertGroup(code("EMP"), false);
        long del = insertGroup(code("DEL"), true);
        insertDetail(del, "A", "a", "Y", 0, "G");

        mockMvc.perform(get("/api/groups/" + code("EMP") + "/details"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0));
        for (String missing : new String[] {code("DEL"), code("NONE")}) {
            mockMvc.perform(get("/api/groups/" + missing + "/details"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("GROUP_NOT_FOUND"))
                    .andExpect(jsonPath("$.error.message").value("그룹코드를 찾을 수 없습니다."));
        }
    }

    // ---------- API-07 단건 ----------

    @Test
    @DisplayName("REQ-002-2 단건: 정상, 코드 대소문자 무관, 그룹 없음·삭제 GROUP_NOT_FOUND / 상세 없음·삭제 DETAIL_NOT_FOUND")
    void 단건() throws Exception {
        String g = code("ONE");
        long id = insertGroup(g, false);
        insertDetail(id, "A1", "에이", "Y", 3, null);
        insertDetail(id, "S1", "삭제", "Y", 0, "S");
        long del = insertGroup(code("DEL"), true);
        insertDetail(del, "G1", "연동", "Y", 0, "G");

        mockMvc.perform(get("/api/groups/" + g.toLowerCase() + "/details/a1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.groupCode").value(g))
                .andExpect(jsonPath("$.data.detailCode").value("A1"))
                .andExpect(jsonPath("$.data.detailName").value("에이"))
                .andExpect(jsonPath("$.data.sortOrder").value(3));
        for (String detail : new String[] {"S1", "NOPE"}) {
            mockMvc.perform(get("/api/groups/" + g + "/details/" + detail))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("DETAIL_NOT_FOUND"))
                    .andExpect(jsonPath("$.error.message").value("상세코드를 찾을 수 없습니다."));
        }
        for (String group : new String[] {code("DEL"), code("NONE")}) {
            mockMvc.perform(get("/api/groups/" + group + "/details/G1"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("GROUP_NOT_FOUND"));
        }
    }

    // ---------- API-08 등록 ----------

    @Test
    @DisplayName("REQ-001-2 REQ-008 신규 등록: 201, restored=false, 정규화(공백 제거·대문자·빈 설명 null), 감사 컬럼=로그인 아이디")
    void 신규_등록() throws Exception {
        String g = code("NEW");
        insertGroup(g, false);

        postDetail(g, "{\"detailCode\":\" ab_1 \",\"detailName\":\"  이름  \",\"description\":\"  \","
                        + "\"useYn\":\"Y\",\"remark\":\" 비고 \"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("등록되었습니다."))
                .andExpect(jsonPath("$.data.restored").value(false))
                .andExpect(jsonPath("$.data.detail.groupCode").value(g))
                .andExpect(jsonPath("$.data.detail.detailCode").value("AB_1"))
                .andExpect(jsonPath("$.data.detail.detailName").value("이름"))
                .andExpect(jsonPath("$.data.detail.description").value(nullValue()))
                .andExpect(jsonPath("$.data.detail.remark").value("비고"))
                .andExpect(jsonPath("$.data.detail.useYn").value("Y"))
                .andExpect(jsonPath("$.data.detail.sortOrder").value(0))
                .andExpect(jsonPath("$.data.detail.createdBy").value(defaultAccount.loginId()))
                .andExpect(jsonPath("$.data.detail.updatedBy").value(defaultAccount.loginId()))
                .andExpect(jsonPath("$.data.detail.createdAt").value(endsWith("+09:00")));

        Map<String, Object> row = detailRow(g, "AB_1");
        assertThat(row.get("created_by")).isEqualTo(defaultAccount.loginId());
        assertThat(row.get("created_at")).isEqualTo(row.get("updated_at"));
        assertThat(row.get("del_yn")).isEqualTo("N");
        assertThat(row.get("del_type")).isNull();
    }

    @Test
    @DisplayName("REQ-001-2 등록 검증: 코드 형식·길이는 사유 표준 문구, 필수는 1건만, 저장되지 않음")
    void 등록_코드_검증() throws Exception {
        String g = code("VAL");
        insertGroup(g, false);
        for (String bad : new String[] {"AB-C", "AB C", "가나", "A".repeat(21)}) {
            postDetail(g, json(bad, "n", "Y", 0))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("detailCode"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value(CODE_FORMAT));
        }
        for (String empty : new String[] {null, "", "   "}) {
            postDetail(g, json(empty, "n", "Y", 0))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.fieldErrors.length()").value(1))
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("detailCode"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value(REQUIRED));
        }
        postDetail(g, json("A".repeat(20), "n", "Y", 0)).andExpect(status().isCreated());
        assertThat(detailCount(g)).isEqualTo(1);
    }

    @Test
    @DisplayName("REQ-001-2 REQ-003-2 RV-001-4 이름이 공백·탭·줄바꿈뿐이면 거부(등록·수정), 100자 허용·101자 거부")
    void 이름_검증() throws Exception {
        String g = code("NM");
        long id = insertGroup(g, false);
        insertDetail(id, "E1", "기존", "Y", 0, null);
        for (String blank : new String[] {"", "   ", "\t", "\n", " \t\r\n ", null}) {
            postDetail(g, json("N1", blank, "Y", 0))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("detailName"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value(REQUIRED));
            putDetail(g, "E1", updateJson(blank, "Y", 0))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("detailName"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value(REQUIRED));
        }
        postDetail(g, json("N2", "가".repeat(100), "Y", 0)).andExpect(status().isCreated());
        postDetail(g, json("N3", "가".repeat(101), "Y", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("detailName"))
                .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("100자 이내로 입력하세요."));
        assertThat(detailRow(g, "E1").get("detail_name")).isEqualTo("기존");
    }

    @Test
    @DisplayName("REQ-001-2 설명·비고 500자 허용·501자 거부, useYn 허용값 위반은 VALIDATION_FAILED(문자열 검증)")
    void 설명_비고_사용여부_검증() throws Exception {
        String g = code("LEN");
        insertGroup(g, false);
        postDetail(g, "{\"detailCode\":\"L1\",\"detailName\":\"n\",\"useYn\":\"N\",\"description\":%s,\"remark\":%s}"
                        .formatted(q("a".repeat(500)), q("b".repeat(500))))
                .andExpect(status().isCreated());
        postDetail(g, "{\"detailCode\":\"L2\",\"detailName\":\"n\",\"useYn\":\"N\",\"description\":%s}"
                        .formatted(q("a".repeat(501))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("description"))
                .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("500자 이내로 입력하세요."));
        postDetail(g, "{\"detailCode\":\"L3\",\"detailName\":\"n\",\"useYn\":\"N\",\"remark\":%s}"
                        .formatted(q("b".repeat(501))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("remark"));
        for (String bad : new String[] {"y", "X", "YY"}) {
            postDetail(g, json("L4", "n", bad, 0))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("useYn"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("Y 또는 N을 입력하세요."));
        }
        postDetail(g, json("L4", "n", null, 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("useYn"))
                .andExpect(jsonPath("$.error.fieldErrors[0].reason").value(REQUIRED));
        assertThat(detailCount(g)).isEqualTo(1);
    }

    @Test
    @DisplayName("REQ-001-2 정렬순서: 0·9999·생략·null 허용, 음수·10000·소수는 VALIDATION_FAILED, 문자열은 BAD_REQUEST")
    void 정렬순서_검증() throws Exception {
        String g = code("SRT");
        insertGroup(g, false);
        postDetail(g, json("S0", "n", "Y", 0)).andExpect(status().isCreated());
        postDetail(g, json("S9", "n", "Y", 9999))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.detail.sortOrder").value(9999));
        postDetail(g, json("SN", "n", "Y", "null"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.detail.sortOrder").value(0));
        postDetail(g, "{\"detailCode\":\"SG\",\"detailName\":\"n\",\"useYn\":\"Y\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.detail.sortOrder").value(0));
        for (Object bad : new Object[] {-1, 10000, "1.5"}) {
            postDetail(g, json("SX", "n", "Y", bad))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].field").value("sortOrder"))
                    .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("0~9999 사이의 숫자를 입력하세요."));
        }
        postDetail(g, json("SX", "n", "Y", "\"abc\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
        assertThat(detailCount(g)).isEqualTo(4);
    }

    @Test
    @DisplayName("REQ-001-2 그룹이 없거나 삭제 상태이면 등록 404 GROUP_NOT_FOUND — 삭제된 그룹의 삭제 상세 재등록 복원도 불가(DEC-025)")
    void 삭제_그룹_하위_등록_404() throws Exception {
        String del = code("DEL");
        long id = insertGroup(del, true);
        insertDetail(id, "G1", "연동삭제", "Y", 0, "G");
        insertDetail(id, "S1", "개별삭제", "Y", 0, "S");

        for (String detail : new String[] {"G1", "S1", "NEW1"}) {
            postDetail(del, json(detail, "n", "Y", 0))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("GROUP_NOT_FOUND"));
        }
        postDetail(code("NONE"), json("A", "n", "Y", 0))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("GROUP_NOT_FOUND"));

        assertThat(detailCount(del)).isEqualTo(2);
        assertThat(detailRow(del, "G1").get("del_yn")).isEqualTo("Y");
        assertThat(detailRow(del, "S1").get("del_yn")).isEqualTo("Y");
        assertThat(detailRow(del, "S1").get("detail_name")).isEqualTo("개별삭제");
    }

    @Test
    @DisplayName("REQ-001-2 사용 중인 같은 코드값(미사용 포함)이면 409 DETAIL_CODE_DUPLICATE, 기존 행 불변")
    void 중복_409() throws Exception {
        String g = code("DUP");
        long id = insertGroup(g, false);
        insertDetail(id, "A1", "기존", "Y", 0, null);
        insertDetail(id, "N1", "미사용", "N", 0, null);

        for (String dup : new String[] {"A1", "a1", " a1 ", "N1"}) {
            postDetail(g, json(dup, "새이름", "Y", 5))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error.code").value("DETAIL_CODE_DUPLICATE"))
                    .andExpect(jsonPath("$.error.message").value("이 그룹에 이미 등록된 상세코드입니다."));
        }
        assertThat(detailRow(g, "A1").get("detail_name")).isEqualTo("기존");
        assertThat(detailRow(g, "A1").get("updated_by")).isEqualTo("seeder");
        assertThat(detailCount(g)).isEqualTo(2);
    }

    @Test
    @DisplayName("REQ-001-2 같은 상세코드값은 다른 그룹에서 허용된다")
    void 그룹_간_같은_상세코드_허용() throws Exception {
        String g1 = code("G1");
        String g2 = code("G2");
        insertGroup(g1, false);
        insertGroup(g2, false);
        postDetail(g1, json("SAME", "하나", "Y", 0)).andExpect(status().isCreated());
        postDetail(g2, json("SAME", "둘", "Y", 0))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.detail.groupCode").value(g2));
        assertThat(detailRow(g1, "SAME").get("detail_name")).isEqualTo("하나");
        assertThat(detailRow(g2, "SAME").get("detail_name")).isEqualTo("둘");
    }

    @Test
    @DisplayName("REQ-001-2 REQ-008 삭제(S)된 상세 재등록: 200 restored=true, 입력값 덮어쓰기, 등록정보 유지·수정정보 갱신, 삭제정보 초기화, 메시지 문구")
    void 삭제_상세_재등록_복원() throws Exception {
        String g = code("RST");
        long id = insertGroup(g, false);
        insertDetail(id, "R1", "옛이름", "N", 9, "S");
        Map<String, Object> before = detailRow(g, "R1");

        postDetail(g, "{\"detailCode\":\"r1\",\"detailName\":\"새이름\",\"description\":\"새설명\",\"useYn\":\"Y\","
                        + "\"sortOrder\":2,\"remark\":\"새비고\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("삭제되었던 상세코드 R1를 입력한 내용으로 복원했습니다."))
                .andExpect(jsonPath("$.data.restored").value(true))
                .andExpect(jsonPath("$.data.detail.detailName").value("새이름"))
                .andExpect(jsonPath("$.data.detail.description").value("새설명"))
                .andExpect(jsonPath("$.data.detail.useYn").value("Y"))
                .andExpect(jsonPath("$.data.detail.sortOrder").value(2))
                .andExpect(jsonPath("$.data.detail.remark").value("새비고"))
                .andExpect(jsonPath("$.data.detail.createdBy").value("seeder"))
                .andExpect(jsonPath("$.data.detail.updatedBy").value(defaultAccount.loginId()));

        Map<String, Object> after = detailRow(g, "R1");
        assertThat(after.get("detail_id")).isEqualTo(before.get("detail_id")); // 새 행이 아니라 기존 행 복원
        assertThat(after.get("del_yn")).isEqualTo("N");
        assertThat(after.get("del_type")).isNull();
        assertThat(after.get("deleted_at")).isNull();
        assertThat(after.get("deleted_by")).isNull();
        assertThat(after.get("created_at")).isEqualTo(before.get("created_at"));
        assertThat(after.get("created_by")).isEqualTo("seeder");
        assertThat(after.get("updated_by")).isEqualTo(defaultAccount.loginId());
        assertThat(after.get("updated_at")).isNotEqualTo(before.get("updated_at"));
        assertThat(detailCount(g)).isEqualTo(1);
    }

    @Test
    @DisplayName("REQ-001-2 동시 신규 등록 2건(같은 코드) → 201 1건 + 409 1건, 상세 1행")
    void 동시_신규_등록() throws Exception {
        String g = code("PAR");
        insertGroup(g, false);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                Callable<Integer> task = () -> {
                    start.await();
                    return postDetail(g, json("PAR1", "동시", "Y", 0)).andReturn().getResponse().getStatus();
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
        assertThat(detailCount(g)).isEqualTo(1);
    }

    // ---------- API-09 수정 ----------

    @Test
    @DisplayName("REQ-003-2 REQ-008 수정: 전체 덮어쓰기(설명·비고 비움 포함), detailCode 본문 무시, 수정정보만 갱신, 등록정보 유지")
    void 수정() throws Exception {
        String g = code("UPD");
        long id = insertGroup(g, false);
        insertDetail(id, "U1", "옛이름", "Y", 5, null);
        jdbc.update("UPDATE code_detail SET description = '옛설명', remark = '옛비고' WHERE detail_code = 'U1'"
                + " AND group_id = ?", id);
        insertDetail(id, "U2", "다른", "Y", 1, null);
        Map<String, Object> before = detailRow(g, "U1");

        putDetail(g.toLowerCase(), "u1", "{\"detailCode\":\"HACK\",\"detailName\":\" 새이름 \",\"description\":\"\","
                        + "\"useYn\":\"N\",\"sortOrder\":7}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("수정되었습니다."))
                .andExpect(jsonPath("$.data.groupCode").value(g))
                .andExpect(jsonPath("$.data.detailCode").value("U1"))
                .andExpect(jsonPath("$.data.detailName").value("새이름"))
                .andExpect(jsonPath("$.data.description").value(nullValue()))
                .andExpect(jsonPath("$.data.remark").value(nullValue()))
                .andExpect(jsonPath("$.data.useYn").value("N"))
                .andExpect(jsonPath("$.data.sortOrder").value(7))
                .andExpect(jsonPath("$.data.createdBy").value("seeder"))
                .andExpect(jsonPath("$.data.updatedBy").value(defaultAccount.loginId()));

        Map<String, Object> after = detailRow(g, "U1");
        assertThat(after.get("detail_code")).isEqualTo("U1");
        assertThat(after.get("created_at")).isEqualTo(before.get("created_at"));
        assertThat(after.get("updated_at")).isNotEqualTo(before.get("updated_at"));
        assertThat(after.get("del_yn")).isEqualTo("N");
        assertThat(detailRow(g, "U2").get("detail_name")).isEqualTo("다른"); // 다른 상세 불변
        assertThat(detailCount(g)).isEqualTo(2);
    }

    @Test
    @DisplayName("REQ-003-2 수정 404: 그룹 없음·삭제 GROUP_NOT_FOUND, 상세 없음·삭제 DETAIL_NOT_FOUND(삭제 상세는 변경되지 않음)")
    void 수정_404() throws Exception {
        String g = code("U404");
        long id = insertGroup(g, false);
        insertDetail(id, "S1", "삭제됨", "Y", 0, "S");
        long del = insertGroup(code("DEL"), true);
        insertDetail(del, "G1", "연동", "Y", 0, "G");

        for (String detail : new String[] {"S1", "NOPE"}) {
            putDetail(g, detail, updateJson("새", "Y", 0))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("DETAIL_NOT_FOUND"));
        }
        for (String group : new String[] {code("DEL"), code("NONE")}) {
            putDetail(group, "G1", updateJson("새", "Y", 0))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("GROUP_NOT_FOUND"));
        }
        assertThat(detailRow(g, "S1").get("detail_name")).isEqualTo("삭제됨");
        assertThat(detailRow(code("DEL"), "G1").get("detail_name")).isEqualTo("연동");
    }

    @Test
    @DisplayName("REQ-003-2 수정 검증: useYn·정렬순서 위반 VALIDATION_FAILED, 필수 누락 사유, 저장되지 않음")
    void 수정_검증() throws Exception {
        String g = code("UV");
        long id = insertGroup(g, false);
        insertDetail(id, "U1", "원본", "Y", 5, null);

        putDetail(g, "U1", updateJson("새", "Z", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("useYn"))
                .andExpect(jsonPath("$.error.fieldErrors[0].reason").value("Y 또는 N을 입력하세요."));
        putDetail(g, "U1", updateJson("새", "Y", 10000))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("sortOrder"));
        putDetail(g, "U1", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        assertThat(detailRow(g, "U1").get("detail_name")).isEqualTo("원본");
        assertThat(detailRow(g, "U1").get("sort_order")).isEqualTo(5);
    }

    // ---------- API-10 삭제 ----------

    @Test
    @DisplayName("REQ-004-2 REQ-008 삭제: del_type=S, 삭제자·삭제일시 기록, updated_* 불변, 다른 상세·그룹 불변, 응답·메시지")
    void 삭제() throws Exception {
        String g = code("DLT");
        long id = insertGroup(g, false);
        insertDetail(id, "D1", "삭제대상", "Y", 0, null);
        insertDetail(id, "D2", "남음", "Y", 0, null);
        Map<String, Object> before = detailRow(g, "D1");

        mockMvc.perform(delete("/api/groups/" + g.toLowerCase() + "/details/d1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("삭제되었습니다."))
                .andExpect(jsonPath("$.data.groupCode").value(g))
                .andExpect(jsonPath("$.data.detailCode").value("D1"));

        Map<String, Object> after = detailRow(g, "D1");
        assertThat(after.get("del_yn")).isEqualTo("Y");
        assertThat(after.get("del_type")).isEqualTo("S");
        assertThat(after.get("deleted_by")).isEqualTo(defaultAccount.loginId());
        assertThat(after.get("deleted_at")).isNotNull();
        assertThat(after.get("updated_by")).isEqualTo(before.get("updated_by"));
        assertThat(after.get("updated_at")).isEqualTo(before.get("updated_at"));
        assertThat(after.get("created_at")).isEqualTo(before.get("created_at"));
        assertThat(detailRow(g, "D2").get("del_yn")).isEqualTo("N");
        assertThat(jdbc.queryForObject("SELECT del_yn FROM code_group WHERE group_code = ?", String.class, g))
                .isEqualTo("N");

        mockMvc.perform(get("/api/groups/" + g + "/details/D1")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/groups/" + g + "/details"))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].detailCode").value("D2"));
    }

    @Test
    @DisplayName("REQ-004-2 삭제 404: 이미 삭제·없음 DETAIL_NOT_FOUND, 그룹 없음·삭제 GROUP_NOT_FOUND, 삭제 정보 덮어쓰지 않음")
    void 삭제_404() throws Exception {
        String g = code("D404");
        long id = insertGroup(g, false);
        insertDetail(id, "S1", "이미삭제", "Y", 0, "S");
        long del = insertGroup(code("DEL"), true);
        insertDetail(del, "G1", "연동", "Y", 0, "G");

        for (String detail : new String[] {"S1", "NOPE"}) {
            mockMvc.perform(delete("/api/groups/" + g + "/details/" + detail))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("DETAIL_NOT_FOUND"));
        }
        for (String group : new String[] {code("DEL"), code("NONE")}) {
            mockMvc.perform(delete("/api/groups/" + group + "/details/G1"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("GROUP_NOT_FOUND"));
        }
        assertThat(detailRow(g, "S1").get("deleted_by")).isEqualTo("olddeleter");
        assertThat(detailRow(code("DEL"), "G1").get("del_type")).isEqualTo("G"); // G는 S로 바뀌지 않음
    }

    @Test
    @DisplayName("REQ-004-2 REQ-001-2 삭제 → 같은 코드 재등록 복원 왕복, 이후 그룹 삭제 시 복원된 상세는 G로 연동 삭제(불변식)")
    void 삭제_재등록_그룹삭제_왕복() throws Exception {
        String g = code("RT");
        insertGroup(g, false);
        postDetail(g, json("X1", "처음", "Y", 0)).andExpect(status().isCreated());
        mockMvc.perform(delete("/api/groups/" + g + "/details/X1")).andExpect(status().isOk());
        postDetail(g, json("X1", "다시", "Y", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.restored").value(true));
        postDetail(g, json("X1", "또", "Y", 0)).andExpect(status().isConflict());

        mockMvc.perform(delete("/api/groups/" + g)).andExpect(status().isOk());
        Map<String, Object> row = detailRow(g, "X1");
        assertThat(row.get("del_yn")).isEqualTo("Y");
        assertThat(row.get("del_type")).isEqualTo("G");
        mockMvc.perform(get("/api/groups/" + g + "/details")).andExpect(status().isNotFound());
        postDetail(g, json("X1", "복원불가", "Y", 0)).andExpect(status().isNotFound());
    }

    // ---------- 인증·본문 ----------

    @Test
    @DisplayName("REQ-012 상세 API는 로그인 필요(비로그인 401)이고 변경 요청은 CSRF 토큰이 필요하다(403)")
    void 인증과_CSRF() throws Exception {
        String g = code("AUT");
        long id = insertGroup(g, false);
        insertDetail(id, "A1", "a", "Y", 0, null);

        mockMvc.perform(get("/api/groups/" + g + "/details").with(TestAuth.anonymous()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("AUTH_UNAUTHENTICATED"));
        mockMvc.perform(get("/api/groups/" + g + "/details/A1").with(TestAuth.anonymous()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/groups/" + g + "/details")
                        .with(TestAuth.noCsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("N1", "n", "Y", 0)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("AUTH_CSRF_INVALID"));
        mockMvc.perform(put("/api/groups/" + g + "/details/A1")
                        .with(TestAuth.noCsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("n", "Y", 0)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/groups/" + g + "/details/A1").with(TestAuth.noCsrf()))
                .andExpect(status().isForbidden());
        assertThat(detailRow(g, "A1").get("del_yn")).isEqualTo("N");
        assertThat(detailCount(g)).isEqualTo(1);
    }

    @Test
    @DisplayName("REQ-001-2 해석 불가 본문(JSON 오류·본문 없음)은 BAD_REQUEST, Content-Type 없음은 415")
    void 본문_오류() throws Exception {
        String g = code("BDY");
        insertGroup(g, false);
        postDetail(g, "{bad")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
        mockMvc.perform(post("/api/groups/" + g + "/details").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
        mockMvc.perform(post("/api/groups/" + g + "/details").content(json("A", "n", "Y", 0)))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error.code").value("UNSUPPORTED_MEDIA_TYPE"));
        assertThat(detailCount(g)).isZero();
    }
}
