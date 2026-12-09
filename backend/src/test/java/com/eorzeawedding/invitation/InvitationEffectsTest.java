package com.eorzeawedding.invitation;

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

/** 첫 화면 연출과 스크롤 연출의 저장, 기본값, 허용 목록. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InvitationEffectsTest {

    @Autowired
    MockMvc mvc;

    private Cookie user() throws Exception {
        String email = "fx-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"password-1234","nickname":"연출","agreedToTerms":true}
                        """.formatted(email))).andExpect(status().isCreated());
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"password-1234"}
                        """.formatted(email))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    private long wedding(Cookie c) throws Exception {
        MvcResult w = mvc.perform(post("/api/weddings").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"연출 테스트\"}")).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(w.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private String body(String extra) {
        return """
                {"templateId":"classic","themePreset":"champagne","fontChoice":"serif_a",
                 "decorationOn":true,"title":"연출"%s}
                """.formatted(extra);
    }

    @Test
    void 지정하지_않으면_기본_연출이고_지정하면_저장되며_빼고_저장하면_유지된다() throws Exception {
        Cookie c = user();
        long id = wedding(c);
        MvcResult first = mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c)
                        .contentType(MediaType.APPLICATION_JSON).content(body("")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.introStyle").value("veil"))
                .andExpect(jsonPath("$.motionStyle").value("rise"))
                .andReturn();
        String slug = JsonPath.read(first.getResponse().getContentAsString(), "$.slug");

        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content(body(",\"introStyle\":\"letter\",\"motionStyle\":\"unveil\"")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.introStyle").value("letter"))
                .andExpect(jsonPath("$.motionStyle").value("unveil"));

        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content(body("")))
                .andExpect(jsonPath("$.introStyle").value("letter"))
                .andExpect(jsonPath("$.motionStyle").value("unveil"));

        mvc.perform(post("/api/weddings/" + id + "/invitation/publish").cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"visibility\":\"link\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/invitations/" + slug))
                .andExpect(jsonPath("$.introStyle").value("letter"))
                .andExpect(jsonPath("$.motionStyle").value("unveil"));
    }

    @Test
    void 허용_목록에_없는_연출은_저장하지_않는다() throws Exception {
        Cookie c = user();
        long id = wedding(c);
        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content(body(",\"introStyle\":\"fireworks\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_request"));
        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content(body(",\"motionStyle\":\"spin\"")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 배경음악은_기본이_없음이고_저장되며_허용_목록_밖은_거절한다() throws Exception {
        Cookie c = user();
        long id = wedding(c);
        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content(body("")))
                .andExpect(jsonPath("$.musicTrack").value("none"));
        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content(body(",\"musicTrack\":\"piano\"")))
                .andExpect(jsonPath("$.musicTrack").value("piano"));
        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content(body("")))
                .andExpect(jsonPath("$.musicTrack").value("piano"));
        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content(body(",\"musicTrack\":\"../secret\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_request"));
    }

    @Test
    void 옵션_목록에_연출이_포함된다() throws Exception {
        mvc.perform(get("/api/invitation/options"))
                .andExpect(jsonPath("$.introStyles.length()").value(5))
                .andExpect(jsonPath("$.motionStyles.length()").value(5))
                .andExpect(jsonPath("$.musicTracks.length()").value(6));
    }
}
