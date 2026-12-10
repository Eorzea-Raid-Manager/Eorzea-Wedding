package com.eorzeawedding.gallery;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 이의 제기 뒤 복구: 운영자가 숨긴 사진과 모집글을 목록으로 보고 다시 보이게 한다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.admin.emails=hidden-restore-admin@example.com")
class HiddenRestoreTest {

    private static final String PASSWORD = "password-1234";
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 4, 0, 0,
            (byte) 0xFF, (byte) 0xD9};

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;

    private Cookie person(String email) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"복구","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
        jdbc.update("update users set email_verified_at = now() where email = ?", email);
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    private Cookie person() throws Exception {
        return person("hidden-restore-" + UUID.randomUUID() + "@example.com");
    }

    @Test
    void adminSeesHiddenPhotoAndSheetAndRestoresThem() throws Exception {
        Cookie owner = person();
        Cookie viewer = person();
        Cookie admin = person("hidden-restore-admin@example.com");
        MvcResult up = mvc.perform(multipart("/api/gallery")
                        .file(new MockMultipartFile("file", "a.jpg", "image/jpeg", JPEG)).cookie(owner)
                        .param("noNameplate", "true"))
                .andExpect(status().isCreated()).andReturn();
        long id = ((Number) JsonPath.read(up.getResponse().getContentAsString(), "$.id")).longValue();

        mvc.perform(get("/api/admin/gallery/hidden").cookie(viewer)).andExpect(status().isNotFound());
        mvc.perform(put("/api/admin/gallery/" + id + "/hidden").cookie(viewer).contentType(MediaType.APPLICATION_JSON)
                .content("{\"hidden\":true}")).andExpect(status().isNotFound());

        mvc.perform(put("/api/admin/gallery/" + id + "/hidden").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"hidden\":true}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/gallery/" + id + "/image").cookie(viewer)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/gallery/hidden").cookie(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.postId==" + id + ")]").isNotEmpty());

        mvc.perform(put("/api/admin/gallery/" + id + "/hidden").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"hidden\":false}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/gallery/" + id + "/image").cookie(viewer)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/gallery/hidden").cookie(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.postId==" + id + ")]").isEmpty());

        // 모집글도 같은 방식으로 본다.
        MvcResult c = mvc.perform(post("/api/sheets").cookie(owner).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"content":{"world":"moogle","times":["weekend"],"styles":["housing"],"voice":"yes",
                                    "relation":"close_friend","slots":"1","keywords":"복구"},
                         "characterName":"복구글쓴이","kakaoUrl":"https://open.kakao.com/o/rEsToReHiDdEn1","adultConfirmed":true}
                        """)).andExpect(status().isCreated()).andReturn();
        long sheetId = ((Number) JsonPath.read(c.getResponse().getContentAsString(), "$.id")).longValue();
        mvc.perform(post("/api/sheets/" + sheetId + "/publish").cookie(owner)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/sheets/hidden").cookie(viewer)).andExpect(status().isNotFound());
        mvc.perform(put("/api/admin/sheets/" + sheetId + "/hidden").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"hidden\":true}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/sheets/" + sheetId).cookie(viewer)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/sheets/hidden").cookie(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.sheetId==" + sheetId + ")]").isNotEmpty());
        mvc.perform(put("/api/admin/sheets/" + sheetId + "/hidden").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"hidden\":false}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/sheets/" + sheetId).cookie(viewer)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/sheets/hidden").cookie(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.sheetId==" + sheetId + ")]").isEmpty());
    }
}
