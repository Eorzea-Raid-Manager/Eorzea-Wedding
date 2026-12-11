package com.eorzeawedding.sheet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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

/** 언약시트 대표 사진: 이름표 확인, 3장 제한, 형식 검사, 공개 전에는 글쓴이만 보기, 글 삭제 시 기록 삭제. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.admin.emails=sheet-photo-admin@example.com")
class SheetPhotoTest {

    private static final String PASSWORD = "password-1234";
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 4, 0, 0,
            (byte) 0xFF, (byte) 0xD9};

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;

    private Cookie person() throws Exception {
        return person("sheet-photo-" + UUID.randomUUID() + "@example.com");
    }

    private Cookie person(String email) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"사진","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
        jdbc.update("update users set email_verified_at = now() where email = ?", email);
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    private long createSheet(Cookie owner) throws Exception {
        MvcResult c = mvc.perform(post("/api/sheets").cookie(owner).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"content":{"world":"moogle","times":["weekend"],"styles":["housing"],"voice":"yes",
                                    "relation":"close_friend","slots":"1","keywords":"사진"},
                         "characterName":"사진주인","kakaoUrl":"https://open.kakao.com/o/pPhHoOtT1","adultConfirmed":true}
                        """)).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(c.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private MockMultipartFile file(byte[] data) {
        return new MockMultipartFile("file", "a.jpg", "image/jpeg", data);
    }

    @Test
    void uploadRulesAndVisibility() throws Exception {
        Cookie owner = person();
        Cookie viewer = person();
        long id = createSheet(owner);

        // 이름표 확인이 없으면 거절
        mvc.perform(multipart("/api/sheets/" + id + "/photos").file(file(JPEG)).cookie(owner)
                .param("noNameplate", "false")).andExpect(status().isBadRequest());
        // 사진이 아닌 파일은 거절
        mvc.perform(multipart("/api/sheets/" + id + "/photos").file(file("not an image".getBytes())).cookie(owner)
                .param("noNameplate", "true")).andExpect(status().isBadRequest());
        // 3장까지
        long firstPhoto = 0;
        for (int i = 0; i < 3; i++) {
            MvcResult r = mvc.perform(multipart("/api/sheets/" + id + "/photos").file(file(JPEG)).cookie(owner)
                    .param("noNameplate", "true")).andExpect(status().isCreated()).andReturn();
            if (i == 0) {
                firstPhoto = ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.photos[0]")).longValue();
            }
        }
        mvc.perform(multipart("/api/sheets/" + id + "/photos").file(file(JPEG)).cookie(owner)
                .param("noNameplate", "true")).andExpect(status().isBadRequest());
        // 남의 글에는 올릴 수 없다
        mvc.perform(multipart("/api/sheets/" + id + "/photos").file(file(JPEG)).cookie(viewer)
                .param("noNameplate", "true")).andExpect(status().isNotFound());

        // 올리기 전에는 글쓴이만 본다
        mvc.perform(get("/api/sheets/" + id + "/photos/" + firstPhoto).cookie(owner)).andExpect(status().isOk());
        mvc.perform(get("/api/sheets/" + id + "/photos/" + firstPhoto).cookie(viewer)).andExpect(status().isNotFound());
        mvc.perform(post("/api/sheets/" + id + "/publish").cookie(owner)).andExpect(status().isOk());
        mvc.perform(get("/api/sheets/" + id + "/photos/" + firstPhoto).cookie(viewer)).andExpect(status().isOk());
        // 로그인하지 않으면 볼 수 없다
        mvc.perform(get("/api/sheets/" + id + "/photos/" + firstPhoto)).andExpect(status().isUnauthorized());

        // 상세 응답에 사진 번호가 들어 있다
        mvc.perform(get("/api/sheets/" + id).cookie(viewer)).andExpect(status().isOk())
                .andExpect(jsonPath("$.photos.length()").value(3));

        // 보여 줄 위치: 기본은 가운데, 글쓴이만 바꿀 수 있고 범위를 벗어나면 거절
        mvc.perform(get("/api/sheets/" + id).cookie(viewer)).andExpect(status().isOk())
                .andExpect(jsonPath("$.photoFocus['" + firstPhoto + "'].x").value(50))
                .andExpect(jsonPath("$.photoFocus['" + firstPhoto + "'].zoom").value(100));
        String focusUrl = "/api/sheets/" + id + "/photos/" + firstPhoto + "/focus";
        mvc.perform(put(focusUrl).cookie(owner).contentType(MediaType.APPLICATION_JSON)
                .content("{\"x\":20,\"y\":70,\"zoom\":150}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.focus['" + firstPhoto + "'].y").value(70));
        mvc.perform(get("/api/sheets/" + id).cookie(viewer)).andExpect(status().isOk())
                .andExpect(jsonPath("$.photoFocus['" + firstPhoto + "'].x").value(20))
                .andExpect(jsonPath("$.photoFocus['" + firstPhoto + "'].zoom").value(150));
        mvc.perform(put(focusUrl).cookie(owner).contentType(MediaType.APPLICATION_JSON)
                .content("{\"x\":120,\"y\":70,\"zoom\":150}")).andExpect(status().isBadRequest());
        mvc.perform(put(focusUrl).cookie(owner).contentType(MediaType.APPLICATION_JSON)
                .content("{\"x\":20,\"y\":70,\"zoom\":400}")).andExpect(status().isBadRequest());
        mvc.perform(put(focusUrl).cookie(viewer).contentType(MediaType.APPLICATION_JSON)
                .content("{\"x\":1,\"y\":1,\"zoom\":100}")).andExpect(status().isNotFound());

        // 지우기
        mvc.perform(delete("/api/sheets/" + id + "/photos/" + firstPhoto).cookie(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.photos.length()").value(2));

        // 글을 지우면 사진 기록도 사라진다
        mvc.perform(delete("/api/sheets/" + id).cookie(owner)).andExpect(status().is2xxSuccessful());
        assertEquals(0, jdbc.queryForObject("select count(*) from sheet_photos where sheet_id = ?", Integer.class, id));
    }

    @Test
    void adminCanSeePhotosOfHiddenSheetWhileReviewingReports() throws Exception {
        Cookie owner = person();
        Cookie viewer = person();
        Cookie admin = person("sheet-photo-admin@example.com");
        long id = createSheet(owner);
        MvcResult up = mvc.perform(multipart("/api/sheets/" + id + "/photos").file(file(JPEG)).cookie(owner)
                .param("noNameplate", "true")).andExpect(status().isCreated()).andReturn();
        long photo = ((Number) JsonPath.read(up.getResponse().getContentAsString(), "$.photos[0]")).longValue();
        mvc.perform(post("/api/sheets/" + id + "/publish").cookie(owner)).andExpect(status().isOk());
        mvc.perform(post("/api/sheets/" + id + "/report").cookie(viewer).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"other\",\"detail\":\"사진 확인\"}")).andExpect(status().isCreated());

        // 신고 목록에 사진 번호가 들어 있다
        String reports = mvc.perform(get("/api/admin/sheet-reports").cookie(admin)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertEquals(photo, ((Number) ((java.util.List<?>) JsonPath.read(reports,
                "$[?(@.sheetId==" + id + ")].photos[0]")).get(0)).longValue());

        // 숨긴 뒤에는 일반 회원에게 사진이 보이지 않고, 운영자만 계속 볼 수 있다
        mvc.perform(put("/api/admin/sheets/" + id + "/hidden").cookie(admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"hidden\":true}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/sheets/" + id + "/photos/" + photo).cookie(viewer)).andExpect(status().isNotFound());
        mvc.perform(get("/api/sheets/" + id + "/photos/" + photo).cookie(admin)).andExpect(status().isOk());
    }
}
