package com.eorzeawedding.sheet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 조건 일치율. 모집글의 "희망 조건"과 보는 사람이 쓴 자기 모집글(내 정보)을 견준다.
 * 희망 조건을 적지 않았거나 "상관없음"인 항목은 세지 않는다.
 */
public final class SheetMatcher {

    private SheetMatcher() {
    }

    /** 희망 항목 → 내 정보 항목 */
    private static final Map<String, String> PAIRS = new LinkedHashMap<>();

    /** "꼭 맞아야 하는 조건" 값 → 희망 항목 */
    private static final Map<String, String> MUST = Map.of(
            "world", "want_world",
            "times", "want_times",
            "styles", "want_styles",
            "race", "want_race",
            "char_gender", "want_char_gender");

    static {
        PAIRS.put("want_char_gender", "char_gender");
        PAIRS.put("want_race", "race");
        PAIRS.put("want_world", "world");
        PAIRS.put("want_times", "times");
        PAIRS.put("want_temperament", "temperament");
        PAIRS.put("want_styles", "styles");
    }

    /**
     * @param matched    맞은 항목 수
     * @param total      견준 항목 수
     * @param percent    일치율(0~100)
     * @param missed     맞지 않은 항목의 이름
     * @param mustMissed 꼭 맞아야 한다고 적었는데 맞지 않은 항목의 이름
     */
    public record Match(int matched, int total, int percent, List<String> missed, List<String> mustMissed) {
    }

    /** 견줄 항목이 없으면 null. */
    public static Match compare(Map<String, Object> target, Map<String, Object> mine) {
        if (target == null || mine == null) {
            return null;
        }
        Set<String> musts = new LinkedHashSet<>(values(target.get("must_have")));
        int total = 0;
        int matched = 0;
        List<String> missed = new ArrayList<>();
        List<String> mustMissed = new ArrayList<>();
        for (Map.Entry<String, String> pair : PAIRS.entrySet()) {
            Set<String> wants = new LinkedHashSet<>(values(target.get(pair.getKey())));
            if (wants.isEmpty() || wants.contains("any")) {
                continue;
            }
            total++;
            Set<String> own = new LinkedHashSet<>(values(mine.get(pair.getValue())));
            boolean ok = false;
            for (String v : own) {
                if (wants.contains(v)) {
                    ok = true;
                    break;
                }
            }
            if (ok) {
                matched++;
            } else {
                String label = label(pair.getKey());
                missed.add(label);
                if (musts.contains(mustKeyOf(pair.getKey()))) {
                    mustMissed.add(label);
                }
            }
        }
        // 음성 채팅이 꼭 필요한 경우
        if (musts.contains("voice")) {
            total++;
            Object v = mine.get("voice");
            if ("yes".equals(v) || "sometimes".equals(v)) {
                matched++;
            } else {
                missed.add("음성 채팅");
                mustMissed.add("음성 채팅");
            }
        }
        if (total == 0) {
            return null;
        }
        return new Match(matched, total, Math.round(matched * 100f / total), missed, mustMissed);
    }

    private static String mustKeyOf(String wantKey) {
        for (Map.Entry<String, String> e : MUST.entrySet()) {
            if (e.getValue().equals(wantKey)) {
                return e.getKey();
            }
        }
        return "";
    }

    private static String label(String key) {
        SheetSchema.Field f = SheetSchema.find(key);
        String label = f == null ? key : f.label();
        return label.startsWith("희망 ") ? label.substring(3) : label;
    }

    private static List<String> values(Object value) {
        List<String> out = new ArrayList<>();
        if (value instanceof String) {
            out.add((String) value);
        } else if (value instanceof List) {
            for (Object o : (List<?>) value) {
                if (o instanceof String) {
                    out.add((String) o);
                }
            }
        }
        return out;
    }
}
