package com.eorzeawedding.sheet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eorzeawedding.user.AccountService;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 언약시트: 익명 목록, 검색, 지원·수락 뒤 공개, 신고와 운영자 숨김, 탈퇴 시 삭제. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.admin.emails=sheet-admin@example.com")
class SheetTest {

    private static final String PASSWORD = "password-1234";
    private static final String KAKAO = "https://open.kakao.com/o/gAbCdEf1";

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    AccountService accounts;

    private record Person(String email, Cookie cookie, long id) {
    }

    private Person person(String email) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"시트","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
        jdbc.update("update users set email_verified_at = now() where email = ?", email);
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        long id = jdbc.queryForObject("select id from users where email = ?", Long.class, email);
        return new Person(email, r.getResponse().getCookie("access_token"), id);
    }

    private Person person() throws Exception {
        return person("sheet-" + UUID.randomUUID() + "@example.com");
    }

    private static String body(String world, String name, String kakao, boolean adult) {
        return """
                {"content":{"world":"%s","times":["weekend"],"styles":["housing"],"voice":"yes",
                            "relation":"close_friend","slots":"1","keywords":"차분, 성실"},
                 "characterName":"%s","kakaoUrl":"%s","adultConfirmed":%s}
                """.formatted(world, name, kakao, adult);
    }

    private long createPublished(Person owner, String world, String name) throws Exception {
        MvcResult c = mvc.perform(post("/api/sheets").cookie(owner.cookie()).contentType(MediaType.APPLICATION_JSON)
                .content(body(world, name, KAKAO, true))).andExpect(status().isCreated()).andReturn();
        long id = ((Number) JsonPath.read(c.getResponse().getContentAsString(), "$.id")).longValue();
        mvc.perform(post("/api/sheets/" + id + "/publish").cookie(owner.cookie())).andExpect(status().isOk());
        return id;
    }

    @Test
    void 로그인하지_않으면_볼_수_없고_항목_정의는_받을_수_있다() throws Exception {
        mvc.perform(get("/api/sheets")).andExpect(status().isUnauthorized());
        Person p = person();
        mvc.perform(get("/api/sheets/schema").cookie(p.cookie())).andExpect(status().isOk())
                .andExpect(jsonPath("$.sections.length()").value(8))
                .andExpect(jsonPath("$.fields[?(@.key=='world')].required").value(true))
                .andExpect(jsonPath("$.fields[?(@.key=='gender')].section").value(1))
                .andExpect(jsonPath("$.fields[?(@.key=='pairing')].section").value(1));
    }

    @Test
    void 필수_항목이_비어_있으면_올릴_수_없고_채우면_올라가며_목록에는_캐릭터명과_링크가_없다() throws Exception {
        Person owner = person();
        MvcResult c = mvc.perform(post("/api/sheets").cookie(owner.cookie()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":{\"world\":\"tonberry\"}}")).andExpect(status().isCreated()).andReturn();
        long draft = ((Number) JsonPath.read(c.getResponse().getContentAsString(), "$.id")).longValue();
        mvc.perform(post("/api/sheets/" + draft + "/publish").cookie(owner.cookie())).andExpect(status().isBadRequest());

        mvc.perform(put("/api/sheets/" + draft).cookie(owner.cookie()).contentType(MediaType.APPLICATION_JSON)
                .content(body("tonberry", "비밀캐릭터", KAKAO, true))).andExpect(status().isOk());
        mvc.perform(post("/api/sheets/" + draft + "/publish").cookie(owner.cookie())).andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(true));

        Person viewer = person();
        String list = mvc.perform(get("/api/sheets").cookie(viewer.cookie())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(list.contains("\"id\":" + draft));
        assertFalse(list.contains("비밀캐릭터"));
        assertFalse(list.contains("open.kakao.com"));
        String detail = mvc.perform(get("/api/sheets/" + draft).cookie(viewer.cookie())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertFalse(detail.contains("비밀캐릭터"));
        assertFalse(detail.contains("open.kakao.com"));
    }

    @Test
    void 오픈카톡_주소는_open_kakao_com만_받고_모르는_항목과_선택지는_거절한다() throws Exception {
        Person owner = person();
        mvc.perform(post("/api/sheets").cookie(owner.cookie()).contentType(MediaType.APPLICATION_JSON)
                .content(body("tonberry", "이름", "https://evil.example.com/o/abc", true)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/sheets").cookie(owner.cookie()).contentType(MediaType.APPLICATION_JSON)
                .content(body("없는서버", "이름", KAKAO, true))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/sheets").cookie(owner.cookie()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":{\"unknown_field\":\"x\"}}")).andExpect(status().isBadRequest());
    }

    @Test
    void 체크박스_검색은_서버를_기준으로_거른다() throws Exception {
        Person owner = person();
        long a = createPublished(owner, "carbuncle", "검색A");
        Person viewer = person();
        String hit = mvc.perform(get("/api/sheets?world=carbuncle").cookie(viewer.cookie())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(hit.contains("\"id\":" + a));
        String miss = mvc.perform(get("/api/sheets?world=fenrir").cookie(viewer.cookie())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertFalse(miss.contains("\"id\":" + a));
    }

    @Test
    void 지원을_수락하면_서로의_캐릭터명이_보이고_컨택중이면_새_지원이_막힌다() throws Exception {
        Person owner = person();
        long sheet = createPublished(owner, "moogle", "모집자캐릭");
        Person applicant = person();
        Person late = person();

        mvc.perform(post("/api/sheets/" + sheet + "/apply").cookie(applicant.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"characterName\":\"지원자캐릭\",\"message\":\"안녕하세요\",\"adultConfirmed\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.myApplication.status").value("pending"));
        mvc.perform(post("/api/sheets/" + sheet + "/apply").cookie(applicant.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"characterName\":\"지원자캐릭\",\"adultConfirmed\":true}"))
                .andExpect(status().isConflict());

        String before = mvc.perform(get("/api/sheets/" + sheet + "/applications").cookie(owner.cookie()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertFalse(before.contains("지원자캐릭"));
        long appId = ((Number) JsonPath.read(before, "$[0].id")).longValue();
        String viewBefore = mvc.perform(get("/api/sheets/" + sheet).cookie(applicant.cookie()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertFalse(viewBefore.contains("open.kakao.com"));

        mvc.perform(post("/api/sheets/" + sheet + "/applications/" + appId + "/accept").cookie(owner.cookie()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.characterName").value("지원자캐릭"));
        mvc.perform(get("/api/sheets/" + sheet).cookie(applicant.cookie())).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("contacting"))
                .andExpect(jsonPath("$.reveal.characterName").value("모집자캐릭"))
                .andExpect(jsonPath("$.reveal.kakaoUrl").value(KAKAO));
        // 수락되지 않은 사람에게는 여전히 보이지 않는다.
        String stranger = mvc.perform(get("/api/sheets/" + sheet).cookie(late.cookie())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertFalse(stranger.contains("open.kakao.com"));
        mvc.perform(post("/api/sheets/" + sheet + "/apply").cookie(late.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"characterName\":\"늦은지원\",\"adultConfirmed\":true}")).andExpect(status().isConflict());
        // 목록의 기본 보기는 지원을 받는 글만 보여 준다.
        String open = mvc.perform(get("/api/sheets").cookie(late.cookie())).andReturn().getResponse().getContentAsString();
        assertFalse(open.contains("\"id\":" + sheet));
        String all = mvc.perform(get("/api/sheets?status=all").cookie(late.cookie())).andReturn().getResponse()
                .getContentAsString();
        assertTrue(all.contains("\"id\":" + sheet));
    }

    @Test
    void 성인_확인이_없거나_내_글에_지원하면_거절한다() throws Exception {
        Person owner = person();
        long sheet = createPublished(owner, "chocobo", "내캐릭");
        Person other = person();
        mvc.perform(post("/api/sheets/" + sheet + "/apply").cookie(other.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"characterName\":\"누군가\",\"adultConfirmed\":false}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/sheets/" + sheet + "/apply").cookie(owner.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"characterName\":\"내캐릭\",\"adultConfirmed\":true}")).andExpect(status().isBadRequest());
    }

    @Test
    void 신고를_받은_글을_운영자가_숨기면_목록에서_사라진다() throws Exception {
        Person owner = person();
        long sheet = createPublished(owner, "fenrir", "신고대상");
        Person reporter = person();
        mvc.perform(post("/api/sheets/" + sheet + "/report").cookie(reporter.cookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"money\",\"detail\":\"금전 요구\"}"))
                .andExpect(status().isCreated());
        // 같은 사람이 다시 신고해도 한 번으로 센다.
        mvc.perform(post("/api/sheets/" + sheet + "/report").cookie(reporter.cookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"money\"}"))
                .andExpect(status().isCreated());
        assertEquals(1, jdbc.queryForObject("select count(*) from sheet_reports where sheet_id = ?", Integer.class, sheet));

        mvc.perform(get("/api/admin/sheet-reports").cookie(reporter.cookie())).andExpect(status().isNotFound());
        Person admin = person("sheet-admin@example.com");
        MvcResult list = mvc.perform(get("/api/admin/sheet-reports").cookie(admin.cookie())).andExpect(status().isOk())
                .andReturn();
        long reportId = ((Number) JsonPath.read(list.getResponse().getContentAsString(), "$[0].id")).longValue();
        mvc.perform(post("/api/admin/sheet-reports/" + reportId + "/action").cookie(admin.cookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"action\":\"hide\"}")).andExpect(status().isNoContent());

        String after = mvc.perform(get("/api/sheets").cookie(reporter.cookie())).andReturn().getResponse()
                .getContentAsString();
        assertFalse(after.contains("\"id\":" + sheet));
        mvc.perform(get("/api/sheets/" + sheet).cookie(reporter.cookie())).andExpect(status().isNotFound());
        mvc.perform(post("/api/sheets/" + sheet + "/publish").cookie(owner.cookie())).andExpect(status().isForbidden());
    }

    @Test
    void 글을_지우거나_탈퇴하면_지원서와_신고도_함께_지워진다() throws Exception {
        Person owner = person();
        long sheet = createPublished(owner, "tonberry", "삭제대상");
        Person applicant = person();
        mvc.perform(post("/api/sheets/" + sheet + "/apply").cookie(applicant.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"characterName\":\"지원\",\"adultConfirmed\":true}")).andExpect(status().isCreated());
        mvc.perform(post("/api/sheets/" + sheet + "/report").cookie(applicant.cookie())
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"other\"}")).andExpect(status().isCreated());

        accounts.deleteAccount(owner.id());
        assertEquals(0, jdbc.queryForObject("select count(*) from sheets where id = ?", Integer.class, sheet));
        assertEquals(0, jdbc.queryForObject("select count(*) from sheet_applications where sheet_id = ?", Integer.class, sheet));
        assertEquals(0, jdbc.queryForObject("select count(*) from sheet_reports where sheet_id = ?", Integer.class, sheet));

        long another = createPublished(person(), "tonberry", "다른글");
        Person second = person();
        mvc.perform(post("/api/sheets/" + another + "/apply").cookie(second.cookie())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"characterName\":\"지원2\",\"adultConfirmed\":true}")).andExpect(status().isCreated());
        accounts.deleteAccount(second.id());
        assertEquals(0, jdbc.queryForObject("select count(*) from sheet_applications where applicant_id = ?", Integer.class, second.id()));

        mvc.perform(delete("/api/sheets/" + another).cookie(owner.cookie())).andExpect(status().isNotFound());
    }
}
