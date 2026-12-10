package com.eorzeawedding.sheet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eorzeawedding.mail.MailSender;
import com.eorzeawedding.notify.SheetDigestService;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 언약시트 알림 메일: 새 지원은 글쓴이에게, 수락은 지원자에게. 캐릭터명·링크·지원 내용은 메일에 담지 않는다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SheetNotifyTest {

    private static final String PASSWORD = "password-1234";
    private static final String KAKAO = "https://open.kakao.com/o/zZyYxX99";

    record Sent(String to, String subject, String text) {
    }

    static class Mailbox implements MailSender {
        final List<Sent> sent = new ArrayList<>();

        @Override
        public synchronized void send(String to, String subject, String text) {
            sent.add(new Sent(to, subject, text));
        }

        synchronized List<Sent> to(String email) {
            // 가입 때 나가는 인증 메일은 빼고 알림 메일만 본다.
            return sent.stream().filter(s -> s.to().equals(email) && (s.subject().contains("새 지원") || s.subject().contains("수락") || s.subject().contains("새 모집글"))).toList();
        }
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        Mailbox sheetMailbox() {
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
    SheetDigestService digest;

    private record Person(String email, Cookie cookie) {
    }

    private Person person() throws Exception {
        String email = "sheet-notify-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"알림","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
        jdbc.update("update users set email_verified_at = now() where email = ?", email);
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        return new Person(email, r.getResponse().getCookie("access_token"));
    }

    @Test
    void newApplicationAndAcceptanceAreMailedWithoutPrivateDetails() throws Exception {
        Person owner = person();
        Person applicant = person();

        MvcResult c = mvc.perform(post("/api/sheets").cookie(owner.cookie()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"content":{"world":"tonberry","times":["weekend"],"styles":["housing"],"voice":"yes",
                                    "relation":"close_friend","slots":"1","keywords":"차분"},
                         "characterName":"비밀캐릭터","kakaoUrl":"%s","adultConfirmed":true}
                        """.formatted(KAKAO))).andExpect(status().isCreated()).andReturn();
        long sheetId = ((Number) JsonPath.read(c.getResponse().getContentAsString(), "$.id")).longValue();
        mvc.perform(post("/api/sheets/" + sheetId + "/publish").cookie(owner.cookie())).andExpect(status().isOk());

        mvc.perform(post("/api/sheets/" + sheetId + "/apply").cookie(applicant.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"characterName":"지원자캐릭","message":"지원 내용 비밀","adultConfirmed":true}
                        """)).andExpect(status().isCreated());

        digest.send(Instant.now());
        List<Sent> toOwner = mailbox.to(owner.email());
        assertEquals(1, toOwner.size());
        assertTrue(toOwner.get(0).subject().contains("새 지원 1건"));
        assertFalse(toOwner.get(0).text().contains("지원자캐릭"));
        assertFalse(toOwner.get(0).text().contains("지원 내용 비밀"));
        assertEquals(0, mailbox.to(applicant.email()).size());

        long appId = jdbc.queryForObject("select id from sheet_applications where sheet_id = ?", Long.class, sheetId);
        mvc.perform(post("/api/sheets/" + sheetId + "/applications/" + appId + "/accept").cookie(owner.cookie()))
                .andExpect(status().isOk());

        digest.send(Instant.now());
        List<Sent> toApplicant = mailbox.to(applicant.email());
        assertEquals(1, toApplicant.size());
        assertTrue(toApplicant.get(0).subject().contains("수락"));
        assertFalse(toApplicant.get(0).text().contains("비밀캐릭터"));
        assertFalse(toApplicant.get(0).text().contains(KAKAO));
    }

    @Test
    void turnedOffOwnerGetsNoMail() throws Exception {
        Person owner = person();
        Person applicant = person();
        mvc.perform(patch("/api/users/me/notifications").cookie(owner.cookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"sheetNotify\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sheetNotify").value(false));

        MvcResult c = mvc.perform(post("/api/sheets").cookie(owner.cookie()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"content":{"world":"fenrir","times":["late"],"styles":["housing"],"voice":"no",
                                    "relation":"romance","slots":"1","keywords":"조용"},
                         "characterName":"끈사람","kakaoUrl":"%s","adultConfirmed":true}
                        """.formatted(KAKAO))).andExpect(status().isCreated()).andReturn();
        long sheetId = ((Number) JsonPath.read(c.getResponse().getContentAsString(), "$.id")).longValue();
        mvc.perform(post("/api/sheets/" + sheetId + "/publish").cookie(owner.cookie())).andExpect(status().isOk());
        mvc.perform(post("/api/sheets/" + sheetId + "/apply").cookie(applicant.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"characterName\":\"지원\",\"message\":\"\",\"adultConfirmed\":true}"))
                .andExpect(status().isCreated());

        digest.send(Instant.now());
        assertEquals(0, mailbox.to(owner.email()).size());
    }
    @Test
    void savedSearchMailTellsOnlyTheCountOfNewMatchingSheets() throws Exception {
        Person watcher = person();
        Person writer = person();
        mvc.perform(post("/api/sheets/searches").cookie(watcher.cookie()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"초코보 찾기\",\"query\":\"world=chocobo\"}")).andExpect(status().isCreated());

        MvcResult c = mvc.perform(post("/api/sheets").cookie(writer.cookie()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"content":{"world":"chocobo","times":["weekend"],"styles":["housing"],"voice":"yes",
                                    "relation":"close_friend","slots":"1","keywords":"새글"},
                         "characterName":"비밀글쓴이","kakaoUrl":"%s","adultConfirmed":true}
                        """.formatted(KAKAO))).andExpect(status().isCreated()).andReturn();
        long sheetId = ((Number) JsonPath.read(c.getResponse().getContentAsString(), "$.id")).longValue();
        mvc.perform(post("/api/sheets/" + sheetId + "/publish").cookie(writer.cookie())).andExpect(status().isOk());

        digest.send(Instant.now());
        List<Sent> mails = mailbox.to(watcher.email());
        assertEquals(1, mails.size());
        assertTrue(mails.get(0).subject().contains("새 모집글"));
        assertTrue(mails.get(0).text().contains("초코보 찾기"));
        assertFalse(mails.get(0).text().contains("비밀글쓴이"));
        // 글을 쓴 사람 자신에게는 가지 않는다.
        assertEquals(0, mailbox.to(writer.email()).size());
    }
}
