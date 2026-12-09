package com.eorzeawedding.common;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ProfanityFilterTest {

    private final ProfanityFilter filter = new ProfanityFilter(true);

    @Test
    void 띄어쓰기와_기호를_끼워도_걸린다() {
        assertTrue(filter.contains("씨발"));
        assertTrue(filter.contains("씨 발"));
        assertTrue(filter.contains("씨.발"));
        assertTrue(filter.contains("ㅅㅂ"));
        assertTrue(filter.contains("정말 개 새 끼 같네"));
    }

    @Test
    void 영문은_단어_단위로만_찾는다() {
        assertTrue(filter.contains("What the FUCK"));
        assertTrue(filter.contains("you are a bitch!"));
        assertFalse(filter.contains("shiitake mushroom"));
        assertFalse(filter.contains("Scunthorpe"));
    }

    @Test
    void 정상적인_축하_글은_걸리지_않는다() {
        assertFalse(filter.contains("결혼 진심으로 축하해요! 행복하세요"));
        assertFalse(filter.contains("시발점에서 출발해요"));
        assertFalse(filter.contains("곧 닥쳐올 신혼생활이 기대돼요"));
        assertFalse(filter.contains("아니 미안해요"));
        assertFalse(filter.contains(null, "", "  "));
    }

    @Test
    void 끄면_걸리지_않는다() {
        assertFalse(new ProfanityFilter(false).contains("씨발"));
    }

    @Test
    void require_는_400_을_던진다() {
        ApiException e = assertThrows(ApiException.class, () -> filter.require("하객", "씨발"));
        assertTrue(e.code().equals("profanity"));
    }
}
