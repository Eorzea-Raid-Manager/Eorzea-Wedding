package com.eorzeawedding.report;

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

/** 하객의 신고, 주인의 처리, 운영자의 처리, 욕설 거절. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.admin.emails=moderator-report@example.com")
class ReportFlowTest {

    private static final String PASSWORD = "password-1234";
    private static final String ADMIN_EMAIL = "moderator-report@example.com";

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;

    private Cookie register(String email, boolean verified) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"신고테스트","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
        if (verified) {
            jdbc.update("update users set email_verified_at = now() where email = ?", email);
        }
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    private Cookie newUser() throws Exception {
        return register("rp-" + UUID.randomUUID() + "@example.com", false);
    }

    /** 이미 가입되어 있으면 로그인만 한다. */
    private Cookie admin() throws Exception {
        Integer n = jdbc.queryForObject("select count(*) from users where email = ?", Integer.class, ADMIN_EMAIL);
        if (n != null && n > 0) {
            MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"email":"%s","password":"%s"}
                            """.formatted(ADMIN_EMAIL, PASSWORD))).andReturn();
            return r.getResponse().getCookie("access_token");
        }
        return register(ADMIN_EMAIL, true);
    }

    private record Published(long weddingId, String slug) {
    }

    private Published publishedInvitation(Cookie c) throws Exception {
        MvcResult w = mvc.perform(post("/api/weddings").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"신고 테스트\"}")).andExpect(status().isCreated()).andReturn();
        long id = ((Number) JsonPath.read(w.getResponse().getContentAsString(), "$.id")).longValue();
        MvcResult inv = mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"templateId":"classic","themePreset":"champagne","fontChoice":"serif_a",
                         "decorationOn":true,"title":"신고"}
                        """)).andExpect(status().isOk()).andReturn();
        String slug = JsonPath.read(inv.getResponse().getContentAsString(), "$.slug");
        mvc.perform(post("/api/weddings/" + id + "/invitation/publish").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"link\"}"))
                .andExpect(status().isOk());
        return new Published(id, slug);
    }

    private int writeEntry(String slug, String name, String content) throws Exception {
        mvc.perform(post("/api/invitations/" + slug + "/guestbook").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"authorName":"%s","world":"톤베리","content":"%s"}
                        """.formatted(name, content))).andExpect(status().isCreated());
        MvcResult r = mvc.perform(get("/api/invitations/" + slug + "/guestbook")).andReturn();
        return JsonPath.read(r.getResponse().getContentAsString(), "$[0].id");
    }

    private void report(String slug, int entryId, String reason, int expected) throws Exception {
        mvc.perform(post("/api/invitations/" + slug + "/guestbook/" + entryId + "/report")
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"%s\"}".formatted(reason)))
                .andExpect(status().is(expected));
    }

    private int openReportIdFor(Cookie admin, long weddingId) throws Exception {
        MvcResult r = mvc.perform(get("/api/admin/reports").cookie(admin)).andExpect(status().isOk()).andReturn();
        java.util.List<Integer> ids = JsonPath.read(r.getResponse().getContentAsString(),
                "$[?(@.weddingId == " + weddingId + ")].id");
        return ids.get(0);
    }

    private void act(Cookie admin, int reportId, String action) throws Exception {
        mvc.perform(post("/api/admin/reports/" + reportId + "/action").cookie(admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"action\":\"%s\"}".formatted(action)))
                .andExpect(status().isNoContent());
    }

    @Test
    void 하객은_로그인없이_방명록_글을_신고하고_주인은_신고_건수를_본다() throws Exception {
        Cookie owner = newUser();
        Published p = publishedInvitation(owner);
        int id = writeEntry(p.slug(), "하객A", "광고입니다");
        report(p.slug(), id, "spam", 201);

        mvc.perform(get("/api/weddings/" + p.weddingId() + "/guestbook").cookie(owner))
                .andExpect(jsonPath("$[0].reportCount").value(1));
    }

    @Test
    void 주인이_신고된_글을_숨기거나_지우면_신고도_끝난다() throws Exception {
        Cookie owner = newUser();
        Published p = publishedInvitation(owner);
        int id = writeEntry(p.slug(), "하객A", "문제 글");
        report(p.slug(), id, "abuse", 201);

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .patch("/api/weddings/" + p.weddingId() + "/guestbook/" + id).cookie(owner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"hidden\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/weddings/" + p.weddingId() + "/guestbook").cookie(owner))
                .andExpect(jsonPath("$[0].reportCount").value(0));
        // 숨긴 글은 신고할 수 없다.
        report(p.slug(), id, "abuse", 404);

        int id2 = writeEntry(p.slug(), "하객B", "또 다른 글");
        report(p.slug(), id2, "spam", 201);
        mvc.perform(delete("/api/weddings/" + p.weddingId() + "/guestbook/" + id2).cookie(owner))
                .andExpect(status().isNoContent());
        assertEquals(0, count("select count(*) from reports where wedding_id = ? and status = 'open'",
                p.weddingId()));
    }

    @Test
    void 다른_청첩장의_글은_신고할_수_없다() throws Exception {
        Published a = publishedInvitation(newUser());
        Published b = publishedInvitation(newUser());
        int idOfB = writeEntry(b.slug(), "하객", "축하해요");
        report(a.slug(), idOfB, "spam", 404);
    }

    @Test
    void 신고는_횟수가_제한되고_사유가_올바라야_한다() throws Exception {
        Published p = publishedInvitation(newUser());
        int id = writeEntry(p.slug(), "하객", "축하해요");
        report(p.slug(), id, "nonsense", 400);
        for (int i = 0; i < 5; i++) {
            report(p.slug(), id, "spam", 201);
        }
        report(p.slug(), id, "spam", 429);
    }

    @Test
    void 비공개_청첩장은_신고할_수_없다() throws Exception {
        Cookie owner = newUser();
        Published p = publishedInvitation(owner);
        mvc.perform(post("/api/weddings/" + p.weddingId() + "/invitation/unpublish").cookie(owner))
                .andExpect(status().isOk());
        mvc.perform(post("/api/invitations/" + p.slug() + "/report").contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"abuse\"}")).andExpect(status().isNotFound());
    }

    @Test
    void 운영자만_신고_목록을_볼_수_있다() throws Exception {
        Cookie plain = newUser();
        mvc.perform(get("/api/admin/reports").cookie(plain)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/reports")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/reports").cookie(admin())).andExpect(status().isOk());
    }

    @Test
    void 이메일_인증을_마치지_않은_계정은_운영자_목록의_이메일이어도_들어갈_수_없다() throws Exception {
        // 운영자 이메일이 아직 가입되어 있지 않아도, 미인증 상태로 먼저 가입해 들어가는 일은 막아야 한다.
        admin();   // 계정이 없으면 만들어 둔다
        jdbc.update("update users set email_verified_at = null where email = ?", ADMIN_EMAIL);
        Cookie c = admin();
        mvc.perform(get("/api/admin/reports").cookie(c)).andExpect(status().isNotFound());
        jdbc.update("update users set email_verified_at = now() where email = ?", ADMIN_EMAIL);
    }

    @Test
    void 운영자가_방명록_글을_지우면_같은_글의_신고가_모두_끝난다() throws Exception {
        Cookie owner = newUser();
        Published p = publishedInvitation(owner);
        int id = writeEntry(p.slug(), "하객A", "문제 글");
        report(p.slug(), id, "abuse", 201);
        report(p.slug(), id, "spam", 201);
        Cookie admin = admin();

        MvcResult list = mvc.perform(get("/api/admin/reports").cookie(admin)).andExpect(status().isOk()).andReturn();
        java.util.List<String> contents = JsonPath.read(list.getResponse().getContentAsString(),
                "$[?(@.weddingId == " + p.weddingId() + ")].entry.content");
        assertEquals(2, contents.size());

        act(admin, openReportIdFor(admin, p.weddingId()), "delete_entry");
        assertEquals(0, count("select count(*) from reports where wedding_id = ? and status = 'open'",
                p.weddingId()));
        assertEquals(0, count("select count(*) from guestbook_entries where wedding_id = ?", p.weddingId()));
    }

    @Test
    void 운영자가_청첩장을_차단하면_비공개가_되고_주인은_다시_공개할_수_없다() throws Exception {
        Cookie owner = newUser();
        Published p = publishedInvitation(owner);
        mvc.perform(post("/api/invitations/" + p.slug() + "/report").contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"privacy\",\"detail\":\"개인정보가 있어요\"}")).andExpect(status().isCreated());
        Cookie admin = admin();

        act(admin, openReportIdFor(admin, p.weddingId()), "block_invitation");

        mvc.perform(get("/api/invitations/" + p.slug())).andExpect(status().isNotFound());
        mvc.perform(post("/api/weddings/" + p.weddingId() + "/invitation/publish").cookie(owner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"link\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error").value("invitation_blocked"));

        // 차단을 풀면 다시 공개할 수 있다.
        mvc.perform(post("/api/invitations/" + p.slug() + "/report").contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"other\"}")).andExpect(status().isNotFound());
        jdbc.update("insert into reports (wedding_id, kind, reason, status) values (?, 'invitation', 'other', 'open')",
                p.weddingId());
        act(admin, openReportIdFor(admin, p.weddingId()), "unblock_invitation");
        mvc.perform(post("/api/weddings/" + p.weddingId() + "/invitation/publish").cookie(owner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"link\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void 욕설이_들어간_방명록과_회신은_받지_않는다() throws Exception {
        Published p = publishedInvitation(newUser());
        mvc.perform(post("/api/invitations/" + p.slug() + "/guestbook").contentType(MediaType.APPLICATION_JSON)
                .content("{\"authorName\":\"하객\",\"content\":\"씨 발 뭐야\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("profanity"));
        mvc.perform(post("/api/invitations/" + p.slug() + "/responses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"guestName\":\"하객\",\"attendanceStatus\":\"attending\",\"companionCount\":0,"
                        + "\"message\":\"fuck\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("profanity"));
        mvc.perform(get("/api/invitations/" + p.slug() + "/guestbook")).andExpect(jsonPath("$.length()").value(0));
    }

    private int count(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }
}
