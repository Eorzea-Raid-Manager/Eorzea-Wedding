package com.eorzeawedding.member;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MemberFlowTest {

    private static final String PASSWORD = "password-1234";
    private static final String WEDDING = """
            {"title":"서늬와 짝꿍의 언약식","groomCharacter":"서늬","brideCharacter":"짝꿍","world":"톤베리"}
            """;
    private static final String INVITATION = """
            {"templateId":"classic","themePreset":"champagne","fontChoice":"serif_a","decorationOn":true,
             "title":"우리의 언약식","introduction":"함께해 주세요","content":{"groomName":"서늬","brideName":"짝꿍"}}
            """;

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;

    private Cookie newUser(String nickname) throws Exception {
        String email = "u-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"%s","agreedToTerms":true}
                        """.formatted(email, PASSWORD, nickname))).andExpect(status().isCreated());
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    private long createWedding(Cookie c) throws Exception {
        MvcResult r = mvc.perform(post("/api/weddings").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content(WEDDING)).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private String invite(Cookie owner, long weddingId, String role, String permission) throws Exception {
        MvcResult r = mvc.perform(post("/api/weddings/" + weddingId + "/invites").cookie(owner)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"%s\",\"permission\":\"%s\"}".formatted(role, permission)))
                .andExpect(status().isCreated()).andReturn();
        return JsonPath.read(r.getResponse().getContentAsString(), "$.token");
    }

    private void accept(Cookie user, String token) throws Exception {
        mvc.perform(post("/api/invites/" + token + "/accept").cookie(user)).andExpect(status().isOk());
    }

    private long userIdOf(Cookie c, long weddingId) throws Exception {
        MvcResult r = mvc.perform(get("/api/weddings/" + weddingId + "/members").cookie(c)).andReturn();
        java.util.List<Integer> ids = JsonPath.read(r.getResponse().getContentAsString(), "$[?(@.me == true)].userId");
        return ids.get(0);
    }

    @Test
    void 초대_링크로_들어온_배우자는_청첩장을_편집할_수_있다() throws Exception {
        Cookie owner = newUser("주인");
        Cookie partner = newUser("짝꿍");
        long id = createWedding(owner);
        String token = invite(owner, id, "partner", "write");

        mvc.perform(get("/api/invites/" + token).cookie(partner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.weddingTitle").value("서늬와 짝꿍의 언약식"))
                .andExpect(jsonPath("$.inviterNickname").value("주인"))
                .andExpect(jsonPath("$.alreadyMember").value(false))
                .andExpect(jsonPath("$.weddingId").doesNotExist());
        accept(partner, token);

        mvc.perform(get("/api/weddings").cookie(partner)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].myRole").value("partner"))
                .andExpect(jsonPath("$[0].myPermission").value("write"));
        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(partner)
                .contentType(MediaType.APPLICATION_JSON).content(INVITATION)).andExpect(status().isOk());
        // 삭제와 초대는 만든 사람만 할 수 있다.
        mvc.perform(delete("/api/weddings/" + id).cookie(partner)).andExpect(status().isForbidden());
        mvc.perform(post("/api/weddings/" + id + "/invites").cookie(partner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"helper\",\"permission\":\"read\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/weddings/" + id + "/members").cookie(partner)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void 보기_권한_도우미는_편집할_수_없다() throws Exception {
        Cookie owner = newUser("주인");
        Cookie helper = newUser("도우미");
        long id = createWedding(owner);
        accept(helper, invite(owner, id, "helper", "read"));
        mvc.perform(get("/api/weddings/" + id).cookie(helper)).andExpect(status().isOk());
        mvc.perform(put("/api/weddings/" + id + "/invitation").cookie(helper)
                .contentType(MediaType.APPLICATION_JSON).content(INVITATION)).andExpect(status().isForbidden());
    }

    @Test
    void 링크는_한_번만_쓸_수_있다() throws Exception {
        Cookie owner = newUser("주인");
        Cookie first = newUser("첫째");
        Cookie second = newUser("둘째");
        long id = createWedding(owner);
        String token = invite(owner, id, "helper", "read");
        accept(first, token);
        mvc.perform(post("/api/invites/" + token + "/accept").cookie(second)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("invite_invalid"));
        mvc.perform(get("/api/invites/" + token).cookie(second)).andExpect(status().isNotFound());
    }

    @Test
    void 이미_멤버인_사람이_열면_링크를_쓰지_않는다() throws Exception {
        Cookie owner = newUser("주인");
        Cookie other = newUser("다른사람");
        long id = createWedding(owner);
        String token = invite(owner, id, "helper", "read");
        mvc.perform(post("/api/invites/" + token + "/accept").cookie(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.alreadyMember").value(true)).andExpect(jsonPath("$.weddingId").value(id));
        accept(other, token);
    }

    @Test
    void 로그인하지_않으면_링크를_열_수_없다() throws Exception {
        Cookie owner = newUser("주인");
        long id = createWedding(owner);
        String token = invite(owner, id, "helper", "read");
        mvc.perform(get("/api/invites/" + token)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/invites/" + token + "/accept")).andExpect(status().isUnauthorized());
    }

    @Test
    void 만료된_링크와_취소한_링크는_쓸_수_없다() throws Exception {
        Cookie owner = newUser("주인");
        Cookie guest = newUser("손님");
        long id = createWedding(owner);

        String expired = invite(owner, id, "helper", "read");
        jdbc.update("update wedding_invites set expires_at = ? where wedding_id = ?",
                Timestamp.from(Instant.now().minusSeconds(60)), id);
        mvc.perform(post("/api/invites/" + expired + "/accept").cookie(guest)).andExpect(status().isNotFound());
        mvc.perform(get("/api/weddings/" + id + "/invites").cookie(owner)).andExpect(jsonPath("$", hasSize(0)));

        String revoked = invite(owner, id, "helper", "read");
        MvcResult list = mvc.perform(get("/api/weddings/" + id + "/invites").cookie(owner))
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].token").doesNotExist()).andReturn();
        int inviteId = JsonPath.read(list.getResponse().getContentAsString(), "$[0].id");
        mvc.perform(delete("/api/weddings/" + id + "/invites/" + inviteId).cookie(owner))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/invites/" + revoked + "/accept").cookie(guest)).andExpect(status().isNotFound());
    }

    @Test
    void 토큰_원문은_저장하지_않는다() throws Exception {
        Cookie owner = newUser("주인");
        long id = createWedding(owner);
        String token = invite(owner, id, "helper", "read");
        String stored = jdbc.queryForObject("select token_hash from wedding_invites where wedding_id = ?",
                String.class, id);
        assertNotEquals(token, stored);
        assertEquals(64, stored.length());
    }

    @Test
    void 멤버는_다섯_명까지고_쓰지_않은_초대도_자리를_차지한다() throws Exception {
        Cookie owner = newUser("주인");
        long id = createWedding(owner);
        for (int i = 0; i < 4; i++) {
            invite(owner, id, "helper", "read");
        }
        mvc.perform(post("/api/weddings/" + id + "/invites").cookie(owner).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"helper\",\"permission\":\"read\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("member_limit"));
    }

    @Test
    void 역할과_권한은_정해진_값만_받는다() throws Exception {
        Cookie owner = newUser("주인");
        long id = createWedding(owner);
        mvc.perform(post("/api/weddings/" + id + "/invites").cookie(owner).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"owner\",\"permission\":\"read\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/weddings/" + id + "/invites").cookie(owner).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"helper\",\"permission\":\"manage\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void 멤버가_아니면_멤버와_초대를_볼_수_없다() throws Exception {
        Cookie owner = newUser("주인");
        Cookie stranger = newUser("낯선사람");
        long id = createWedding(owner);
        mvc.perform(get("/api/weddings/" + id + "/members").cookie(stranger)).andExpect(status().isNotFound());
        mvc.perform(get("/api/weddings/" + id + "/invites").cookie(stranger)).andExpect(status().isNotFound());
        mvc.perform(post("/api/weddings/" + id + "/invites").cookie(stranger).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"helper\",\"permission\":\"read\"}")).andExpect(status().isNotFound());
    }

    @Test
    void 권한을_바꾸고_내보내고_스스로_나갈_수_있다() throws Exception {
        Cookie owner = newUser("주인");
        Cookie partner = newUser("짝꿍");
        Cookie helper = newUser("도우미");
        long id = createWedding(owner);
        accept(partner, invite(owner, id, "partner", "write"));
        accept(helper, invite(owner, id, "helper", "read"));
        long ownerId = userIdOf(owner, id);
        long partnerId = userIdOf(partner, id);
        long helperId = userIdOf(helper, id);

        // 권한 변경
        mvc.perform(patch("/api/weddings/" + id + "/members/" + helperId).cookie(owner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"permission\":\"write\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.permission").value("write"));
        mvc.perform(patch("/api/weddings/" + id + "/members/" + ownerId).cookie(owner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"permission\":\"read\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("owner_fixed"));
        mvc.perform(patch("/api/weddings/" + id + "/members/" + helperId).cookie(partner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"permission\":\"read\"}"))
                .andExpect(status().isForbidden());

        // 편집 권한이 있어도 다른 사람을 내보낼 수는 없다.
        mvc.perform(delete("/api/weddings/" + id + "/members/" + helperId).cookie(partner))
                .andExpect(status().isForbidden());
        // 만든 사람은 내보낼 수도, 나갈 수도 없다.
        mvc.perform(delete("/api/weddings/" + id + "/members/" + ownerId).cookie(partner))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/weddings/" + id + "/members/" + ownerId).cookie(owner))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("owner_fixed"));

        // 스스로 나가기
        mvc.perform(delete("/api/weddings/" + id + "/members/" + partnerId).cookie(partner))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/weddings/" + id).cookie(partner)).andExpect(status().isNotFound());

        // 내보내기
        mvc.perform(delete("/api/weddings/" + id + "/members/" + helperId).cookie(owner))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/weddings/" + id).cookie(helper)).andExpect(status().isNotFound());
        mvc.perform(get("/api/weddings/" + id + "/members").cookie(owner)).andExpect(jsonPath("$", hasSize(1)));
    }
}
