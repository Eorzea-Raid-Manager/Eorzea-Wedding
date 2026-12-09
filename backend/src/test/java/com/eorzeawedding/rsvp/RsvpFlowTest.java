package com.eorzeawedding.rsvp;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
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
class RsvpFlowTest {

    private static final String PASSWORD = "password-1234";

    @Autowired
    MockMvc mvc;

    private Cookie newUser() throws Exception {
        String email = "rsvp-" + UUID.randomUUID() + "@example.com";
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

    /** 웨딩을 만들고 청첩장을 저장한 뒤 공개한다. {weddingId, slug} */
    private record Published(long weddingId, String slug) {
    }

    private Published publishedInvitation(Cookie c) throws Exception {
        MvcResult w = mvc.perform(post("/api/weddings").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"회신 테스트\"}")).andExpect(status().isCreated()).andReturn();
        long id = ((Number) JsonPath.read(w.getResponse().getContentAsString(), "$.id")).longValue();
        MvcResult inv = mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"templateId":"classic","themePreset":"champagne","fontChoice":"serif_a",
                         "decorationOn":true,"title":"회신"}
                        """)).andExpect(status().isOk()).andReturn();
        String slug = JsonPath.read(inv.getResponse().getContentAsString(), "$.slug");
        mvc.perform(post("/api/weddings/" + id + "/invitation/publish").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"link\"}"))
                .andExpect(status().isOk());
        return new Published(id, slug);
    }

    private static String rsvp(String name, String status, int companions, String message) {
        return """
                {"guestName":"%s","world":"톤베리","attendanceStatus":"%s","companionCount":%d,"message":"%s"}
                """.formatted(name, status, companions, message);
    }

    private void send(String slug, String body, int expected) throws Exception {
        mvc.perform(post("/api/invitations/" + slug + "/responses").contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().is(expected));
    }

    @Test
    void 하객은_로그인없이_회신을_보내고_주인은_집계를_본다() throws Exception {
        Cookie c = newUser();
        Published p = publishedInvitation(c);

        // 만료된 쿠키가 있어도 회신은 막히지 않는다.
        mvc.perform(post("/api/invitations/" + p.slug() + "/responses").cookie(new Cookie("access_token", "stale"))
                .contentType(MediaType.APPLICATION_JSON).content(rsvp("하객A", "attending", 2, "축하해요")))
                .andExpect(status().isCreated());
        send(p.slug(), rsvp("하객B", "declined", 3, "못 가요"), 201);
        send(p.slug(), rsvp("하객C", "undecided", 0, ""), 201);

        mvc.perform(get("/api/weddings/" + p.weddingId() + "/responses").cookie(c))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.attending").value(1))
                // 참석한 사람 1명 + 동행 2명. 불참자의 동행은 세지 않는다.
                .andExpect(jsonPath("$.summary.attendingHeadcount").value(3))
                .andExpect(jsonPath("$.summary.declined").value(1))
                .andExpect(jsonPath("$.summary.undecided").value(1))
                .andExpect(jsonPath("$.items.length()").value(3));
    }

    @Test
    void 비공개_청첩장에는_회신을_보낼_수_없다() throws Exception {
        Cookie c = newUser();
        Published p = publishedInvitation(c);
        mvc.perform(post("/api/weddings/" + p.weddingId() + "/invitation/unpublish").cookie(c))
                .andExpect(status().isOk());
        send(p.slug(), rsvp("하객", "attending", 0, ""), 404);
        send("wd-nothing", rsvp("하객", "attending", 0, ""), 404);
    }

    @Test
    void 잘못된_회신은_거절한다() throws Exception {
        Cookie c = newUser();
        Published p = publishedInvitation(c);
        send(p.slug(), rsvp("", "attending", 0, ""), 400);
        send(p.slug(), rsvp("하객", "maybe", 0, ""), 400);
        send(p.slug(), rsvp("하객", "attending", 11, ""), 400);
    }

    @Test
    void 짧은_시간에_너무_많이_보내면_막는다() throws Exception {
        Cookie c = newUser();
        Published p = publishedInvitation(c);
        for (int i = 0; i < 5; i++) {
            send(p.slug(), rsvp("하객" + i, "attending", 0, ""), 201);
        }
        send(p.slug(), rsvp("하객6", "attending", 0, ""), 429);
    }

    @Test
    void 멤버가_아니면_회신을_볼_수_없고_지울_수_없다() throws Exception {
        Cookie owner = newUser();
        Cookie other = newUser();
        Published p = publishedInvitation(owner);
        send(p.slug(), rsvp("하객", "attending", 0, ""), 201);

        mvc.perform(get("/api/weddings/" + p.weddingId() + "/responses")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/weddings/" + p.weddingId() + "/responses").cookie(other))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/weddings/" + p.weddingId() + "/responses.csv").cookie(other))
                .andExpect(status().isNotFound());
    }

    @Test
    void 주인은_회신을_지우고_CSV로_받을_수_있다() throws Exception {
        Cookie c = newUser();
        Published p = publishedInvitation(c);
        send(p.slug(), rsvp("=HYPERLINK", "attending", 1, "안녕, \\\"반가워요\\\""), 201);

        MvcResult csv = mvc.perform(get("/api/weddings/" + p.weddingId() + "/responses.csv").cookie(c))
                .andExpect(status().isOk()).andReturn();
        String text = new String(csv.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertTrue(text.contains("\"'=HYPERLINK\""), "수식으로 읽히지 않도록 작은따옴표를 붙여야 한다: " + text);
        assertTrue(text.contains("참석"));

        MvcResult list = mvc.perform(get("/api/weddings/" + p.weddingId() + "/responses").cookie(c)).andReturn();
        int id = JsonPath.read(list.getResponse().getContentAsString(), "$.items[0].id");
        mvc.perform(delete("/api/weddings/" + p.weddingId() + "/responses/" + id).cookie(c))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/weddings/" + p.weddingId() + "/responses").cookie(c))
                .andExpect(jsonPath("$.items.length()").value(0));
    }
}
