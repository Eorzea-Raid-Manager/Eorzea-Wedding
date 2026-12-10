package com.eorzeawedding.gallery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 스크린샷 갤러리: 올리기 규칙, 로그인 필요, 숨김, 신고, 삭제. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GalleryTest {

    private static final String PASSWORD = "password-1234";
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 4, 0, 0,
            (byte) 0xFF, (byte) 0xD9};

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;

    private Cookie person(boolean verified) throws Exception {
        String email = "gallery-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"갤러리닉","agreedToTerms":true}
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

    private MockMultipartFile file(byte[] data) {
        return new MockMultipartFile("file", "a.jpg", "image/jpeg", data);
    }

    @Test
    void uploadRulesVisibilityReportAndDelete() throws Exception {
        Cookie owner = person(true);
        Cookie viewer = person(true);

        // 이름표 확인이 없거나 사진이 아니면 올릴 수 없다. (이메일 인증 차단은 테스트 프로필에서 꺼져 있어 EmailVerificationTest 쪽에서 본다.)
        mvc.perform(multipart("/api/gallery").file(file(JPEG)).cookie(owner).param("noNameplate", "false"))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/gallery").file(file("not an image".getBytes())).cookie(owner)
                .param("noNameplate", "true")).andExpect(status().isBadRequest());

        MvcResult up = mvc.perform(multipart("/api/gallery").file(file(JPEG)).cookie(owner)
                        .param("caption", "예쁜 언약식").param("noNameplate", "true"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nickname").value("갤러리닉"))
                .andExpect(jsonPath("$.mine").value(true)).andReturn();
        long id = ((Number) JsonPath.read(up.getResponse().getContentAsString(), "$.id")).longValue();

        // 로그인한 사람은 보고, 로그인하지 않으면 못 본다.
        mvc.perform(get("/api/gallery").cookie(viewer)).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(id))
                .andExpect(jsonPath("$.items[0].mine").value(false));
        mvc.perform(get("/api/gallery/" + id + "/image").cookie(viewer)).andExpect(status().isOk());
        mvc.perform(get("/api/gallery")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/gallery/" + id + "/image")).andExpect(status().isUnauthorized());

        // 신고: 내 사진은 안 되고, 남의 사진은 한 번만 센다.
        String report = "{\"reason\":\"privacy\",\"detail\":\"\"}";
        mvc.perform(post("/api/gallery/" + id + "/report").cookie(owner).contentType(MediaType.APPLICATION_JSON)
                .content(report)).andExpect(status().isBadRequest());
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/gallery/" + id + "/report").cookie(viewer).contentType(MediaType.APPLICATION_JSON)
                    .content(report)).andExpect(status().isCreated());
        }
        assertEquals(1, jdbc.queryForObject("select count(*) from gallery_reports where post_id = ?", Integer.class, id));

        // 숨기면 다른 사람에게는 보이지 않는다. 올린 사람은 볼 수 있다.
        jdbc.update("update gallery_posts set hidden = true where id = ?", id);
        mvc.perform(get("/api/gallery/" + id + "/image").cookie(viewer)).andExpect(status().isNotFound());
        mvc.perform(get("/api/gallery/" + id + "/image").cookie(owner)).andExpect(status().isOk());
        jdbc.update("update gallery_posts set hidden = false where id = ?", id);

        // 남의 사진은 지울 수 없고, 내 사진을 지우면 신고도 함께 사라진다.
        mvc.perform(delete("/api/gallery/" + id).cookie(viewer)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/gallery/" + id).cookie(owner)).andExpect(status().isNoContent());
        assertEquals(0, jdbc.queryForObject("select count(*) from gallery_posts where id = ?", Integer.class, id));
        assertEquals(0, jdbc.queryForObject("select count(*) from gallery_reports where post_id = ?", Integer.class, id));
    }
}
