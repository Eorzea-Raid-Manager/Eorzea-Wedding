package com.eorzeawedding.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowTest {

    private static final String PASSWORD = "password-1234";

    @Autowired
    MockMvc mockMvc;
    @Autowired
    JdbcTemplate jdbc;

    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    private void register(String email) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s","nickname":"서늬","agreedToTerms":true}
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isCreated());
    }

    private MvcResult login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andReturn();
    }

    @Test
    void 회원가입_후_로그인하면_쿠키가_내려오고_내_정보를_조회할_수_있다() throws Exception {
        String email = uniqueEmail();
        register(email);

        MvcResult result = login(email, PASSWORD);
        assertEquals(200, result.getResponse().getStatus());

        Cookie access = result.getResponse().getCookie("access_token");
        Cookie refresh = result.getResponse().getCookie("refresh_token");
        assertNotNull(access);
        assertNotNull(refresh);
        assertTrue(access.isHttpOnly());
        assertTrue(refresh.isHttpOnly());
        assertEquals("/api/auth", refresh.getPath());

        mockMvc.perform(get("/api/users/me").cookie(access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.nickname").value("서늬"));
    }

    @Test
    void 로그인하지_않으면_내_정보를_볼_수_없다() throws Exception {
        mockMvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void 같은_이메일로_두_번_가입하면_409이고_대소문자는_구분하지_않는다() throws Exception {
        String email = uniqueEmail();
        register(email);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s","nickname":"다른이름","agreedToTerms":true}
                                """.formatted(email.toUpperCase(), PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("email_taken"));
    }

    @Test
    void 비밀번호가_틀리면_401이고_쿠키가_없다() throws Exception {
        String email = uniqueEmail();
        register(email);
        MvcResult result = login(email, "wrong-password");
        assertEquals(401, result.getResponse().getStatus());
        assertEquals(null, result.getResponse().getCookie("access_token"));
    }

    @Test
    void 가입_입력값이_잘못되면_400이다() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"not-an-email","password":"short","nickname":"a","agreedToTerms":true}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_request"));
    }

    @Test
    void 약관에_동의하지_않으면_가입할_수_없다() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s","nickname":"서늬"}
                                """.formatted(uniqueEmail(), PASSWORD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messages[0]").value("이용약관과 개인정보 처리방침에 동의해 주세요."));
    }

    @Test
    void 가입하면_동의한_시각과_약관_판이_기록된다() throws Exception {
        String email = uniqueEmail();
        register(email);
        String version = jdbc.queryForObject("select terms_version from users where email = ?", String.class, email);
        Integer agreed = jdbc.queryForObject(
                "select count(*) from users where email = ? and terms_agreed_at is not null", Integer.class, email);
        assertEquals(AuthService.TERMS_VERSION, version);
        assertEquals(1, agreed);
    }

    @Test
    void 갱신하면_새_쿠키가_내려오고_이전_갱신_토큰은_다시_쓸_수_없다() throws Exception {
        String email = uniqueEmail();
        register(email);
        Cookie firstRefresh = login(email, PASSWORD).getResponse().getCookie("refresh_token");
        assertNotNull(firstRefresh);

        MvcResult refreshed = mockMvc.perform(post("/api/auth/refresh").cookie(firstRefresh))
                .andExpect(status().isOk())
                .andReturn();
        Cookie secondRefresh = refreshed.getResponse().getCookie("refresh_token");
        assertNotNull(secondRefresh);
        assertNotNull(refreshed.getResponse().getCookie("access_token"));

        // 이미 쓴 토큰을 다시 보내면 거절하고, 탈취를 의심해 새 토큰까지 폐기한다.
        mockMvc.perform(post("/api/auth/refresh").cookie(firstRefresh))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/refresh").cookie(secondRefresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 로그아웃하면_갱신_토큰이_폐기되고_쿠키가_지워진다() throws Exception {
        String email = uniqueEmail();
        register(email);
        Cookie refresh = login(email, PASSWORD).getResponse().getCookie("refresh_token");
        assertNotNull(refresh);

        MvcResult logout = mockMvc.perform(post("/api/auth/logout").cookie(refresh))
                .andExpect(status().isNoContent())
                .andReturn();
        assertTrue(logout.getResponse().getHeaders(HttpHeaders.SET_COOKIE).stream()
                .anyMatch(h -> h.startsWith("refresh_token=") && h.contains("Max-Age=0")));

        mockMvc.perform(post("/api/auth/refresh").cookie(refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 만료되거나_잘못된_액세스_쿠키는_거절하지만_인증_API는_계속_쓸_수_있다() throws Exception {
        mockMvc.perform(get("/api/users/me").cookie(new Cookie("access_token", "garbage")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/logout").cookie(new Cookie("access_token", "garbage")))
                .andExpect(status().isNoContent());
    }
}
