package com.eorzeawedding.notify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eorzeawedding.mail.MailSender;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 신고 알림 메일: 청첩장·방명록, 언약시트, 갤러리 신고를 합산해 종류별 건수만 알린다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.retention.cron-secret=test-cron-secret",
        "app.admin.emails=report-digest-admin@example.com"})
class ReportDigestTest {

    private static final String PASSWORD = "password-1234";
    private static final String ADMIN = "report-digest-admin@example.com";
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 4, 0, 0,
            (byte) 0xFF, (byte) 0xD9};

    record Sent(String to, String subject, String text) {
    }

    static class Mailbox implements MailSender {
        final List<Sent> sent = new ArrayList<>();

        @Override
        public synchronized void send(String to, String subject, String text) {
            sent.add(new Sent(to, subject, text));
        }

        synchronized Sent lastDigest() {
            return sent.stream().filter(s -> s.to().equals(ADMIN) && s.subject().contains("처리 대기 신고"))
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
    ReportDigestService digest;

    private Cookie person() throws Exception {
        String email = "report-digest-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"신고","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
        jdbc.update("update users set email_verified_at = now() where email = ?", email);
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    private static int countOf(String text, String label) {
        Matcher m = Pattern.compile(label + " (\\d+)건").matcher(text);
        assertEquals(true, m.find(), label + " 건수가 메일에 있어야 합니다.");
        return Integer.parseInt(m.group(1));
    }

    @Test
    void mailCountsSheetAndGalleryReportsByKindWithoutContent() throws Exception {
        Cookie owner = person();
        Cookie reporter = person();

        // 언약시트 글 하나와 갤러리 사진 하나를 만들고 신고한다. 처음 상태는 비교용으로 먼저 센다.
        MvcResult sheet = mvc.perform(post("/api/sheets").cookie(owner).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"content":{"world":"moogle","times":["weekend"],"styles":["housing"],"voice":"yes",
                                    "relation":"close_friend","slots":"1","keywords":"비밀키워드"},
                         "characterName":"신고글쓴이","kakaoUrl":"https://open.kakao.com/o/rEpOrTdIgEsT1","adultConfirmed":true}
                        """)).andExpect(status().isCreated()).andReturn();
        long sheetId = ((Number) JsonPath.read(sheet.getResponse().getContentAsString(), "$.id")).longValue();
        mvc.perform(post("/api/sheets/" + sheetId + "/publish").cookie(owner)).andExpect(status().isOk());
        MvcResult photo = mvc.perform(multipart("/api/gallery")
                        .file(new MockMultipartFile("file", "a.jpg", "image/jpeg", JPEG)).cookie(owner)
                        .param("noNameplate", "true"))
                .andExpect(status().isCreated()).andReturn();
        long photoId = ((Number) JsonPath.read(photo.getResponse().getContentAsString(), "$.id")).longValue();

        digest.send(Instant.now());
        Sent before = mailbox.lastDigest();
        int sheetBefore = before == null ? 0 : countOf(before.text(), "언약시트");
        int galleryBefore = before == null ? 0 : countOf(before.text(), "갤러리");

        mvc.perform(post("/api/sheets/" + sheetId + "/report").cookie(reporter).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"other\",\"detail\":\"비밀신고내용\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/gallery/" + photoId + "/report").cookie(reporter).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"privacy\",\"detail\":\"\"}")).andExpect(status().isCreated());

        digest.send(Instant.now());
        Sent after = mailbox.lastDigest();
        assertFalse(after == null);
        assertEquals(sheetBefore + 1, countOf(after.text(), "언약시트"));
        assertEquals(galleryBefore + 1, countOf(after.text(), "갤러리"));
        // 신고 내용과 글 내용은 메일에 담지 않는다.
        assertFalse(after.text().contains("비밀신고내용"));
        assertFalse(after.text().contains("비밀키워드"));
        assertFalse(after.text().contains("신고글쓴이"));
    }
}
