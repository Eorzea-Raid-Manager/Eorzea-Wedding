package com.eorzeawedding.notify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eorzeawedding.mail.MailSender;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 새 회신 알림 메일과 신고 알림 호출 주소, 알림 끄기, 주인용 요약. 하객 이름이 메일에 담기지 않는지도 본다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.retention.cron-secret=test-cron-secret")
class NotifyTest {

    private static final String PASSWORD = "password-1234";

    record Sent(String to, String subject, String text) {
    }

    static class Mailbox implements MailSender {
        final List<Sent> sent = new ArrayList<>();

        @Override
        public synchronized void send(String to, String subject, String text) {
            sent.add(new Sent(to, subject, text));
        }

        /** 가입 때 나가는 인증 메일은 빼고, 회신 알림 메일만 돌려준다. */
        synchronized List<Sent> to(String email) {
            return sent.stream().filter(s -> s.to().equals(email) && s.subject().contains("새 회신")).toList();
        }
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        Mailbox mailbox() {
            return new Mailbox();
        }
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    Mailbox mailbox;
    @Autowired
    ReplyDigestService replyDigest;

    private record Owner(String email, Cookie cookie, long weddingId, String slug) {
    }

    private Owner ownerWithPublishedInvitation(boolean verified) throws Exception {
        String email = "notify-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"알림","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
        if (verified) {
            jdbc.update("update users set email_verified_at = now() where email = ?", email);
        }
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        Cookie c = r.getResponse().getCookie("access_token");
        MvcResult w = mvc.perform(post("/api/weddings").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"알림 테스트\"}")).andExpect(status().isCreated()).andReturn();
        long id = ((Number) JsonPath.read(w.getResponse().getContentAsString(), "$.id")).longValue();
        MvcResult inv = mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"templateId":"classic","themePreset":"champagne","fontChoice":"serif_a",
                         "decorationOn":true,"title":"알림"}
                        """)).andExpect(status().isOk()).andReturn();
        String slug = JsonPath.read(inv.getResponse().getContentAsString(), "$.slug");
        mvc.perform(post("/api/weddings/" + id + "/invitation/publish").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"link\"}"))
                .andExpect(status().isOk());
        return new Owner(email, c, id, slug);
    }

    private void reply(String slug, String name, String status) throws Exception {
        mvc.perform(post("/api/invitations/" + slug + "/responses").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"guestName":"%s","world":"톤베리","attendanceStatus":"%s","companionCount":0,"message":""}
                        """.formatted(name, status))).andExpect(status().isCreated());
        // 테스트 DB 에는 기본값이 없어 시각이 비어 있으므로 방금 받은 것으로 맞춘다.
        jdbc.update("update invitation_responses set created_at = now() where created_at is null");
    }

    @Test
    void 예약_호출은_비밀값이_맞아야_하고_틀리면_404이다() throws Exception {
        mvc.perform(post("/api/internal/notify/responses")).andExpect(status().isNotFound());
        mvc.perform(post("/api/internal/notify/responses").header("X-Cron-Secret", "wrong"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/internal/notify/reports").header("X-Cron-Secret", "wrong"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/internal/notify/responses").header("X-Cron-Secret", "test-cron-secret"))
                .andExpect(status().isOk());
    }

    @Test
    void 새_회신이_오면_인증한_주인에게_건수만_담아_보낸다() throws Exception {
        Owner o = ownerWithPublishedInvitation(true);
        reply(o.slug(), "비밀하객", "attending");
        reply(o.slug(), "다른하객", "declined");

        replyDigest.send(Instant.now());

        List<Sent> mails = mailbox.to(o.email());
        assertEquals(1, mails.size());
        String text = mails.get(0).text();
        assertTrue(text.contains("새 회신 2건"));
        assertTrue(text.contains("/weddings/" + o.weddingId() + "/responses"));
        assertFalse(text.contains("비밀하객") || text.contains("다른하객"));
    }

    @Test
    void 이메일_인증_전이거나_알림을_끄면_보내지_않는다() throws Exception {
        Owner unverified = ownerWithPublishedInvitation(false);
        reply(unverified.slug(), "하객", "attending");
        Owner off = ownerWithPublishedInvitation(true);
        mvc.perform(patch("/api/users/me/notifications").cookie(off.cookie()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"replyNotify\":false}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.replyNotify").value(false));
        reply(off.slug(), "하객", "attending");

        replyDigest.send(Instant.now());

        assertTrue(mailbox.to(unverified.email()).isEmpty());
        assertTrue(mailbox.to(off.email()).isEmpty());
    }

    @Test
    void 주인용_요약은_회신과_체크리스트_방명록_개수를_돌려준다() throws Exception {
        Owner o = ownerWithPublishedInvitation(true);
        reply(o.slug(), "하객A", "attending");
        reply(o.slug(), "하객B", "undecided");

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/weddings/" + o.weddingId() + "/dashboard").cookie(o.cookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.replies").value(2))
                .andExpect(jsonPath("$.attending").value(1))
                .andExpect(jsonPath("$.undecided").value(1))
                .andExpect(jsonPath("$.checklistTotal").value(0))
                .andExpect(jsonPath("$.guestbook").value(0));
    }
}
