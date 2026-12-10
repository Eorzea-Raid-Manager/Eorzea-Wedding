package com.eorzeawedding.sheet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eorzeawedding.common.ApiException;
import java.util.Map;
import java.util.Set;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 나에 대하여: 성별과 캐릭터 조합 항목. */
class SheetSchemaTest {

    @Test
    void genderAndPairingAreOptionalSingleChoicesInSectionOne() {
        SheetSchema.Field gender = SheetSchema.find("gender");
        SheetSchema.Field pairing = SheetSchema.find("pairing");
        assertThat(gender.section()).isEqualTo(1);
        assertThat(pairing.section()).isEqualTo(1);
        assertThat(gender.required()).isFalse();
        assertThat(pairing.required()).isFalse();
        assertThat(gender.options().stream().map(SheetSchema.Option::label).toList())
                .containsExactly("남성", "여성", "논바이너리", "기재하고 싶지 않음");
        assertThat(pairing.options().stream().map(SheetSchema.Option::label).toList())
                .containsExactly("HL", "BL", "GL", "상관없음");
    }

    @Test
    void acceptsListedValuesAndRejectsOthers() {
        Map<String, Object> ok = SheetSchema.normalize(Map.of("gender", "nonbinary", "pairing", List.of("bl", "hl")));
        assertThat(ok).containsEntry("gender", "nonbinary").containsEntry("pairing", List.of("bl", "hl"));
        assertThatThrownBy(() -> SheetSchema.normalize(Map.of("gender", "other")))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> SheetSchema.normalize(Map.of("pairing", List.of("xx"))))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void canBeUsedInSearch() {
        Map<String, Object> content = Map.of("gender", "female", "pairing", List.of("gl"));
        assertThat(SheetSchema.matches(content, Map.of("gender", Set.of("female", "male")))).isTrue();
        assertThat(SheetSchema.matches(content, Map.of("pairing", Set.of("hl", "bl")))).isFalse();
        assertThat(SheetSchema.matches(content, Map.of("pairing", Set.of("gl")))).isTrue();
    }

    @Test
    void wantedGenderAndPairingAllowSeveralChoices() {
        assertThat(SheetSchema.find("want_gender").type()).isEqualTo(SheetSchema.Type.MULTI);
        assertThat(SheetSchema.find("want_char_gender").type()).isEqualTo(SheetSchema.Type.MULTI);
        assertThat(SheetSchema.find("pairing").type()).isEqualTo(SheetSchema.Type.MULTI);
        assertThat(SheetSchema.find("gender").type()).isEqualTo(SheetSchema.Type.SINGLE);
        assertThat(SheetSchema.find("want_gender").options().stream().map(SheetSchema.Option::label).toList())
                .containsExactly("상관없음", "남성", "여성", "논바이너리");
        Map<String, Object> ok = SheetSchema.normalize(Map.of("want_gender", List.of("male", "nonbinary")));
        assertThat(ok.get("want_gender")).isEqualTo(List.of("male", "nonbinary"));
    }

    @Test
    void oldSingleValuesAreReadAsLists() {
        Map<String, Object> stored = new LinkedHashMap<>();
        stored.put("want_gender", "male");
        stored.put("want_char_gender", "any");
        stored.put("gender", "female");
        SheetSchema.coerceLegacy(stored);
        assertThat(stored.get("want_gender")).isEqualTo(new ArrayList<>(List.of("male")));
        assertThat(stored.get("want_char_gender")).isEqualTo(new ArrayList<>(List.of("any")));
        assertThat(stored.get("gender")).isEqualTo("female");
    }
}
