package com.eorzeawedding.guestbook;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
class GuestbookFlowTest {

    private static final String PASSWORD = "password-1234";

    @Autowired
    MockMvc mvc;

    private Cookie newUser() throws Exception {
        String email = "gb-" + UUID.randomUUID() + "@example.com";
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

    private record Published(long weddingId, String slug) {
    }

    private Published publishedInvitation(Cookie c) throws Exception {
        MvcResult w = mvc.perform(post("/api/weddings").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"방명록 테스트\"}")).andExpect(status().isCreated()).andReturn();
        long id = ((Number) JsonPath.read(w.getResponse().getContentAsString(), "$.id")).longValue();
        MvcResult inv = mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"templateId":"classic","themePreset":"champagne","fontChoice":"serif_a",
                         "decorationOn":true,"title":"방명록"}
                        """)).andExpect(status().isOk()).andReturn();
        String slug = JsonPath.read(inv.getResponse().getContentAsString(), "$.slug");
        mvc.perform(post("/api/weddings/" + id + "/invitation/publish").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"link\"}"))
                .andExpect(status().isOk());
        return new Published(id, slug);
    }

    private static String entry(String name, String content) {
        return """
                {"authorName":"%s","world":"톤베리","content":"%s"}
                """.formatted(name, content);
    }

    private void write(String slug, String body, int expected) throws Exception {
        mvc.perform(post("/api/invitations/" + slug + "/guestbook").contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().is(expected));
    }

    @Test
    void 하객은_로그인없이_남기고_누구나_볼_수_있다() throws Exception {
        Cookie c = newUser();
        Published p = publishedInvitation(c);
        // 만료된 쿠키가 있어도 막히지 않는다.
        mvc.perform(post("/api/invitations/" + p.slug() + "/guestbook").cookie(new Cookie("access_token", "stale"))
                .contentType(MediaType.APPLICATION_JSON).content(entry("하객A", "축하해요")))
                .andExpect(status().isCreated());
        write(p.slug(), entry("하객B", "행복하세요"), 201);

        mvc.perform(get("/api/invitations/" + p.slug() + "/guestbook"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].authorName").value("하객B"))
                .andExpect(jsonPath("$[0].id").doesNotExist());
    }

    @Test
    void 숨긴_글은_하객에게_보이지_않고_주인은_다시_보이게_할_수_있다() throws Exception {
        Cookie c = newUser();
        Published p = publishedInvitation(c);
        write(p.slug(), entry("하객A", "문제 있는 글"), 201);
        MvcResult list = mvc.perform(get("/api/weddings/" + p.weddingId() + "/guestbook").cookie(c))
                .andExpect(status().isOk()).andReturn();
        int id = JsonPath.read(list.getResponse().getContentAsString(), "$[0].id");

        mvc.perform(patch("/api/weddings/" + p.weddingId() + "/guestbook/" + id).cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"hidden\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.visibility").value("hidden"));
        mvc.perform(get("/api/invitations/" + p.slug() + "/guestbook"))
                .andExpect(jsonPath("$.length()").value(0));
        // 주인은 숨긴 글도 본다.
        mvc.perform(get("/api/weddings/" + p.weddingId() + "/guestbook").cookie(c))
                .andExpect(jsonPath("$.length()").value(1));

        mvc.perform(patch("/api/weddings/" + p.weddingId() + "/guestbook/" + id).cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"visible\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/invitations/" + p.slug() + "/guestbook"))
                .andExpect(jsonPath("$.length()").value(1));

        mvc.perform(delete("/api/weddings/" + p.weddingId() + "/guestbook/" + id).cookie(c))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/weddings/" + p.weddingId() + "/guestbook").cookie(c))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 비공개이거나_잘못된_글은_거절한다() throws Exception {
        Cookie c = newUser();
        Published p = publishedInvitation(c);
        write(p.slug(), entry("", "내용"), 400);
        write(p.slug(), entry("하객", ""), 400);
        write(p.slug(), entry("하객", "가".repeat(301)), 400);

        mvc.perform(post("/api/weddings/" + p.weddingId() + "/invitation/unpublish").cookie(c))
                .andExpect(status().isOk());
        write(p.slug(), entry("하객", "내용"), 404);
        mvc.perform(get("/api/invitations/" + p.slug() + "/guestbook")).andExpect(status().isNotFound());
    }

    @Test
    void 짧은_시간에_너무_많이_남기면_막는다() throws Exception {
        Cookie c = newUser();
        Published p = publishedInvitation(c);
        for (int i = 0; i < 5; i++) {
            write(p.slug(), entry("하객" + i, "글" + i), 201);
        }
        write(p.slug(), entry("하객6", "글6"), 429);
    }

    @Test
    void 멤버가_아니면_관리할_수_없다() throws Exception {
        Cookie owner = newUser();
        Cookie other = newUser();
        Published p = publishedInvitation(owner);
        write(p.slug(), entry("하객", "내용"), 201);
        MvcResult list = mvc.perform(get("/api/weddings/" + p.weddingId() + "/guestbook").cookie(owner)).andReturn();
        int id = JsonPath.read(list.getResponse().getContentAsString(), "$[0].id");

        mvc.perform(get("/api/weddings/" + p.weddingId() + "/guestbook")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/weddings/" + p.weddingId() + "/guestbook").cookie(other))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/weddings/" + p.weddingId() + "/guestbook/" + id).cookie(other))
                .andExpect(status().isNotFound());
    }
}
