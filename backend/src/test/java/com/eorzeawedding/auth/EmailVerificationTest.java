package com.eorzeawedding.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eorzeawedding.mail.MailSender;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 이메일 인증, 인증 전 공개·초대 차단, 비밀번호 재설정. 메일은 보내지 않고 모아 두었다가 링크를 꺼내 쓴다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.verification.required=true")
class EmailVerificationTest {

    private static final String PASSWORD = "password-1234";
    private static final Pattern LINK = Pattern.compile("token=([A-Za-z0-9_-]+)");

    record Sent(String to, String subject, String text) {
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        CollectingMailSender collectingMailSender() {
            return new CollectingMailSender();
        }
    }

    static class CollectingMailSender implements MailSender {
        final List<Sent> sent = new ArrayList<>();

        @Override
        public synchronized void send(String to, String subject, String text) {
            sent.add(new Sent(to, subject, text));
        }

        synchronized Sent last(String to) {
            for (int i = sent.size() - 1; i >= 0; i--) {
                if (sent.get(i).to().equals(to)) {
                    return sent.get(i);
                }
            }
            throw new AssertionError("보낸 메일이 없습니다: " + to);
        }

        synchronized int count(String to) {
            return (int) sent.stream().filter(s -> s.to().equals(to)).count();
        }
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    CollectingMailSender mailbox;

    private String register() throws Exception {
        String email = "ver-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"인증테스트","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.emailVerified").value(false));
        return email;
    }

    private Cookie login(String email, String password) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    private String tokenOf(String email) {
        Matcher m = LINK.matcher(mailbox.last(email).text());
        if (!m.find()) {
            throw new AssertionError("메일에 링크가 없습니다.");
        }
        return m.group(1);
    }

    private void verify(String token, int expectedStatus) throws Exception {
        mvc.perform(post("/api/auth/verify-email").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"%s\"}".formatted(token))).andExpect(status().is(expectedStatus));
    }

    private long createWedding(Cookie c) throws Exception {
        MvcResult r = mvc.perform(post("/api/weddings").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"인증 테스트\"}")).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.id")).longValue();
    }

    @Test
    void 가입하면_인증_메일이_가고_링크를_열면_인증된다() throws Exception {
        String email = register();
        assertEquals(1, mailbox.count(email));
        String token = tokenOf(email);

        verify(token, 204);
        Cookie c = login(email, PASSWORD);
        mvc.perform(get("/api/users/me").cookie(c)).andExpect(jsonPath("$.emailVerified").value(true));
        // 한 번 쓴 링크는 다시 쓸 수 없다.
        verify(token, 400);
    }

    @Test
    void 엉뚱한_토큰은_거절한다() throws Exception {
        verify("not-a-real-token", 400);
    }

    @Test
    void 인증_전에는_청첩장_공개와_멤버_초대가_막힌다() throws Exception {
        String email = register();
        Cookie c = login(email, PASSWORD);
        long weddingId = createWedding(c);

        mvc.perform(post("/api/weddings/" + weddingId + "/invites").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"partner\",\"permission\":\"write\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error").value("email_not_verified"));
        mvc.perform(post("/api/weddings/" + weddingId + "/invitation/publish").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"public\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error").value("email_not_verified"));

        // 편집은 인증 전에도 된다.
        mvc.perform(put("/api/weddings/" + weddingId + "/invitation").cookie(c)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"templateId\":\"classic\",\"themePreset\":\"champagne\",\"fontChoice\":\"serif_a\","
                        + "\"decorationOn\":true,\"title\":\"편집\"}"))
                .andExpect(status().isOk());

        verify(tokenOf(email), 204);
        mvc.perform(post("/api/weddings/" + weddingId + "/invites").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"partner\",\"permission\":\"write\"}")).andExpect(status().isCreated());
    }

    @Test
    void 인증_메일_다시_보내기는_횟수가_제한되고_인증_후에는_보내지_않는다() throws Exception {
        String email = register();
        Cookie c = login(email, PASSWORD);
        for (int i = 0; i < 3; i++) {
            mvc.perform(post("/api/users/me/verification/resend").cookie(c)).andExpect(status().isNoContent());
        }
        mvc.perform(post("/api/users/me/verification/resend").cookie(c)).andExpect(status().isTooManyRequests());
        // 새 링크를 보내면 이전 링크는 쓸 수 없다. 마지막으로 온 링크만 유효하다.
        verify(tokenOf(email), 204);

        int before = mailbox.count(email);
        mvc.perform(post("/api/users/me/verification/resend").cookie(c)).andExpect(status().isNoContent());
        assertEquals(before, mailbox.count(email));
    }

    @Test
    void 이전_인증_링크는_새_링크가_오면_무효가_된다() throws Exception {
        String email = register();
        String first = tokenOf(email);
        Cookie c = login(email, PASSWORD);
        mvc.perform(post("/api/users/me/verification/resend").cookie(c)).andExpect(status().isNoContent());
        verify(first, 400);
        verify(tokenOf(email), 204);
    }

    @Test
    void 비밀번호를_재설정하면_새_비밀번호로만_로그인되고_다른_기기는_로그아웃된다() throws Exception {
        String email = register();
        MvcResult old = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        Cookie oldRefresh = old.getResponse().getCookie("refresh_token");

        mvc.perform(post("/api/auth/password-reset/request").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\"}".formatted(email))).andExpect(status().isNoContent());
        String token = tokenOf(email);

        mvc.perform(post("/api/auth/password-reset/confirm").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"%s\",\"newPassword\":\"brand-new-pass-1\"}".formatted(token)))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isUnauthorized());
        Cookie c = login(email, "brand-new-pass-1");
        mvc.perform(get("/api/users/me").cookie(c)).andExpect(jsonPath("$.emailVerified").value(true));
        // 재설정 전에 받은 갱신 토큰은 쓸 수 없다.
        mvc.perform(post("/api/auth/refresh").cookie(oldRefresh)).andExpect(status().isUnauthorized());
        // 같은 링크로 두 번 바꿀 수 없다.
        mvc.perform(post("/api/auth/password-reset/confirm").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"%s\",\"newPassword\":\"another-pass-123\"}".formatted(token)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 인증_링크로는_비밀번호를_바꿀_수_없다() throws Exception {
        String email = register();
        String verifyToken = tokenOf(email);
        mvc.perform(post("/api/auth/password-reset/confirm").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"%s\",\"newPassword\":\"brand-new-pass-1\"}".formatted(verifyToken)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 없는_이메일로_재설정을_요청해도_같은_응답을_주고_메일은_가지_않는다() throws Exception {
        String ghost = "ghost-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/password-reset/request").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\"}".formatted(ghost))).andExpect(status().isNoContent());
        assertEquals(0, mailbox.count(ghost));
    }

    @Test
    void 재설정_요청은_같은_이메일에_횟수가_제한된다() throws Exception {
        String email = register();
        for (int i = 0; i < 3; i++) {
            mvc.perform(post("/api/auth/password-reset/request").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"%s\"}".formatted(email))).andExpect(status().isNoContent());
        }
        mvc.perform(post("/api/auth/password-reset/request").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\"}".formatted(email))).andExpect(status().isTooManyRequests());
    }
}
