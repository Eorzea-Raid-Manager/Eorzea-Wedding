package com.eorzeawedding.inquiry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eorzeawedding.mail.MailSender;
import com.eorzeawedding.notify.ReportDigestService;
import com.eorzeawedding.user.AccountService;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** 사이트 문의: 비로그인·로그인 접수, 문의 주소로 보기, 답변, 보관·탈퇴 정리, 운영자 전용. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.admin.emails=inquiry-admin@example.com",
        "app.retention.cron-secret=test-cron-secret"})
class InquiryTest {

    private static final String PASSWORD = "password-1234";
    private static final String ADMIN = "inquiry-admin@example.com";
    private static final AtomicInteger IP = new AtomicInteger(1);

    record Sent(String to, String subject, String text) {
    }

    static class Mailbox implements MailSender {
        final List<Sent> sent = new ArrayList<>();

        @Override
        public synchronized void send(String to, String subject, String text) {
            sent.add(new Sent(to, subject, text));
        }

        synchronized Sent last(String to, String subjectPart) {
            return sent.stream().filter(s -> s.to().equals(to) && s.subject().contains(subjectPart))
                    .reduce((a, b) -> b).orElse(null);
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
    AccountService accounts;
    @Autowired
    ReportDigestService digest;

    /** 테스트마다 다른 접속 주소로 보내 횟수 제한이 서로 영향을 주지 않게 한다. */
    private static RequestPostProcessor fromNewIp() {
        String ip = "10.9.0." + IP.getAndIncrement();
        return r -> {
            r.setRemoteAddr(ip);
            return r;
        };
    }

    private static String body(String category, String email, String subject, String text) {
        return """
                {"category":"%s","email":"%s","subject":"%s","body":"%s"}
                """.formatted(category, email, subject, text);
    }

    private String uniqueEmail() {
        return "inquiry-" + UUID.randomUUID() + "@example.com";
    }

    private Cookie member(String email, boolean verified) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"문의닉","agreedToTerms":true}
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

    private Cookie admin() throws Exception {
        Integer n = jdbc.queryForObject("select count(*) from users where email = ?", Integer.class, ADMIN);
        if (n == null || n == 0) {
            return member(ADMIN, true);
        }
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(ADMIN, PASSWORD))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    private record Made(long id, String token) {
    }

    private Made createAnonymous(String email) throws Exception {
        MvcResult r = mvc.perform(post("/api/inquiries").with(fromNewIp()).contentType(MediaType.APPLICATION_JSON)
                .content(body("use", email, "사용 문의", "비밀문의내용"))).andExpect(status().isCreated()).andReturn();
        String json = r.getResponse().getContentAsString();
        return new Made(((Number) JsonPath.read(json, "$.id")).longValue(), JsonPath.read(json, "$.accessToken"));
    }

    @Test
    void anonymousInquiryIsReadableOnlyThroughItsSecretLink() throws Exception {
        String email = uniqueEmail();
        Made made = createAnonymous(email);

        // 접수 확인 메일에는 주소만 있고 문의 내용은 없다.
        Sent receipt = mailbox.last(email, "접수");
        assertTrue(receipt != null && receipt.text().contains("/contact/" + made.token()));
        assertFalse(receipt.text().contains("비밀문의내용"));

        mvc.perform(get("/api/inquiries/t/" + made.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subject").value("사용 문의"))
                .andExpect(jsonPath("$.status").value("open"))
                .andExpect(jsonPath("$.messages[0].sender").value("user"))
                .andExpect(jsonPath("$.messages[0].body").value("비밀문의내용"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.adminNote").doesNotExist());
        mvc.perform(get("/api/inquiries/t/" + made.token() + "x")).andExpect(status().isNotFound());
        mvc.perform(get("/api/inquiries/t/short")).andExpect(status().isNotFound());
    }

    @Test
    void validationRejectsBadCategoryEmailAndEmptyText() throws Exception {
        mvc.perform(post("/api/inquiries").with(fromNewIp()).contentType(MediaType.APPLICATION_JSON)
                .content(body("nope", uniqueEmail(), "제목", "내용"))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/inquiries").with(fromNewIp()).contentType(MediaType.APPLICATION_JSON)
                .content(body("use", "not-an-email", "제목", "내용"))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/inquiries").with(fromNewIp()).contentType(MediaType.APPLICATION_JSON)
                .content(body("use", uniqueEmail(), " ", "내용"))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/inquiries").with(fromNewIp()).contentType(MediaType.APPLICATION_JSON)
                .content(body("use", uniqueEmail(), "제목", " "))).andExpect(status().isBadRequest());
        // 비로그인인데 이메일이 없으면 답변을 받을 곳이 없다.
        mvc.perform(post("/api/inquiries").with(fromNewIp()).contentType(MediaType.APPLICATION_JSON)
                .content(body("use", "", "제목", "내용"))).andExpect(status().isBadRequest());
    }

    @Test
    void sameAddressCannotSendTooManyInquiries() throws Exception {
        // 같은 주소에서는 기본 10분에 5번까지.
        RequestPostProcessor fixed = r -> {
            r.setRemoteAddr("10.8.8.8");
            return r;
        };
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/inquiries").with(fixed).contentType(MediaType.APPLICATION_JSON)
                    .content(body("other", uniqueEmail(), "제목", "내용"))).andExpect(status().isCreated());
        }
        mvc.perform(post("/api/inquiries").with(fixed).contentType(MediaType.APPLICATION_JSON)
                .content(body("other", uniqueEmail(), "제목", "내용"))).andExpect(status().isTooManyRequests());
    }

    @Test
    void followUpMessagesAreCappedAndReopenTheInquiry() throws Exception {
        Made made = createAnonymous(uniqueEmail());
        // 처음 글 포함 5번까지.
        for (int i = 0; i < 4; i++) {
            mvc.perform(post("/api/inquiries/t/" + made.token() + "/messages").with(fromNewIp())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"추가 " + i + "\"}"))
                    .andExpect(status().isCreated());
        }
        mvc.perform(post("/api/inquiries/t/" + made.token() + "/messages").with(fromNewIp())
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"여섯 번째\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("inquiry_message_limit"));
        mvc.perform(get("/api/inquiries/t/" + made.token()))
                .andExpect(jsonPath("$.canReply").value(false))
                .andExpect(jsonPath("$.messages.length()").value(5));
    }

    @Test
    void memberInquiryUsesAccountEmailAndStaysPrivateToThatMember() throws Exception {
        String email = uniqueEmail();
        Cookie owner = member(email, false);
        Cookie other = member(uniqueEmail(), false);

        MvcResult r = mvc.perform(post("/api/inquiries").cookie(owner).with(fromNewIp())
                .contentType(MediaType.APPLICATION_JSON).content(body("account", "", "계정 문의", "계정 내용")))
                .andExpect(status().isCreated()).andReturn();
        long id = ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.id")).longValue();
        assertTrue(mailbox.last(email, "접수") != null, "이메일을 비우면 계정 이메일로 보낸다.");

        mvc.perform(get("/api/inquiries/mine").cookie(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].subject").value("계정 문의"));
        mvc.perform(get("/api/inquiries/mine/" + id).cookie(owner)).andExpect(status().isOk());
        mvc.perform(post("/api/inquiries/mine/" + id + "/messages").cookie(owner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"덧붙임\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.messages.length()").value(2));

        mvc.perform(get("/api/inquiries/mine/" + id).cookie(other)).andExpect(status().isNotFound());
        mvc.perform(post("/api/inquiries/mine/" + id + "/messages").cookie(other)
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"남의 문의\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/inquiries/mine")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/inquiries/mine").cookie(other)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void onlyAdminHandlesInquiriesAndEveryActionIsLogged() throws Exception {
        String email = uniqueEmail();
        Made made = createAnonymous(email);
        Cookie stranger = member(uniqueEmail(), true);

        mvc.perform(get("/api/admin/inquiries")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/inquiries").cookie(stranger)).andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/inquiries/" + made.id() + "/reply").cookie(stranger)
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"답변\"}")).andExpect(status().isNotFound());

        Cookie admin = admin();
        mvc.perform(get("/api/admin/inquiries?status=open").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + made.id() + ")].email").value(email));

        mvc.perform(post("/api/admin/inquiries/" + made.id() + "/reply").cookie(admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"비밀답변내용\"}"))
                .andExpect(status().isNoContent());
        Sent notice = mailbox.last(email, "답변");
        assertTrue(notice != null && notice.text().contains("/contact/" + made.token()));
        assertFalse(notice.text().contains("비밀답변내용"), "답변 내용은 메일에 담지 않는다.");

        mvc.perform(get("/api/inquiries/t/" + made.token()))
                .andExpect(jsonPath("$.status").value("answered"))
                .andExpect(jsonPath("$.messages[1].sender").value("admin"))
                .andExpect(jsonPath("$.messages[1].body").value("비밀답변내용"));

        // 문의한 사람이 다시 쓰면 대기 상태로 돌아온다.
        mvc.perform(post("/api/inquiries/t/" + made.token() + "/messages").with(fromNewIp())
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"한 가지 더\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("open"));

        // 처리 완료: 메모를 남기고, 더 이상 글을 받지 않는다.
        mvc.perform(put("/api/admin/inquiries/" + made.id()).cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"done\",\"note\":\"확인 끝\"}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/admin/inquiries?status=done").cookie(admin))
                .andExpect(jsonPath("$[?(@.id==" + made.id() + ")].adminNote").value("확인 끝"));
        mvc.perform(post("/api/inquiries/t/" + made.token() + "/messages").with(fromNewIp())
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"끝난 뒤\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("inquiry_closed"));
        mvc.perform(put("/api/admin/inquiries/" + made.id()).cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"bogus\"}")).andExpect(status().isBadRequest());

        Integer logged = jdbc.queryForObject(
                "select count(*) from admin_actions where target_type = 'inquiry' and target_id = ?",
                Integer.class, made.id());
        assertEquals(2, logged);
        String detail = jdbc.queryForObject(
                "select string_agg(coalesce(detail, ''), ',') from admin_actions where target_type = 'inquiry' and target_id = ?",
                String.class, made.id());
        assertFalse(detail.contains("비밀답변내용"), "운영 기록에는 답변 내용을 남기지 않는다.");
    }

    @Test
    void resolvedInquiriesAreDeletedAfterAYearAndOpenOnesAreKept() throws Exception {
        Made old = createAnonymous(uniqueEmail());
        Made recent = createAnonymous(uniqueEmail());
        Made open = createAnonymous(uniqueEmail());
        jdbc.update("update inquiries set status = 'done', resolved_at = ? where id = ?",
                java.sql.Timestamp.from(Instant.now().minusSeconds(366L * 86400)), old.id());
        jdbc.update("update inquiries set status = 'done', resolved_at = ? where id = ?",
                java.sql.Timestamp.from(Instant.now().minusSeconds(100L * 86400)), recent.id());

        mvc.perform(post("/api/internal/retention/purge").header("X-Cron-Secret", "test-cron-secret"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/inquiries/t/" + old.token())).andExpect(status().isNotFound());
        mvc.perform(get("/api/inquiries/t/" + recent.token())).andExpect(status().isOk());
        mvc.perform(get("/api/inquiries/t/" + open.token())).andExpect(status().isOk());
        Integer messages = jdbc.queryForObject("select count(*) from inquiry_messages where inquiry_id = ?",
                Integer.class, old.id());
        assertEquals(0, messages);
    }

    @Test
    void withdrawalDeletesTheMembersInquiries() throws Exception {
        String email = uniqueEmail();
        Cookie owner = member(email, false);
        MvcResult r = mvc.perform(post("/api/inquiries").cookie(owner).with(fromNewIp())
                .contentType(MediaType.APPLICATION_JSON).content(body("rights", "", "권리 문의", "내용")))
                .andExpect(status().isCreated()).andReturn();
        String token = JsonPath.read(r.getResponse().getContentAsString(), "$.accessToken");
        long userId = jdbc.queryForObject("select id from users where email = ?", Long.class, email);

        accounts.deleteAccount(userId);

        mvc.perform(get("/api/inquiries/t/" + token)).andExpect(status().isNotFound());
        Integer left = jdbc.queryForObject("select count(*) from inquiries where user_id = ?", Integer.class, userId);
        assertEquals(0, left);
    }

    @Test
    void dailyDigestMentionsOpenInquiryCountWithoutContent() throws Exception {
        createAnonymous(uniqueEmail());
        digest.send(Instant.now());
        Sent mail = mailbox.last(ADMIN, "문의");
        assertTrue(mail != null, "대기 중인 문의가 있으면 운영자에게 요약 메일이 간다.");
        assertTrue(mail.text().contains("답변을 기다리는 문의가"));
        assertFalse(mail.text().contains("비밀문의내용"));
    }
}
