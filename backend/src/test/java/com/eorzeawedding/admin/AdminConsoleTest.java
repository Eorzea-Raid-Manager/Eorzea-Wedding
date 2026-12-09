package com.eorzeawedding.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.List;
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

/** 운영자 화면: 현황, 회원 검색, 이용 정지·해제, 강제 탈퇴, 청첩장 차단, 운영 기록. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.admin.emails=console-admin@example.com")
class AdminConsoleTest {

    private static final String PASSWORD = "password-1234";
    private static final String ADMIN_EMAIL = "console-admin@example.com";

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;

    private void signup(String email) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"콘솔테스트","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
    }

    private MvcResult login(String email) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
    }

    private Cookie newUser(String email) throws Exception {
        signup(email);
        return login(email).getResponse().getCookie("access_token");
    }

    private Cookie admin() throws Exception {
        Integer n = jdbc.queryForObject("select count(*) from users where email = ?", Integer.class, ADMIN_EMAIL);
        if (n == null || n == 0) {
            signup(ADMIN_EMAIL);
            jdbc.update("update users set email_verified_at = now() where email = ?", ADMIN_EMAIL);
        }
        return login(ADMIN_EMAIL).getResponse().getCookie("access_token");
    }

    private long userId(String email) {
        return jdbc.queryForObject("select id from users where email = ?", Long.class, email);
    }

    private record Published(long weddingId, String slug) {
    }

    private Published publishedInvitation(Cookie c) throws Exception {
        MvcResult w = mvc.perform(post("/api/weddings").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"콘솔 테스트\"}")).andExpect(status().isCreated()).andReturn();
        long id = ((Number) JsonPath.read(w.getResponse().getContentAsString(), "$.id")).longValue();
        MvcResult inv = mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"templateId":"classic","themePreset":"champagne","fontChoice":"serif_a",
                         "decorationOn":true,"title":"콘솔"}
                        """)).andExpect(status().isOk()).andReturn();
        String slug = JsonPath.read(inv.getResponse().getContentAsString(), "$.slug");
        mvc.perform(post("/api/weddings/" + id + "/invitation/publish").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"link\"}"))
                .andExpect(status().isOk());
        return new Published(id, slug);
    }

    private void postJson(Cookie c, String path, String body, int expected) throws Exception {
        mvc.perform(post(path).cookie(c).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expected));
    }

    @Test
    void 운영자가_아니면_운영자_API는_모두_찾을수_없다() throws Exception {
        Cookie user = newUser("co-" + UUID.randomUUID() + "@example.com");
        mvc.perform(get("/api/admin/overview").cookie(user)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/users").cookie(user)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/invitations").cookie(user)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/actions").cookie(user)).andExpect(status().isNotFound());
        postJson(user, "/api/admin/users/1/suspend", "{\"reason\":\"x\"}", 404);
        mvc.perform(get("/api/admin/overview")).andExpect(status().isUnauthorized());
    }

    @Test
    void 현황은_숫자를_돌려준다() throws Exception {
        Cookie admin = admin();
        mvc.perform(get("/api/admin/overview").cookie(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.users").isNumber())
                .andExpect(jsonPath("$.suspendedUsers").isNumber())
                .andExpect(jsonPath("$.publicInvitations").isNumber())
                .andExpect(jsonPath("$.openReports").isNumber());
    }

    @Test
    void 회원을_이메일로_검색하고_와일드카드는_글자로_본다() throws Exception {
        Cookie admin = admin();
        String key = UUID.randomUUID().toString().substring(0, 8);
        String email = "find-" + key + "@example.com";
        Cookie user = newUser(email);
        publishedInvitation(user);

        mvc.perform(get("/api/admin/users").param("q", key.toUpperCase()).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].email").value(email))
                .andExpect(jsonPath("$.items[0].weddingCount").value(1))
                .andExpect(jsonPath("$.items[0].suspended").value(false))
                .andExpect(jsonPath("$.items[0].google").value(false))
                .andExpect(jsonPath("$.items[0].admin").value(false));
        mvc.perform(get("/api/admin/users").param("q", "%").cookie(admin))
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void 이용_정지하면_로그인과_공개가_막히고_청첩장은_비공개가_되며_해제하면_로그인된다() throws Exception {
        Cookie admin = admin();
        String email = "sus-" + UUID.randomUUID() + "@example.com";
        Cookie user = newUser(email);
        Published p = publishedInvitation(user);
        long uid = userId(email);

        postJson(admin, "/api/admin/users/" + uid + "/suspend", "{\"reason\":\" \"}", 400);
        postJson(admin, "/api/admin/users/" + uid + "/suspend", "{\"reason\":\"반복 신고\"}", 204);

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("account_suspended"));
        // 이미 받은 로그인으로 다시 공개할 수도 없다.
        postJson(user, "/api/weddings/" + p.weddingId() + "/invitation/publish", "{\"visibility\":\"link\"}", 403);
        assertEquals("private", jdbc.queryForObject("select visibility from invitations where wedding_id = ?",
                String.class, p.weddingId()));

        postJson(admin, "/api/admin/users/" + uid + "/unsuspend", "", 204);
        assertEquals(200, login(email).getResponse().getStatus());
    }

    @Test
    void 운영자_본인과_다른_운영자_계정은_처리할_수_없다() throws Exception {
        Cookie admin = admin();
        long adminId = userId(ADMIN_EMAIL);
        postJson(admin, "/api/admin/users/" + adminId + "/suspend", "{\"reason\":\"x\"}", 400);
        postJson(admin, "/api/admin/users/" + adminId + "/delete", "{\"reason\":\"x\"}", 400);
        postJson(admin, "/api/admin/users/99999999/suspend", "{\"reason\":\"x\"}", 404);
    }

    @Test
    void 강제_탈퇴하면_회원과_웨딩이_지워진다() throws Exception {
        Cookie admin = admin();
        String email = "del-" + UUID.randomUUID() + "@example.com";
        Cookie user = newUser(email);
        Published p = publishedInvitation(user);
        long uid = userId(email);

        postJson(admin, "/api/admin/users/" + uid + "/delete", "{}", 400);
        postJson(admin, "/api/admin/users/" + uid + "/delete", "{\"reason\":\"운영 정책 위반\"}", 204);

        assertEquals(0, jdbc.queryForObject("select count(*) from users where id = ?", Integer.class, uid));
        assertEquals(0, jdbc.queryForObject("select count(*) from weddings where id = ?", Integer.class,
                p.weddingId()));
        assertEquals(401, login(email).getResponse().getStatus());
    }

    @Test
    void 청첩장을_검색해_차단하고_해제한다() throws Exception {
        Cookie admin = admin();
        Cookie user = newUser("inv-" + UUID.randomUUID() + "@example.com");
        Published p = publishedInvitation(user);

        mvc.perform(get("/api/admin/invitations").param("q", p.slug()).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].weddingId").value(p.weddingId()))
                .andExpect(jsonPath("$.items[0].blocked").value(false))
                .andExpect(jsonPath("$.items[0].ownerNickname").value("콘솔테스트"));

        postJson(admin, "/api/admin/invitations/" + p.weddingId() + "/block", "{\"reason\":\"운영 정책 위반\"}", 204);
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from invitations where wedding_id = ? and blocked_at is not null", Integer.class,
                p.weddingId()));
        assertEquals("private", jdbc.queryForObject("select visibility from invitations where wedding_id = ?",
                String.class, p.weddingId()));
        postJson(user, "/api/weddings/" + p.weddingId() + "/invitation/publish", "{\"visibility\":\"link\"}", 403);

        postJson(admin, "/api/admin/invitations/" + p.weddingId() + "/unblock", "", 204);
        postJson(user, "/api/weddings/" + p.weddingId() + "/invitation/publish", "{\"visibility\":\"link\"}", 200);
    }

    @Test
    void 조치는_운영_기록에_남고_이메일은_담지_않는다() throws Exception {
        Cookie admin = admin();
        String email = "log-" + UUID.randomUUID() + "@example.com";
        newUser(email);
        long uid = userId(email);
        postJson(admin, "/api/admin/users/" + uid + "/suspend", "{\"reason\":\"기록 확인\"}", 204);

        MvcResult r = mvc.perform(get("/api/admin/actions").cookie(admin)).andExpect(status().isOk()).andReturn();
        String body = r.getResponse().getContentAsString();
        List<Object> hits = JsonPath.read(body,
                "$[?(@.action == 'suspend_user' && @.targetId == " + uid + ")].detail");
        assertEquals(1, hits.size());
        assertEquals("기록 확인", hits.get(0));
        assertTrue(!body.contains(email));
    }

    @Test
    void 강제_탈퇴된_이메일은_다시_가입할_수_없고_운영자가_풀_수_있다() throws Exception {
        Cookie admin = admin();
        String email = "ban-" + UUID.randomUUID() + "@example.com";
        signup(email);
        long id = userId(email);

        postJson(admin, "/api/admin/users/" + id + "/delete", "{\"reason\":\"반복 신고\"}", 204);

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"재가입","agreedToTerms":true}
                        """.formatted(email.toUpperCase(), PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("email_banned"));
        // 이메일 원문은 남기지 않고 해시만 둔다.
        assertEquals(0, jdbc.queryForObject("select count(*) from banned_emails where email_hash = ?",
                Integer.class, email));

        postJson(admin, "/api/admin/email-bans/release",
                "{\"email\":\"%s\",\"reason\":\"오조치\"}".formatted(email), 204);
        signup(email);
        postJson(admin, "/api/admin/email-bans/release",
                "{\"email\":\"%s\",\"reason\":\"다시\"}".formatted(email), 404);
    }

    @Test
    void 본인_탈퇴한_이메일은_막지_않는다() throws Exception {
        String email = "wd-" + UUID.randomUUID() + "@example.com";
        Cookie c = newUser(email);
        mvc.perform(post("/api/users/me/withdraw").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"" + PASSWORD + "\"}")).andExpect(status().isNoContent());
        signup(email);
    }
}
