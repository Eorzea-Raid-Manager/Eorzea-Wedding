package com.eorzeawedding.wedding;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WeddingFlowTest {

    private static final String PASSWORD = "password-1234";
    private static final String WEDDING = """
            {"title":"서늬와 짝꿍의 언약식","groomCharacter":"서늬","brideCharacter":"짝꿍","world":"톤베리","ceremonyLocation":"리무사 로민사"}
            """;

    @Autowired
    MockMvc mvc;

    private Cookie newUser() throws Exception {
        String email = "u-" + UUID.randomUUID() + "@example.com";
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
                .content(WEDDING)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.myRole").value("owner")).andReturn();
        return ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private static String invitation(String slugLine) {
        return """
                {"templateId":"classic","themePreset":"champagne","fontChoice":"serif_a","decorationOn":true,
                 "title":"우리의 언약식","introduction":"함께해 주세요",
                 "content":{"groomName":"서늬","brideName":"짝꿍","world":"톤베리","message":"초대합니다"}%s}
                """.formatted(slugLine);
    }

    @Test
    void 로그인하지_않으면_웨딩을_만들_수_없다() throws Exception {
        mvc.perform(post("/api/weddings").contentType(MediaType.APPLICATION_JSON).content(WEDDING))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 웨딩을_만들고_조회하고_수정한다() throws Exception {
        Cookie c = newUser();
        long id = createWedding(c);
        mvc.perform(get("/api/weddings").cookie(c)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get("/api/weddings/" + id).cookie(c)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("planning"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/weddings/" + id)
                .cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"바뀐 제목\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("바뀐 제목"));
    }

    @Test
    void 남의_웨딩은_없는_것처럼_404() throws Exception {
        Cookie owner = newUser();
        Cookie other = newUser();
        long id = createWedding(owner);
        mvc.perform(get("/api/weddings/" + id).cookie(other)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/weddings/" + id).cookie(other)).andExpect(status().isNotFound());
    }

    @Test
    void 웨딩은_다섯_개까지만_만들_수_있다() throws Exception {
        Cookie c = newUser();
        for (int i = 0; i < 5; i++) {
            createWedding(c);
        }
        mvc.perform(post("/api/weddings").cookie(c).contentType(MediaType.APPLICATION_JSON).content(WEDDING))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("wedding_limit"));
    }

    @Test
    void 청첩장을_저장하고_공개하면_하객이_로그인없이_볼_수_있다() throws Exception {
        Cookie c = newUser();
        long id = createWedding(c);

        MvcResult saved = mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content(invitation("")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.visibility").value("private")).andReturn();
        String slug = JsonPath.read(saved.getResponse().getContentAsString(), "$.slug");

        // 비공개 상태에서는 하객에게 보이지 않는다.
        mvc.perform(get("/api/invitations/" + slug)).andExpect(status().isNotFound());

        mvc.perform(post("/api/weddings/" + id + "/invitation/publish").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"link\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.visibility").value("link"));

        // 만료된 쿠키가 있어도 공개 주소는 막히지 않는다.
        mvc.perform(get("/api/invitations/" + slug).cookie(new Cookie("access_token", "stale")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("우리의 언약식"))
                .andExpect(jsonPath("$.content.groomName").value("서늬"))
                .andExpect(jsonPath("$.id").doesNotExist());

        mvc.perform(post("/api/weddings/" + id + "/invitation/unpublish").cookie(c))
                .andExpect(status().isOk());
        mvc.perform(get("/api/invitations/" + slug)).andExpect(status().isNotFound());
    }

    @Test
    void 허용하지_않는_템플릿은_거절한다() throws Exception {
        Cookie c = newUser();
        long id = createWedding(c);
        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c)
                .contentType(MediaType.APPLICATION_JSON)
                .content(invitation("").replace("classic", "hacked")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 이미_쓰는_주소는_거절하고_공개_중에는_주소를_바꿀_수_없다() throws Exception {
        Cookie a = newUser();
        Cookie b = newUser();
        String slug = "my-" + UUID.randomUUID().toString().substring(0, 8);
        long idA = createWedding(a);
        long idB = createWedding(b);
        mvc.perform(put("/api/weddings/" + idA + "/invitation").cookie(a)
                .contentType(MediaType.APPLICATION_JSON).content(invitation(",\"slug\":\"" + slug + "\"")))
                .andExpect(status().isOk());
        mvc.perform(put("/api/weddings/" + idB + "/invitation").cookie(b)
                .contentType(MediaType.APPLICATION_JSON).content(invitation(",\"slug\":\"" + slug + "\"")))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/weddings/" + idA + "/invitation/publish").cookie(a)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"public\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/api/weddings/" + idA + "/invitation").cookie(a)
                .contentType(MediaType.APPLICATION_JSON).content(invitation(",\"slug\":\"other-" + slug + "\"")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("slug_locked"));
    }
}
