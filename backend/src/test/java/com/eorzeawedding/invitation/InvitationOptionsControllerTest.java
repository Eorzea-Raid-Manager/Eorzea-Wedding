package com.eorzeawedding.invitation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InvitationOptionsControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void 옵션_목록을_돌려준다() throws Exception {
        mockMvc.perform(get("/api/invitation/options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.templates.length()").value(10))
                .andExpect(jsonPath("$.themePresets.length()").value(6))
                .andExpect(jsonPath("$.fontChoices.length()").value(4));
    }

    @Test
    void 허용된_값은_통과한다() throws Exception {
        mockMvc.perform(post("/api/invitation/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"templateId":"classic","themePreset":"rose","fontChoice":"serif_a","decorationOn":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));
    }

    @Test
    void 허용되지_않은_값은_거절한다() throws Exception {
        mockMvc.perform(post("/api/invitation/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"templateId":"classic","themePreset":"#ff00ff","fontChoice":"serif_a","decorationOn":true}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_request"));
    }
}
