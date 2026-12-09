package com.eorzeawedding.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** 테스트마다 다른 접속 주소를 써서 서로의 횟수에 영향을 주지 않게 한다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {"app.throttle.login-per-email=8", "app.throttle.register-per-ip=3"})
class AuthThrottleTest {

    private static final String PASSWORD = "password-1234";

    @Autowired
    MockMvc mvc;

    private static RequestPostProcessor from(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }

    private static String newEmail() {
        return "t-" + UUID.randomUUID() + "@example.com";
    }

    private ResultActions register(String email, String ip) throws Exception {
        return mvc.perform(post("/api/auth/register").with(from(ip)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"테스터","agreedToTerms":true}
                        """.formatted(email, PASSWORD)));
    }

    private ResultActions login(String email, String password, String ip) throws Exception {
        return mvc.perform(post("/api/auth/login").with(from(ip)).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password)));
    }

    @Test
    void 같은_곳에서_다섯_번_틀리면_올바른_비밀번호도_잠시_막힌다() throws Exception {
        String email = newEmail();
        register(email, "10.2.0.9").andExpect(status().isCreated());
        for (int i = 0; i < 5; i++) {
            login(email, "wrong-password", "10.2.0.1").andExpect(status().isUnauthorized());
        }
        login(email, PASSWORD, "10.2.0.1").andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error").value("too_many_attempts"));
        // 다른 곳에서 오는 본인의 로그인은 막지 않는다.
        login(email, PASSWORD, "10.2.0.2").andExpect(status().isOk());
    }

    @Test
    void 로그인에_성공하면_그_곳의_실패_횟수가_초기화된다() throws Exception {
        String email = newEmail();
        register(email, "10.3.0.9").andExpect(status().isCreated());
        for (int i = 0; i < 3; i++) {
            login(email, "wrong-password", "10.3.0.1").andExpect(status().isUnauthorized());
        }
        login(email, PASSWORD, "10.3.0.1").andExpect(status().isOk());
        for (int i = 0; i < 3; i++) {
            login(email, "wrong-password", "10.3.0.1").andExpect(status().isUnauthorized());
        }
    }

    @Test
    void 여러_곳에서_한_계정을_노려도_계정_기준으로_막는다() throws Exception {
        String email = newEmail();
        register(email, "10.4.0.250").andExpect(status().isCreated());
        for (int i = 1; i <= 8; i++) {
            login(email, "wrong-password", "10.4.0." + i).andExpect(status().isUnauthorized());
        }
        login(email, PASSWORD, "10.4.0.100").andExpect(status().isTooManyRequests());
    }

    @Test
    void 가입하지_않은_이메일도_똑같이_센다() throws Exception {
        String email = newEmail();
        for (int i = 0; i < 5; i++) {
            login(email, "wrong-password", "10.5.0.1").andExpect(status().isUnauthorized());
        }
        login(email, "wrong-password", "10.5.0.1").andExpect(status().isTooManyRequests());
    }

    @Test
    void 가입은_같은_곳에서_세_번까지만_받는다() throws Exception {
        for (int i = 0; i < 3; i++) {
            register(newEmail(), "10.6.0.1").andExpect(status().isCreated());
        }
        register(newEmail(), "10.6.0.1").andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error").value("too_many_attempts"));
        register(newEmail(), "10.6.0.2").andExpect(status().isCreated());
    }
}
