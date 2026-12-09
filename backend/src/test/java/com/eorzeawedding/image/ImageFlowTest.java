package com.eorzeawedding.image;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ImageFlowTest {

    private static final String PASSWORD = "password-1234";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    @Autowired
    MockMvc mvc;

    private Cookie newUser() throws Exception {
        String email = "img-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"테스터","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    private long createWedding(Cookie c) throws Exception {
        MvcResult r = mvc.perform(post("/api/weddings").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"사진 테스트\"}")).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private MvcResult upload(Cookie c, long weddingId, byte[] data, String name) throws Exception {
        return mvc.perform(multipart("/api/weddings/" + weddingId + "/images")
                .file(new MockMultipartFile("file", name, "image/png", data)).cookie(c)).andReturn();
    }

    private static String invitationWith(String url) {
        return """
                {"templateId":"classic","themePreset":"champagne","fontChoice":"serif_a","decorationOn":true,
                 "title":"사진","content":{"coverImage":"%s","photos":["%s"]}}
                """.formatted(url, url);
    }

    @Test
    void 사진을_올리면_하객이_로그인없이_볼_수_있다() throws Exception {
        Cookie c = newUser();
        long id = createWedding(c);
        MvcResult up = upload(c, id, PNG, "a.png");
        org.junit.jupiter.api.Assertions.assertEquals(201, up.getResponse().getStatus());
        String url = JsonPath.read(up.getResponse().getContentAsString(), "$.url");

        mvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(PNG));
        // 만료된 쿠키가 있어도 사진은 보인다.
        mvc.perform(get(url).cookie(new Cookie("access_token", "stale"))).andExpect(status().isOk());
    }

    @Test
    void 사진이_아닌_파일은_거절한다() throws Exception {
        Cookie c = newUser();
        long id = createWedding(c);
        MvcResult r = upload(c, id, "<svg onload=alert(1)>".getBytes(), "x.png");
        org.junit.jupiter.api.Assertions.assertEquals(400, r.getResponse().getStatus());
    }

    @Test
    void 로그인하지_않거나_멤버가_아니면_올릴_수_없다() throws Exception {
        Cookie owner = newUser();
        Cookie other = newUser();
        long id = createWedding(owner);
        mvc.perform(multipart("/api/weddings/" + id + "/images")
                .file(new MockMultipartFile("file", "a.png", "image/png", PNG)))
                .andExpect(status().isUnauthorized());
        org.junit.jupiter.api.Assertions.assertEquals(404, upload(other, id, PNG, "a.png").getResponse().getStatus());
    }

    @Test
    void 청첩장에는_이_웨딩에_올린_사진만_넣을_수_있다() throws Exception {
        Cookie a = newUser();
        Cookie b = newUser();
        long idA = createWedding(a);
        long idB = createWedding(b);
        String mine = JsonPath.read(upload(a, idA, PNG, "a.png").getResponse().getContentAsString(), "$.url");
        String others = JsonPath.read(upload(b, idB, PNG, "b.png").getResponse().getContentAsString(), "$.url");

        mvc.perform(put("/api/weddings/" + idA + "/invitation").cookie(a)
                .contentType(MediaType.APPLICATION_JSON).content(invitationWith(mine)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.coverImage").value(mine));
        mvc.perform(put("/api/weddings/" + idA + "/invitation").cookie(a)
                .contentType(MediaType.APPLICATION_JSON).content(invitationWith(others)))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/weddings/" + idA + "/invitation").cookie(a)
                .contentType(MediaType.APPLICATION_JSON).content(invitationWith("https://evil.example/x.png")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 사진을_지우면_더_이상_보이지_않는다() throws Exception {
        Cookie c = newUser();
        long id = createWedding(c);
        String url = JsonPath.read(upload(c, id, PNG, "a.png").getResponse().getContentAsString(), "$.url");
        String key = url.substring(url.lastIndexOf('/') + 1);

        mvc.perform(delete("/api/weddings/" + id + "/images/" + key).cookie(c)).andExpect(status().isNoContent());
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @Test
    void 저장하면_청첩장에_쓰지_않는_사진은_정리된다() throws Exception {
        Cookie c = newUser();
        long id = createWedding(c);
        String kept = JsonPath.read(upload(c, id, PNG, "a.png").getResponse().getContentAsString(), "$.url");
        String unused = JsonPath.read(upload(c, id, PNG, "b.png").getResponse().getContentAsString(), "$.url");

        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content(invitationWith(kept)))
                .andExpect(status().isOk());
        mvc.perform(get(kept)).andExpect(status().isOk());
        mvc.perform(get(unused)).andExpect(status().isNotFound());
    }

    @Test
    void 사진의_보이는_부분을_저장하고_범위를_벗어나면_거절한다() throws Exception {
        Cookie c = newUser();
        long id = createWedding(c);
        String url = JsonPath.read(upload(c, id, PNG, "a.png").getResponse().getContentAsString(), "$.url");
        String body = """
                {"templateId":"classic","themePreset":"champagne","fontChoice":"serif_a","decorationOn":true,
                 "title":"위치","content":{"coverImage":"%s","focus":{"%s":{"x":%d,"y":%d,"zoom":%d}}}}
                """;
        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content(body.formatted(url, url, 30, 70, 200)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.focus['" + url + "'].x").value(30))
                .andExpect(jsonPath("$.content.focus['" + url + "'].y").value(70))
                .andExpect(jsonPath("$.content.focus['" + url + "'].zoom").value(200));
        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content(body.formatted(url, url, 130, 70, 100)))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content(body.formatted(url, url, 30, 70, 400)))
                .andExpect(status().isBadRequest());
    }
}
