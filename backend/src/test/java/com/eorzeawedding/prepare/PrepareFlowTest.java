package com.eorzeawedding.prepare;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 결혼 준비 도구: 체크리스트. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PrepareFlowTest {

    private static final String PASSWORD = "password-1234";

    @Autowired
    MockMvc mvc;

    private Cookie newUser() throws Exception {
        String email = "prep-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"준비","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    private long newWedding(Cookie c) throws Exception {
        MvcResult w = mvc.perform(post("/api/weddings").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"준비 테스트\"}")).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(w.getResponse().getContentAsString(), "$.id")).longValue();
    }

    @Test
    void 체크리스트를_추가하고_완료_기한을_바꾸고_지운다() throws Exception {
        Cookie c = newUser();
        long id = newWedding(c);

        MvcResult added = mvc.perform(post("/api/weddings/" + id + "/checklist").cookie(c)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\" 의상 고르기 \",\"dueDate\":\"2027-01-10\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("의상 고르기"))
                .andExpect(jsonPath("$.dueDate").value("2027-01-10"))
                .andExpect(jsonPath("$.done").value(false)).andReturn();
        long itemId = ((Number) JsonPath.read(added.getResponse().getContentAsString(), "$.id")).longValue();

        mvc.perform(patch("/api/weddings/" + id + "/checklist/" + itemId).cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"done\":true,\"clearDueDate\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(true))
                .andExpect(jsonPath("$.dueDate").doesNotExist());

        mvc.perform(patch("/api/weddings/" + id + "/checklist/" + itemId).cookie(c)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"  \"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(delete("/api/weddings/" + id + "/checklist/" + itemId).cookie(c))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/weddings/" + id + "/checklist").cookie(c))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 기본_항목은_여러_번_불러와도_겹치지_않는다() throws Exception {
        Cookie c = newUser();
        long id = newWedding(c);
        int defaults = ChecklistService.DEFAULTS.size();

        mvc.perform(post("/api/weddings/" + id + "/checklist/defaults").cookie(c))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(defaults));
        mvc.perform(post("/api/weddings/" + id + "/checklist/defaults").cookie(c))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(defaults));
    }

    @Test
    void 남의_웨딩의_체크리스트는_보이지_않는다() throws Exception {
        Cookie owner = newUser();
        long id = newWedding(owner);
        Cookie stranger = newUser();

        mvc.perform(get("/api/weddings/" + id + "/checklist").cookie(stranger)).andExpect(status().isNotFound());
        mvc.perform(post("/api/weddings/" + id + "/checklist").cookie(stranger)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"침입\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/weddings/" + id + "/checklist")).andExpect(status().isUnauthorized());
    }
}
