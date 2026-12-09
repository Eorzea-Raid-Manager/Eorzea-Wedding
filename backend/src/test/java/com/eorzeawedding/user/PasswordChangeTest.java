package com.eorzeawedding.user;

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
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 로그인한 상태에서 비밀번호 바꾸기. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PasswordChangeTest {

    private static final String OLD = "password-1234";
    private static final String NEW = "new-password-5678";

    @Autowired
    MockMvc mvc;

    private String signup() throws Exception {
        String email = "pw-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"비번테스트","agreedToTerms":true}
                        """.formatted(email, OLD))).andExpect(status().isCreated());
        return email;
    }

    private MvcResult login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password))).andReturn();
    }

    private static String body(String current, String next) {
        return "{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}".formatted(current, next);
    }

    @Test
    void 현재_비밀번호가_맞으면_바뀌고_이전_비밀번호는_쓸_수_없다() throws Exception {
        String email = signup();
        Cookie access = login(email, OLD).getResponse().getCookie("access_token");

        MvcResult changed = mvc.perform(post("/api/users/me/password").cookie(access)
                .contentType(MediaType.APPLICATION_JSON).content(body(OLD, NEW)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email)).andReturn();
        // 지금 쓰는 기기는 새 로그인으로 이어진다.
        Cookie renewed = changed.getResponse().getCookie("access_token");
        mvc.perform(get("/api/users/me").cookie(renewed)).andExpect(status().isOk());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, OLD)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, NEW)))
                .andExpect(status().isOk());
    }

    @Test
    void 바꾸면_다른_기기의_로그인은_끊긴다() throws Exception {
        String email = signup();
        MvcResult device1 = login(email, OLD);
        MvcResult device2 = login(email, OLD);

        mvc.perform(post("/api/users/me/password").cookie(device1.getResponse().getCookie("access_token"))
                .contentType(MediaType.APPLICATION_JSON).content(body(OLD, NEW))).andExpect(status().isOk());

        mvc.perform(post("/api/auth/refresh").cookie(device2.getResponse().getCookie("refresh_token")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 현재_비밀번호가_틀리거나_같은_비밀번호면_바뀌지_않는다() throws Exception {
        String email = signup();
        Cookie access = login(email, OLD).getResponse().getCookie("access_token");

        mvc.perform(post("/api/users/me/password").cookie(access).contentType(MediaType.APPLICATION_JSON)
                .content(body("틀린-비밀번호-1234", NEW)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("wrong_password"));
        mvc.perform(post("/api/users/me/password").cookie(access).contentType(MediaType.APPLICATION_JSON)
                .content(body(OLD, OLD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("same_password"));
        mvc.perform(post("/api/users/me/password").cookie(access).contentType(MediaType.APPLICATION_JSON)
                .content(body(OLD, "짧음")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, OLD)))
                .andExpect(status().isOk());
    }

    @Test
    void 로그인하지_않으면_바꿀_수_없다() throws Exception {
        mvc.perform(post("/api/users/me/password").contentType(MediaType.APPLICATION_JSON)
                .content(body(OLD, NEW))).andExpect(status().isUnauthorized());
    }
}
