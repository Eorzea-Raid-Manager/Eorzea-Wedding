package com.eorzeawedding.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountFlowTest {

    private static final String PASSWORD = "password-1234";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;

    private record Account(String email, Cookie cookie) {
    }

    private Account newUser(String nickname) throws Exception {
        String email = "acc-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"%s","agreedToTerms":true}
                        """.formatted(email, PASSWORD, nickname))).andExpect(status().isCreated());
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        return new Account(email, r.getResponse().getCookie("access_token"));
    }

    private long createWedding(Cookie c) throws Exception {
        MvcResult r = mvc.perform(post("/api/weddings").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"탈퇴 테스트\"}")).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private String upload(Cookie c, long weddingId) throws Exception {
        MvcResult r = mvc.perform(multipart("/api/weddings/" + weddingId + "/images")
                .file(new MockMultipartFile("file", "a.png", "image/png", PNG)).cookie(c))
                .andExpect(status().isCreated()).andReturn();
        return JsonPath.read(r.getResponse().getContentAsString(), "$.url");
    }

    private void join(Cookie owner, long weddingId, Cookie guest) throws Exception {
        MvcResult r = mvc.perform(post("/api/weddings/" + weddingId + "/invites").cookie(owner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"partner\",\"permission\":\"write\"}"))
                .andExpect(status().isCreated()).andReturn();
        String token = JsonPath.read(r.getResponse().getContentAsString(), "$.token");
        mvc.perform(post("/api/invites/" + token + "/accept").cookie(guest)).andExpect(status().isOk());
    }

    private long userIdOf(Cookie c, long weddingId) throws Exception {
        MvcResult r = mvc.perform(get("/api/weddings/" + weddingId + "/members").cookie(c)).andReturn();
        List<Integer> ids = JsonPath.read(r.getResponse().getContentAsString(), "$[?(@.me == true)].userId");
        return ids.get(0);
    }

    private MvcResult withdraw(Cookie c, String password) throws Exception {
        return mvc.perform(post("/api/users/me/withdraw").cookie(c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"%s\"}".formatted(password))).andReturn();
    }

    private int count(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    @Test
    void 탈퇴하면_계정과_웨딩과_사진이_지워지고_다시_로그인할_수_없다() throws Exception {
        Account me = newUser("떠나는사람");
        long wedding = createWedding(me.cookie());
        String imageUrl = upload(me.cookie(), wedding);
        mvc.perform(get(imageUrl)).andExpect(status().isOk());

        MvcResult res = withdraw(me.cookie(), PASSWORD);
        assertEquals(204, res.getResponse().getStatus());
        List<String> cookies = res.getResponse().getHeaders("Set-Cookie");
        assertEquals(2, cookies.size());
        assertTrue(cookies.stream().allMatch(c -> c.contains("Max-Age=0")), "로그인 쿠키를 지워야 한다");

        assertEquals(0, count("select count(*) from users where email = ?", me.email()));
        assertEquals(0, count("select count(*) from weddings where id = ?", wedding));
        assertEquals(0, count("select count(*) from invitation_images where wedding_id = ?", wedding));
        mvc.perform(get(imageUrl)).andExpect(status().isNotFound());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(me.email(), PASSWORD))).andExpect(status().isUnauthorized());
    }

    @Test
    void 비밀번호가_틀리면_탈퇴되지_않는다() throws Exception {
        Account me = newUser("남는사람");
        MvcResult res = withdraw(me.cookie(), "wrong-password-0");
        assertEquals(403, res.getResponse().getStatus());
        assertTrue(res.getResponse().getContentAsString().contains("wrong_password"));
        mvc.perform(get("/api/users/me").cookie(me.cookie())).andExpect(status().isOk());
    }

    @Test
    void 비밀번호를_계속_틀리면_잠시_막힌다() throws Exception {
        Account me = newUser("연타");
        for (int i = 0; i < 5; i++) {
            assertEquals(403, withdraw(me.cookie(), "wrong-password-0").getResponse().getStatus());
        }
        // 맞는 비밀번호여도 한도를 넘으면 막힌다.
        assertEquals(429, withdraw(me.cookie(), PASSWORD).getResponse().getStatus());
        mvc.perform(get("/api/users/me").cookie(me.cookie())).andExpect(status().isOk());
    }

    @Test
    void 함께_편집_중인_웨딩이_있으면_먼저_정리해야_탈퇴할_수_있다() throws Exception {
        Account owner = newUser("주인");
        Account partner = newUser("짝꿍");
        long wedding = createWedding(owner.cookie());
        join(owner.cookie(), wedding, partner.cookie());

        MvcResult blocked = withdraw(owner.cookie(), PASSWORD);
        assertEquals(409, blocked.getResponse().getStatus());
        assertTrue(blocked.getResponse().getContentAsString().contains("shared_wedding"));
        assertEquals(1, count("select count(*) from users where email = ?", owner.email()));
        assertEquals(1, count("select count(*) from weddings where id = ?", wedding));

        long partnerId = userIdOf(partner.cookie(), wedding);
        mvc.perform(delete("/api/weddings/" + wedding + "/members/" + partnerId).cookie(owner.cookie()))
                .andExpect(status().isNoContent());
        assertEquals(204, withdraw(owner.cookie(), PASSWORD).getResponse().getStatus());
        assertEquals(0, count("select count(*) from weddings where id = ?", wedding));
    }

    @Test
    void 다른_사람의_웨딩에_참여만_한_사람이_탈퇴해도_그_웨딩과_사진은_남는다() throws Exception {
        Account owner = newUser("주인");
        Account partner = newUser("짝꿍");
        long wedding = createWedding(owner.cookie());
        join(owner.cookie(), wedding, partner.cookie());
        String imageUrl = upload(partner.cookie(), wedding);

        assertEquals(204, withdraw(partner.cookie(), PASSWORD).getResponse().getStatus());

        assertEquals(0, count("select count(*) from users where email = ?", partner.email()));
        mvc.perform(get("/api/weddings/" + wedding).cookie(owner.cookie())).andExpect(status().isOk());
        mvc.perform(get("/api/weddings/" + wedding + "/members").cookie(owner.cookie()))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(imageUrl)).andExpect(status().isOk());
        assertEquals(1, count("select count(*) from invitation_images where wedding_id = ? and uploader_id is null",
                wedding));
    }

    @Test
    void 로그인하지_않으면_탈퇴_요청은_거절된다() throws Exception {
        mvc.perform(post("/api/users/me/withdraw").contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"%s\"}".formatted(PASSWORD))).andExpect(status().isUnauthorized());
    }

    private Cookie newUserWithWorld(String nickname, String world) throws Exception {
        String email = "acc-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"%s","world":"%s","agreedToTerms":true}
                        """.formatted(email, PASSWORD, nickname, world))).andExpect(status().isCreated());
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    @Test
    void 가입할_때_적은_서버는_내_정보와_멤버_목록에_닉네임_골뱅이_서버로_나온다() throws Exception {
        Cookie c = newUserWithWorld("서늬", "톤베리");
        mvc.perform(get("/api/users/me").cookie(c))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("서늬"))
                .andExpect(jsonPath("$.world").value("톤베리"));
        long wedding = createWedding(c);
        mvc.perform(get("/api/weddings/" + wedding + "/members").cookie(c))
                .andExpect(jsonPath("$[0].nickname").value("서늬@톤베리"));
    }

    @Test
    void 서버를_적지_않으면_닉네임만_나온다() throws Exception {
        Account me = newUser("서버없음");
        mvc.perform(get("/api/users/me").cookie(me.cookie()))
                .andExpect(jsonPath("$.world").doesNotExist());
        long wedding = createWedding(me.cookie());
        mvc.perform(get("/api/weddings/" + wedding + "/members").cookie(me.cookie()))
                .andExpect(jsonPath("$[0].nickname").value("서버없음"));
    }

    @Test
    void 닉네임과_서버를_바꿀_수_있고_서버는_비울_수_있다() throws Exception {
        Cookie c = newUserWithWorld("처음이름", "톤베리");
        mvc.perform(patch("/api/users/me").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"바뀐이름\",\"world\":\"카벙클\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("바뀐이름"))
                .andExpect(jsonPath("$.world").value("카벙클"));
        mvc.perform(patch("/api/users/me").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"바뀐이름\",\"world\":\"  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.world").doesNotExist());
        mvc.perform(patch("/api/users/me").cookie(c).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"a\",\"world\":\"톤베리\"}"))
                .andExpect(status().isBadRequest());
    }
}
