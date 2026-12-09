package com.eorzeawedding.retention;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 예식 완료 처리, 완료 후 180일이 지난 사진의 삭제, 예약 호출용 주소. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.retention.cron-secret=test-cron-secret")
class PhotoRetentionTest {

    private static final String PASSWORD = "password-1234";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    PhotoRetentionRunner runner;

    private Cookie newUser() throws Exception {
        String email = "ret-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"보관","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    private record Wedding(long id, String slug, String url) {
    }

    /** 사진 한 장을 올려 청첩장에 넣고 공개한 웨딩. */
    private Wedding weddingWithPhoto(Cookie c) throws Exception {
        MvcResult w = mvc.perform(post("/api/weddings").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"보관 테스트\"}")).andExpect(status().isCreated()).andReturn();
        long id = ((Number) JsonPath.read(w.getResponse().getContentAsString(), "$.id")).longValue();
        MvcResult up = mvc.perform(multipart("/api/weddings/" + id + "/images")
                .file(new MockMultipartFile("file", "a.png", "image/png", PNG)).cookie(c))
                .andExpect(status().isCreated()).andReturn();
        String url = JsonPath.read(up.getResponse().getContentAsString(), "$.url");
        MvcResult inv = mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"templateId":"classic","themePreset":"champagne","fontChoice":"serif_a",
                         "decorationOn":true,"title":"사진",
                         "content":{"coverImage":"%s","photos":["%s"],"groomName":"알"}}
                        """.formatted(url, url))).andExpect(status().isOk()).andReturn();
        String slug = JsonPath.read(inv.getResponse().getContentAsString(), "$.slug");
        return new Wedding(id, slug, url);
    }

    private void complete(Cookie c, long id) throws Exception {
        mvc.perform(post("/api/weddings/" + id + "/complete").cookie(c)).andExpect(status().isOk());
    }

    private void backdateCompletion(long id, int days) {
        jdbc.update("update weddings set completed_at = ? where id = ?",
                java.sql.Timestamp.from(Instant.now().minusSeconds(days * 86400L + 60)), id);
    }

    private int imageRows(long id) {
        return jdbc.queryForObject("select count(*) from invitation_images where wedding_id = ?", Integer.class, id);
    }

    @Test
    void 완료하면_삭제_예정일이_나오고_되돌리면_사라진다() throws Exception {
        Cookie c = newUser();
        Wedding w = weddingWithPhoto(c);
        mvc.perform(post("/api/weddings/" + w.id() + "/complete").cookie(c))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("completed"))
                .andExpect(jsonPath("$.photosExpireAt").isNotEmpty())
                .andExpect(jsonPath("$.photosPurgedAt").doesNotExist());
        mvc.perform(post("/api/weddings/" + w.id() + "/reopen").cookie(c))
                .andExpect(jsonPath("$.status").value("planning"))
                .andExpect(jsonPath("$.photosExpireAt").doesNotExist());
    }

    @Test
    void 완료_후_180일이_지나면_사진과_청첩장의_사진_주소가_지워지고_글은_남는다() throws Exception {
        Cookie c = newUser();
        Wedding w = weddingWithPhoto(c);
        mvc.perform(post("/api/weddings/" + w.id() + "/invitation/publish").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"link\"}"));
        complete(c, w.id());
        backdateCompletion(w.id(), 181);

        runner.runOnce(Instant.now());

        assertEquals(0, imageRows(w.id()));
        mvc.perform(get(w.url())).andExpect(status().isNotFound());
        mvc.perform(get("/api/invitations/" + w.slug()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.groomName").value("알"))
                .andExpect(jsonPath("$.content.coverImage").doesNotExist())
                .andExpect(jsonPath("$.content.photos.length()").value(0));
        mvc.perform(get("/api/weddings/" + w.id()).cookie(c))
                .andExpect(jsonPath("$.photosPurgedAt").isNotEmpty())
                .andExpect(jsonPath("$.photosExpireAt").doesNotExist());
    }

    @Test
    void 완료_후_180일이_지나면_하객이_보낸_회신도_지워진다() throws Exception {
        Cookie c = newUser();
        Wedding w = weddingWithPhoto(c);
        mvc.perform(post("/api/weddings/" + w.id() + "/invitation/publish").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"link\"}"));
        mvc.perform(post("/api/invitations/" + w.slug() + "/responses").contentType(MediaType.APPLICATION_JSON)
                .content("{\"guestName\":\"빛의전사\",\"world\":\"톤베리\",\"attendanceStatus\":\"attending\"}"))
                .andExpect(status().isCreated());
        String count = """
                select count(*) from invitation_responses r join invitations i on i.id = r.invitation_id
                where i.wedding_id = ?""";
        assertEquals(1, jdbc.queryForObject(count, Integer.class, w.id()));

        complete(c, w.id());
        backdateCompletion(w.id(), 181);
        runner.runOnce(Instant.now());

        assertEquals(0, jdbc.queryForObject(count, Integer.class, w.id()));
    }

    @Test
    void 기간이_지나지_않았거나_완료_전이면_사진을_지우지_않는다() throws Exception {
        Cookie c = newUser();
        Wedding recent = weddingWithPhoto(c);
        complete(c, recent.id());
        backdateCompletion(recent.id(), 179);
        Wedding planning = weddingWithPhoto(c);

        runner.runOnce(Instant.now());

        assertEquals(1, imageRows(recent.id()));
        assertEquals(1, imageRows(planning.id()));
    }

    @Test
    void 지운_뒤_되돌리고_다시_완료하면_기간을_처음부터_센다() throws Exception {
        Cookie c = newUser();
        Wedding w = weddingWithPhoto(c);
        complete(c, w.id());
        backdateCompletion(w.id(), 200);
        runner.runOnce(Instant.now());
        assertEquals(0, imageRows(w.id()));

        mvc.perform(post("/api/weddings/" + w.id() + "/reopen").cookie(c)).andExpect(status().isOk());
        complete(c, w.id());
        mvc.perform(get("/api/weddings/" + w.id()).cookie(c))
                .andExpect(jsonPath("$.photosPurgedAt").doesNotExist())
                .andExpect(jsonPath("$.photosExpireAt").isNotEmpty());
    }

    @Test
    void 예약_호출은_비밀_값이_맞을_때만_실행된다() throws Exception {
        mvc.perform(post("/api/internal/retention/purge")).andExpect(status().isNotFound());
        mvc.perform(post("/api/internal/retention/purge").header("X-Cron-Secret", "wrong"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/internal/retention/purge").header("X-Cron-Secret", "test-cron-secret"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.failed").value(0));
    }
}
