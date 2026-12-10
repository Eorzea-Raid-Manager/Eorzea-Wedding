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
}
