package com.eorzeawedding.oauth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.HashMap;
import java.util.Map;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** Google 과는 통신하지 않고, 돌아온 사용자 정보를 가짜로 꾸며서 우리 쪽 흐름만 확인한다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GoogleLoginTest {

    private static final String PASSWORD = "password-1234";
    private static final Pattern STATE = Pattern.compile("state=([A-Za-z0-9_-]+)");

    static class StubGoogle implements GoogleOAuthClient {
        final Map<String, GoogleProfile> byCode = new HashMap<>();

        @Override
        public boolean enabled() {
            return true;
        }

        @Override
        public String authorizeUrl(String state, String codeChallenge, String redirectUri) {
            return "https://stub.example/auth?state=" + state + "&challenge=" + codeChallenge;
        }

        @Override
        public GoogleProfile exchange(String code, String codeVerifier, String redirectUri) {
            GoogleProfile p = byCode.get(code);
            if (p == null) {
                throw new IllegalStateException("알 수 없는 코드");
            }
            return p;
        }
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        StubGoogle stubGoogle() {
            return new StubGoogle();
        }
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    StubGoogle stub;
    @Autowired
    JdbcTemplate jdbc;

    private record Started(String state, Cookie flow) {
    }

    private Started start(String query) throws Exception {
        MvcResult r = mvc.perform(get("/api/auth/google/start" + query)).andExpect(status().isFound()).andReturn();
        String location = r.getResponse().getHeader("Location");
        Cookie flow = r.getResponse().getCookie("oauth_google");
        if (flow == null) {
            return new Started(null, null);
        }
        Matcher m = STATE.matcher(location);
        assertTrue(m.find());
        return new Started(m.group(1), flow);
    }

    private MvcResult callback(Started s, String code) throws Exception {
        return mvc.perform(get("/api/auth/google/callback").param("code", code).param("state", s.state())
                .cookie(s.flow())).andExpect(status().isFound()).andReturn();
    }

    private String uniqueEmail() {
        return "g-" + UUID.randomUUID() + "@example.com";
    }

    private GoogleProfile profile(String email, boolean verified) {
        return new GoogleProfile("sub-" + UUID.randomUUID(), email, verified, "구글 사용자");
    }

    private int count(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    private String location(MvcResult r) {
        return r.getResponse().getHeader("Location");
    }

    @Test
    void 사용_가능_여부를_알려_준다() throws Exception {
        mvc.perform(get("/api/auth/providers")).andExpect(status().isOk()).andExpect(jsonPath("$.google").value(true));
    }

    @Test
    void 약관에_동의하고_시작하면_가입되고_로그인된다() throws Exception {
        String email = uniqueEmail();
        stub.byCode.put("c1", profile(email, true));
        Started s = start("?mode=signup&agree=1&next=/my");
        MvcResult r = callback(s, "c1");

        assertEquals("/my", location(r));
        assertNotNull(r.getResponse().getCookie("access_token"));
        assertNotNull(r.getResponse().getCookie("refresh_token"));
        assertEquals(1, count("select count(*) from users where email = ? and email_verified_at is not null "
                + "and terms_agreed_at is not null and password_hash is null", email));
        mvc.perform(get("/api/users/me").cookie(r.getResponse().getCookie("access_token")))
                .andExpect(jsonPath("$.emailVerified").value(true)).andExpect(jsonPath("$.hasPassword").value(false));
    }

    @Test
    void 약관_동의_없이_가입_모드로_시작하면_거절한다() throws Exception {
        MvcResult r = mvc.perform(get("/api/auth/google/start?mode=signup")).andExpect(status().isFound()).andReturn();
        assertEquals("/signup?error=agree_required", location(r));
    }

    @Test
    void 가입하지_않은_사람이_로그인_모드로_오면_계정을_만들지_않는다() throws Exception {
        String email = uniqueEmail();
        stub.byCode.put("c2", profile(email, true));
        MvcResult r = callback(start("?mode=login"), "c2");

        assertEquals("/login?error=no_account", location(r));
        assertEquals(0, count("select count(*) from users where email = ?", email));
    }

    @Test
    void 같은_Google_계정으로_다시_로그인하면_같은_계정이다() throws Exception {
        String email = uniqueEmail();
        GoogleProfile p = profile(email, true);
        stub.byCode.put("c3a", p);
        stub.byCode.put("c3b", p);
        callback(start("?mode=signup&agree=1"), "c3a");
        MvcResult second = callback(start("?mode=login"), "c3b");

        assertEquals("/", location(second));
        assertEquals(1, count("select count(*) from users where email = ?", email));
        assertEquals(1, count("select count(*) from user_identities where subject = ?", p.subject()));
    }

    @Test
    void 인증된_기존_계정에는_연결하고_비밀번호_로그인도_그대로_된다() throws Exception {
        String email = uniqueEmail();
        register(email);
        // 이메일 인증을 마친 계정이라고 가정한다.
        jdbc.update("update users set email_verified_at = now() where email = ?", email);
        stub.byCode.put("c4", profile(email, true));
        MvcResult r = callback(start("?mode=login"), "c4");

        assertEquals("/", location(r));
        assertEquals(1, count("select count(*) from users where email = ?", email));
        assertEquals(1, count("select count(*) from user_identities i join users u on u.id = i.user_id "
                + "where u.email = ?", email));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void 인증되지_않은_기존_계정에_연결하면_미리_만들어_둔_비밀번호는_쓸_수_없다() throws Exception {
        String email = uniqueEmail();
        register(email);
        stub.byCode.put("c5", profile(email, true));
        callback(start("?mode=login"), "c5");

        assertEquals(1, count("select count(*) from users where email = ? and email_verified_at is not null "
                + "and password_hash is null", email));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 이메일이_확인되지_않은_Google_계정은_거절한다() throws Exception {
        String email = uniqueEmail();
        stub.byCode.put("c6", profile(email, false));
        MvcResult r = callback(start("?mode=signup&agree=1"), "c6");

        assertEquals("/signup?error=email_unverified", location(r));
        assertEquals(0, count("select count(*) from users where email = ?", email));
    }

    @Test
    void state_가_다르거나_쿠키가_없으면_거절한다() throws Exception {
        stub.byCode.put("c7", profile(uniqueEmail(), true));
        Started s = start("?mode=signup&agree=1");
        MvcResult wrong = mvc.perform(get("/api/auth/google/callback").param("code", "c7")
                .param("state", "other").cookie(s.flow())).andExpect(status().isFound()).andReturn();
        assertEquals("/login?error=google_failed", location(wrong));
        MvcResult noCookie = mvc.perform(get("/api/auth/google/callback").param("code", "c7")
                .param("state", s.state())).andExpect(status().isFound()).andReturn();
        assertEquals("/login?error=google_failed", location(noCookie));
    }

    @Test
    void 돌아갈_주소는_이_사이트_안만_허용한다() throws Exception {
        stub.byCode.put("c8", profile(uniqueEmail(), true));
        MvcResult r = callback(start("?mode=signup&agree=1&next=//evil.example"), "c8");
        assertEquals("/", location(r));
    }

    @Test
    void 비밀번호가_없는_계정은_이메일을_입력해_탈퇴하고_연결_정보도_지워진다() throws Exception {
        String email = uniqueEmail();
        GoogleProfile p = profile(email, true);
        stub.byCode.put("c9", p);
        Cookie access = callback(start("?mode=signup&agree=1"), "c9").getResponse().getCookie("access_token");

        mvc.perform(post("/api/users/me/withdraw").cookie(access).contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"someone-else@example.com\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/users/me/withdraw").cookie(access).contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"%s\"}".formatted(email))).andExpect(status().isNoContent());
        assertEquals(0, count("select count(*) from users where email = ?", email));
        assertEquals(0, count("select count(*) from user_identities where subject = ?", p.subject()));
    }

    @Test
    void 비밀번호가_없는_계정은_비밀번호_로그인이_안_된다() throws Exception {
        String email = uniqueEmail();
        stub.byCode.put("c10", profile(email, true));
        callback(start("?mode=signup&agree=1"), "c10");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 닉네임은_Google_이름에서_2에서_20자로_만든다() {
        assertEquals("가나", SocialLoginService.nickname("가나", "a@b.com"));
        assertEquals("abcdef", SocialLoginService.nickname("", "abcdef@b.com"));
        assertEquals("모험가", SocialLoginService.nickname("a", "x@b.com"));
        assertEquals(20, SocialLoginService.nickname("가".repeat(30), "a@b.com").length());
    }

    private void register(String email) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"기존계정","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
    }
}
