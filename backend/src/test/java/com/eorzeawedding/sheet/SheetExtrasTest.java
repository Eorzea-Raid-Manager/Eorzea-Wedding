package com.eorzeawedding.sheet;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** 언약시트 끌어올리기, 차단, 지원자 일치율 정렬, 저장한 검색. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SheetExtrasTest {

    private static final String PASSWORD = "password-1234";
    private static final String KAKAO = "https://open.kakao.com/o/eXtRa123";

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;

    private Cookie person() throws Exception {
        String email = "sheet-extra-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","nickname":"추가","agreedToTerms":true}
                        """.formatted(email, PASSWORD))).andExpect(status().isCreated());
        jdbc.update("update users set email_verified_at = now() where email = ?", email);
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, PASSWORD))).andReturn();
        return r.getResponse().getCookie("access_token");
    }

    /** 모집글을 만든다. wantWorld 가 있으면 희망 서버로 적는다. */
    private long createSheet(Cookie owner, String world, String wantWorld, boolean publish) throws Exception {
        String want = wantWorld == null ? "" : ",\"want_world\":[\"" + wantWorld + "\"]";
        MvcResult c = mvc.perform(post("/api/sheets").cookie(owner).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"content":{"world":"%s","times":["weekend"],"styles":["housing"],"voice":"yes",
                                    "relation":"close_friend","slots":"1","keywords":"추가"%s},
                         "characterName":"추가캐릭","kakaoUrl":"%s","adultConfirmed":true}
                        """.formatted(world, want, KAKAO))).andExpect(status().isCreated()).andReturn();
        long id = ((Number) JsonPath.read(c.getResponse().getContentAsString(), "$.id")).longValue();
        if (publish) {
            mvc.perform(post("/api/sheets/" + id + "/publish").cookie(owner)).andExpect(status().isOk());
        }
        return id;
    }

    private long apply(Cookie applicant, long sheetId) throws Exception {
        mvc.perform(post("/api/sheets/" + sheetId + "/apply").cookie(applicant).contentType(MediaType.APPLICATION_JSON)
                .content("{\"characterName\":\"지원자\",\"message\":\"\",\"adultConfirmed\":true}"))
                .andExpect(status().isCreated());
        return jdbc.queryForObject("select max(id) from sheet_applications where sheet_id = ?", Long.class, sheetId);
    }

    @Test
    void bumpOncePerDayAndOnlyForPublishedOpenSheets() throws Exception {
        Cookie owner = person();
        Cookie other = person();
        long draft = createSheet(owner, "tonberry", null, false);
        mvc.perform(post("/api/sheets/" + draft + "/bump").cookie(owner)).andExpect(status().isConflict());

        long id = createSheet(owner, "tonberry", null, true);
        mvc.perform(post("/api/sheets/" + id + "/bump").cookie(other)).andExpect(status().isNotFound());
        mvc.perform(post("/api/sheets/" + id + "/bump").cookie(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.nextBumpAt").isNotEmpty());
        mvc.perform(post("/api/sheets/" + id + "/bump").cookie(owner)).andExpect(status().isTooManyRequests());
        // 방금 끌어올렸으니 목록 맨 위에 있다.
        mvc.perform(get("/api/sheets").cookie(other)).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(id));
    }

    @Test
    void blockingHidesSheetsBothWaysAndCanBeUndone() throws Exception {
        Cookie a = person();
        Cookie b = person();
        long sheetA = createSheet(a, "tonberry", null, true);
        long sheetB = createSheet(b, "fenrir", null, true);
        mvc.perform(get("/api/sheets/" + sheetA).cookie(b)).andExpect(status().isOk());

        mvc.perform(post("/api/sheets/" + sheetA + "/block").cookie(b)).andExpect(status().isNoContent());
        mvc.perform(get("/api/sheets/" + sheetA).cookie(b)).andExpect(status().isNotFound());
        mvc.perform(get("/api/sheets/" + sheetB).cookie(a)).andExpect(status().isNotFound());
        mvc.perform(post("/api/sheets/" + sheetB + "/apply").cookie(a).contentType(MediaType.APPLICATION_JSON)
                .content("{\"characterName\":\"지원\",\"message\":\"\",\"adultConfirmed\":true}"))
                .andExpect(status().isNotFound());
        // 내 글에는 영향이 없다.
        mvc.perform(get("/api/sheets/" + sheetA).cookie(a)).andExpect(status().isOk());

        MvcResult blocks = mvc.perform(get("/api/sheets/blocks").cookie(b)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andReturn();
        long blockId = ((Number) JsonPath.read(blocks.getResponse().getContentAsString(), "$[0].id")).longValue();
        mvc.perform(delete("/api/sheets/blocks/" + blockId).cookie(b)).andExpect(status().isNoContent());
        mvc.perform(get("/api/sheets/" + sheetA).cookie(b)).andExpect(status().isOk());
        mvc.perform(get("/api/sheets/" + sheetB).cookie(a)).andExpect(status().isOk());
    }

    @Test
    void blockingAnApplicantDeclinesAndHidesOwnerSheet() throws Exception {
        Cookie owner = person();
        Cookie applicant = person();
        long sheet = createSheet(owner, "tonberry", null, true);
        long appId = apply(applicant, sheet);

        mvc.perform(post("/api/sheets/" + sheet + "/applications/" + appId + "/block").cookie(owner))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/sheets/" + sheet + "/applications").cookie(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("declined"));
        mvc.perform(get("/api/sheets/" + sheet).cookie(applicant)).andExpect(status().isNotFound());
    }

    @Test
    void applicationsCanBeSortedByMatch() throws Exception {
        Cookie owner = person();
        Cookie fits = person();
        Cookie misses = person();
        long sheet = createSheet(owner, "tonberry", "tonberry", true);
        createSheet(fits, "tonberry", null, false);
        createSheet(misses, "fenrir", null, false);
        long first = apply(fits, sheet);
        long second = apply(misses, sheet);

        // 최근 지원순: 나중에 낸 지원이 먼저
        mvc.perform(get("/api/sheets/" + sheet + "/applications").cookie(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(second));
        // 일치율 높은 순
        mvc.perform(get("/api/sheets/" + sheet + "/applications?sort=match").cookie(owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(first))
                .andExpect(jsonPath("$[0].match.percent").value(100))
                .andExpect(jsonPath("$[1].match.percent").value(0));
    }

    @Test
    void savedSearchesAreValidatedAndLimited() throws Exception {
        Cookie me = person();
        mvc.perform(post("/api/sheets/searches").cookie(me).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"조건 없음\",\"query\":\"foo=1\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/sheets/searches").cookie(me).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"없는 서버\",\"query\":\"world=zzz\"}")).andExpect(status().isBadRequest());

        long firstId = 0;
        for (int i = 0; i < SheetService.MAX_SAVED_SEARCHES; i++) {
            MvcResult r = mvc.perform(post("/api/sheets/searches").cookie(me).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"검색" + i + "\",\"query\":\"world=tonberry&times=weekend,late\"}"))
                    .andExpect(status().isCreated()).andReturn();
            if (i == 0) {
                firstId = ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.id")).longValue();
            }
        }
        mvc.perform(post("/api/sheets/searches").cookie(me).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"넘침\",\"query\":\"world=tonberry\"}")).andExpect(status().isConflict());
        mvc.perform(get("/api/sheets/searches").cookie(me)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(SheetService.MAX_SAVED_SEARCHES));
        mvc.perform(delete("/api/sheets/searches/" + firstId).cookie(me)).andExpect(status().isNoContent());
        mvc.perform(get("/api/sheets/searches").cookie(me))
                .andExpect(jsonPath("$.length()").value(SheetService.MAX_SAVED_SEARCHES - 1));
    }
}
