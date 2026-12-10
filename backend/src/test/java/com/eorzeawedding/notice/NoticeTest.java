package com.eorzeawedding.notice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 공지: 누구나 읽고, 운영자만 쓰며, 운영 기록에는 번호와 종류만 남는다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.admin.emails=notice-admin@example.com")
class NoticeTest {

    private static final String PASSWORD = "password-1234";
    private static final String ADMIN = "notice-admin@example.com";

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;

    private Cookie member(String email, boolean verified) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"공지닉","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
        if (verified) {
            jdbc.update("update users set email_verified_at = now() where email = ?", email);
        }
        return login(email);
    }

    private Cookie login(String email) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    private Cookie admin() throws Exception {
        Integer n = jdbc.queryForObject("select count(*) from users where email = ?", Integer.class, ADMIN);
        return n == null || n == 0 ? member(ADMIN, true) : login(ADMIN);
    }

    private static String json(String kind, String title, String body, boolean pinned) {
        return """
                {"kind":"%s","title":"%s","body":"%s","pinned":%s}
                """.formatted(kind, title, body, pinned);
    }

    @Test
    void onlyAdminWritesAndEveryoneReads() throws Exception {
        Cookie stranger = member("notice-" + UUID.randomUUID() + "@example.com", true);
        mvc.perform(post("/api/admin/notices").contentType(MediaType.APPLICATION_JSON)
                .content(json("notice", "제목", "내용", false))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/admin/notices").cookie(stranger).contentType(MediaType.APPLICATION_JSON)
                .content(json("notice", "제목", "내용", false))).andExpect(status().isNotFound());

        Cookie admin = admin();
        MvcResult r = mvc.perform(post("/api/admin/notices").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content(json("maintenance", "점검 안내", "내일 새벽에 점검합니다.", false)))
                .andExpect(status().isCreated()).andReturn();
        long id = ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.id")).longValue();

        // 로그인 없이 읽는다. 목록에는 본문이 없다.
        mvc.perform(get("/api/notices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + id + ")].title").value("점검 안내"))
                .andExpect(jsonPath("$[?(@.id==" + id + ")].body").isEmpty());
        mvc.perform(get("/api/notices/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body").value("내일 새벽에 점검합니다."))
                .andExpect(jsonPath("$.kind").value("maintenance"));
        // 잘못된 쿠키가 있어도 공개 주소는 막히지 않는다.
        mvc.perform(get("/api/notices").cookie(new Cookie("access_token", "garbage"))).andExpect(status().isOk());
        mvc.perform(get("/api/notices/999999999")).andExpect(status().isNotFound());
    }

    @Test
    void pinnedComesFirstAndAdminCanEditAndDelete() throws Exception {
        Cookie admin = admin();
        MvcResult a = mvc.perform(post("/api/admin/notices").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content(json("update", "일반 글", "본문", false))).andExpect(status().isCreated()).andReturn();
        long normal = ((Number) JsonPath.read(a.getResponse().getContentAsString(), "$.id")).longValue();
        MvcResult b = mvc.perform(post("/api/admin/notices").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content(json("notice", "고정 글", "본문", true))).andExpect(status().isCreated()).andReturn();
        long pinned = ((Number) JsonPath.read(b.getResponse().getContentAsString(), "$.id")).longValue();
        // 나중에 쓴 일반 글이 고정 글보다 앞에 오지 않는다.
        MvcResult c = mvc.perform(post("/api/admin/notices").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content(json("update", "가장 새 글", "본문", false))).andExpect(status().isCreated()).andReturn();
        long newest = ((Number) JsonPath.read(c.getResponse().getContentAsString(), "$.id")).longValue();

        String list = mvc.perform(get("/api/notices")).andReturn().getResponse().getContentAsString();
        java.util.List<Integer> ids = JsonPath.read(list, "$[*].id");
        assertEquals(true, ids.indexOf((int) pinned) < ids.indexOf((int) newest));
        assertEquals(true, ids.indexOf((int) newest) < ids.indexOf((int) normal));

        mvc.perform(put("/api/admin/notices/" + normal).cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content(json("maintenance", "고친 제목", "고친 본문", false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("고친 제목"))
                .andExpect(jsonPath("$.kind").value("maintenance"));
        mvc.perform(delete("/api/admin/notices/" + normal).cookie(admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/notices/" + normal)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/admin/notices/" + normal).cookie(admin)).andExpect(status().isNotFound());

        // 운영 기록: 번호와 종류만 남고 제목·본문은 남지 않는다.
        String detail = jdbc.queryForObject(
                "select string_agg(coalesce(detail, ''), ',' order by id) from admin_actions where target_type = 'notice' and target_id = ?",
                String.class, normal);
        assertEquals("update,maintenance,maintenance", detail);
    }

    @Test
    void validationRejectsBadKindAndEmptyText() throws Exception {
        Cookie admin = admin();
        mvc.perform(post("/api/admin/notices").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content(json("nope", "제목", "내용", false))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/notices").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content(json("notice", " ", "내용", false))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/notices").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content(json("notice", "제목", " ", false))).andExpect(status().isBadRequest());
    }
}
