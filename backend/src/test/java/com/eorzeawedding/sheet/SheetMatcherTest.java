package com.eorzeawedding.sheet;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SheetMatcherTest {

    @Test
    void comparesOnlyConditionsThatWereWritten() {
        Map<String, Object> target = new HashMap<>();
        target.put("want_world", List.of("tonberry", "fenrir"));
        target.put("want_times", List.of("weekend"));
        target.put("want_char_gender", "any");
        target.put("want_race", List.of("miqote"));
        target.put("must_have", List.of("world", "voice"));
        Map<String, Object> mine = new HashMap<>();
        mine.put("world", "tonberry");
        mine.put("times", List.of("weekend", "late"));
        mine.put("race", "hyur");
        mine.put("voice", "no");

        SheetMatcher.Match m = SheetMatcher.compare(target, mine);

        assertThat(m).isNotNull();
        assertThat(m.total()).isEqualTo(4);
        assertThat(m.matched()).isEqualTo(2);
        assertThat(m.percent()).isEqualTo(50);
        assertThat(m.mustMissed()).containsExactly("음성 채팅");
    }

    @Test
    void returnsNullWhenNothingToCompare() {
        assertThat(SheetMatcher.compare(new HashMap<>(), new HashMap<>())).isNull();
        assertThat(SheetMatcher.compare(null, new HashMap<>())).isNull();
    }

    @Test
    void comparesGenderAndPairing() {
        Map<String, Object> target = new HashMap<>();
        target.put("want_gender", "nonbinary");
        target.put("pairing", "bl");
        target.put("must_have", List.of("gender", "pairing"));
        Map<String, Object> mine = new HashMap<>();
        mine.put("gender", "female");
        mine.put("pairing", "gl");

        SheetMatcher.Match m = SheetMatcher.compare(target, mine);
        assertThat(m).isNotNull();
        assertThat(m.total()).isEqualTo(2);
        assertThat(m.matched()).isZero();
        assertThat(m.mustMissed()).containsExactly("성별", "캐릭터 조합");

        mine.put("gender", "nonbinary");
        mine.put("pairing", "any"); // 상대가 상관없음이면 맞는 것으로 본다
        SheetMatcher.Match ok = SheetMatcher.compare(target, mine);
        assertThat(ok.percent()).isEqualTo(100);
    }

    @Test
    void doesNotCountGenderOfPeopleWhoPreferNotToSay() {
        Map<String, Object> target = new HashMap<>();
        target.put("want_gender", "male");
        target.put("want_world", List.of("tonberry"));
        Map<String, Object> mine = new HashMap<>();
        mine.put("gender", "private");
        mine.put("world", "tonberry");

        SheetMatcher.Match m = SheetMatcher.compare(target, mine);
        assertThat(m.total()).isEqualTo(1);
        assertThat(m.percent()).isEqualTo(100);
    }

    @Test
    void severalWantedGendersAndPairingsMatchWhenAnyOneFits() {
        Map<String, Object> target = new HashMap<>();
        target.put("want_gender", List.of("male", "nonbinary"));
        target.put("want_char_gender", List.of("female"));
        target.put("pairing", List.of("hl", "bl"));
        Map<String, Object> mine = new HashMap<>();
        mine.put("gender", "nonbinary");
        mine.put("char_gender", "male");
        mine.put("pairing", List.of("bl", "gl"));

        SheetMatcher.Match m = SheetMatcher.compare(target, mine);
        assertThat(m.total()).isEqualTo(3);
        assertThat(m.matched()).isEqualTo(2); // 캐릭터 성별만 맞지 않음
        assertThat(m.missed()).containsExactly("캐릭터 성별");
    }
}
