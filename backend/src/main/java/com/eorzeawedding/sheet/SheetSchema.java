package com.eorzeawedding.sheet;

import com.eorzeawedding.common.ApiException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;

/**
 * 언약시트 항목 정의. 서버가 검증하고, 화면은 이 정의(GET /api/sheets/schema)대로 양식을 그린다.
 * 항목을 바꿀 때는 여기만 고치면 된다. 캐릭터명, 오픈카톡 링크, 성인 확인은 따로 받는다.
 */
public final class SheetSchema {

    public enum Type { SINGLE, MULTI, TEXT }

    public record Option(String value, String label) {
    }

    public record Section(int no, String title, String lead) {
    }

    /**
     * @param required   모집글을 올릴 때 꼭 채워야 하는 항목
     * @param searchable 목록의 체크박스 검색에 쓰이는 항목
     * @param max        글 항목의 최대 글자 수
     */
    public record Field(String key, int section, String label, Type type, List<Option> options,
                        boolean required, boolean searchable, int max, String hint) {
    }

    private SheetSchema() {
    }

    // ---- 자주 쓰는 선택지 ----

    private static List<Option> opts(String... pairs) {
        List<Option> list = new ArrayList<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            list.add(new Option(pairs[i], pairs[i + 1]));
        }
        return Collections.unmodifiableList(list);
    }

    private static final List<Option> WORLDS = opts(
            "carbuncle", "카벙클", "chocobo", "초코보", "moogle", "모그리", "tonberry", "톤베리", "fenrir", "펜리르");
    private static final List<Option> TIMES = opts(
            "weekday_day", "평일 낮", "weekday_night", "평일 저녁·밤", "weekend", "주말", "late", "새벽", "irregular", "불규칙");
    private static final List<Option> GENDER = opts("male", "남성", "female", "여성");
    private static final List<Option> OWN_GENDER = opts(
            "male", "남성", "female", "여성", "nonbinary", "논바이너리", "private", "기재하고 싶지 않음");
    private static final List<Option> PAIRING = opts("hl", "HL", "bl", "BL", "gl", "GL", "any", "상관없음");
    private static final List<Option> GENDER_ANY = opts("any", "상관없음", "male", "남성", "female", "여성");
    private static final List<Option> WANT_GENDER = opts(
            "any", "상관없음", "male", "남성", "female", "여성", "nonbinary", "논바이너리");
    private static final List<Option> RACES = opts(
            "hyur", "휴런", "elezen", "엘레젠", "lalafell", "라라펠", "miqote", "미코테",
            "hrothgar", "루가딘", "roegadyn", "로스갈", "aura", "아우라", "viera", "비에라");
    private static final List<Option> TEMPERAMENTS = opts(
            "calm", "차분함", "lively", "활발함", "quiet", "조용한 편", "talkative", "수다스러운 편");
    private static final List<Option> STYLES = opts(
            "casual", "느긋하게 즐김", "content", "던전·레이드 중심", "housing", "하우징", "screenshot", "스크린샷",
            "crafting", "제작·채집", "roleplay", "롤플레이", "glamour", "룩 꾸미기");
    private static final List<Option> YES_NO_TALK = opts("yes", "예", "no", "아니오", "talk", "협의");

    // ---- 항목 ----

    private static final List<Section> SECTIONS = List.of(
            new Section(1, "나에 대하여", "서로 맞는지 가늠할 수 있는 게임 안 정보만 적습니다."),
            new Section(2, "나의 모험가", "캐릭터 이름이 보이는 사진은 올릴 수 없습니다."),
            new Section(3, "내가 찾는 사람", "희망 연령대는 받지 않습니다."),
            new Section(4, "우리가 만들어갈 관계", "교류는 인게임과 음성 채팅 안에서만 합니다."),
            new Section(5, "함께하고 싶은 일상", ""),
            new Section(6, "언약식에 대하여", ""),
            new Section(7, "소통과 약속", ""),
            new Section(8, "지원 안내", "오픈카톡 링크는 지원을 수락한 사람에게만 보입니다."));

    private static final List<Field> FIELDS = List.of(
            // 01 나에 대하여
            single("gender", 1, "성별", OWN_GENDER, false, true),
            multi("pairing", 1, "캐릭터 조합", PAIRING, false, true),
            single("world", 1, "서버", WORLDS, true, true),
            multi("times", 1, "접속 시간대", TIMES, true, true),
            multi("styles", 1, "주 플레이 스타일", STYLES, true, true),
            multi("roles", 1, "주로 하는 역할", opts("tank", "탱커", "healer", "힐러", "dps", "딜러", "crafter", "제작·채집"), false, true),
            single("temperament", 1, "성격·친목 성향", TEMPERAMENTS, false, true),
            text("temperament_note", 1, "성향 한 줄", 60, ""),
            single("voice", 1, "음성 채팅", opts("yes", "가능", "sometimes", "가끔 가능", "listen", "듣기만 가능", "no", "어려움"), true, true),
            text("keywords", 1, "나를 나타내는 키워드 3가지", 80, "쉼표로 구분해 적어 주세요."),
            // 02 나의 모험가
            single("race", 2, "종족", RACES, false, true),
            single("char_gender", 2, "캐릭터 성별", GENDER, false, true),
            text("appearance", 2, "외형, 종족 변경 계획", 200, ""),
            text("char_story", 2, "캐릭터 성격·설정", 200, ""),
            multi("looks", 2, "주로 쓰는 룩", opts("formal", "단정한 정장", "casual", "편안한 캐주얼", "fantasy", "판타지", "cute", "귀여운", "cool", "시크한", "vintage", "빈티지"), false, true),
            multi("shot_mood", 2, "좋아하는 스크린샷 분위기", opts("romantic", "로맨틱", "calm", "잔잔한 풍경", "fantasy", "판타지", "funny", "유쾌한", "dramatic", "극적인"), false, true),
            text("tastes", 2, "특별한 취향", 200, ""),
            // 03 내가 찾는 사람
            multi("want_gender", 3, "희망 상대 성별", WANT_GENDER, false, true),
            multi("want_char_gender", 3, "희망 캐릭터 성별", GENDER_ANY, false, true),
            multi("want_race", 3, "희망 종족", RACES, false, true),
            multi("want_world", 3, "희망 서버", WORLDS, false, true),
            single("want_transfer", 3, "서버 이동·초월", opts("ok", "이동 가능", "no", "이동 어려움", "talk", "협의"), false, true),
            multi("want_times", 3, "희망 접속 시간대", TIMES, false, true),
            multi("want_temperament", 3, "희망 성향", TEMPERAMENTS, false, true),
            multi("want_styles", 3, "희망 플레이 스타일", STYLES, false, true),
            text("want_notes", 3, "희망 외형·성향 자세히", 200, ""),
            multi("must_have", 3, "꼭 맞아야 하는 조건",
                    opts("world", "서버", "times", "접속 시간대", "voice", "음성 채팅", "styles", "플레이 스타일", "race", "종족", "char_gender", "캐릭터 성별",
                            "gender", "성별", "pairing", "캐릭터 조합"),
                    false, false),
            text("nice_to_have", 3, "우대 조건", 200, ""),
            text("cannot", 3, "불가능한 조건", 200, ""),
            text("flexible", 3, "조율 가능한 부분", 200, ""),
            // 04 관계
            single("relation", 4, "관계 성향", opts("romance", "유사 연애", "close_friend", "친밀한 친구", "business", "비즈니스"), true, true),
            single("one_only", 4, "원앤온리", YES_NO_TALK, false, true),
            text("affection", 4, "기대하는 애정 표현, 함께 보낼 시간", 200, ""),
            text("others", 4, "다른 지인과의 관계 기준", 200, ""),
            single("keep_going", 4, "언약 이후 꾸준히 교류할 의향", opts("yes", "꾸준히", "maybe", "상황을 보며", "no", "한 번만"), false, true),
            // 05 일상
            multi("daily", 5, "함께하고 싶은 일",
                    opts("screenshot", "스크린샷 촬영", "glamour", "룩 맞추기", "housing", "하우징 꾸미기·방문", "content", "던전·레이드",
                            "gathering", "채집·제작", "gold_saucer", "골드소서", "travel", "맵 탐험·여행", "event", "이벤트 참여",
                            "anniversary", "기념일 챙기기", "etc", "기타"),
                    false, true),
            // 06 언약식
            single("plan", 6, "희망 언약 플랜", opts("standard", "스탠다드", "gold", "골드", "platinum", "플래티넘", "undecided", "미정"), false, true),
            single("cost", 6, "비용 분담", opts("split", "각자 부담", "one", "한쪽이 부담", "talk", "협의"), false, true),
            single("schedule", 6, "희망 일정", opts("soon", "빠른 시일 안", "month", "한 달 안쪽", "later", "천천히", "talk", "협의"), false, true),
            single("guests", 6, "하객 초대", YES_NO_TALK, false, true),
            single("shots", 6, "스크린샷 촬영", YES_NO_TALK, false, true),
            text("wedding_notes", 6, "의상·컨셉, 이후 계획, 기념일에 대한 생각", 300, ""),
            // 07 소통
            single("contact_freq", 7, "연락 빈도", opts("daily", "거의 매일", "often", "주 3~4회", "weekly", "주 1~2회", "flexible", "편한 대로"), false, true),
            single("absence", 7, "접속하지 못하는 날", opts("understand", "이해함", "tell_me", "미리 알려 주면 이해함", "mind", "아쉬운 편"), false, false),
            single("voice_pref", 7, "음성 채팅 선호", opts("often", "자주 하고 싶음", "sometimes", "가끔", "text", "채팅 위주"), false, true),
            single("conflict", 7, "갈등이 생기면", opts("talk_now", "바로 대화", "cool_down", "시간을 두고 대화", "write", "글로 정리"), false, false),
            text("alone_time", 7, "개인 시간 존중", 100, ""),
            text("manners", 7, "지켜줬으면 하는 예의", 200, ""),
            text("dislikes", 7, "원하지 않는 행동", 200, ""),
            // 08 지원 안내
            text("apply_note", 8, "지원할 때 적어 줬으면 하는 내용", 200, ""),
            new Field("slots", 8, "모집 인원", Type.SINGLE, opts("1", "1명", "2", "2명", "3", "3명 이상"), true, false, 0,
                    "이 글로 함께할 사람을 몇 명 구하는지 골라 주세요."));

    private static final Map<String, Field> BY_KEY;

    static {
        Map<String, Field> map = new LinkedHashMap<>();
        for (Field f : FIELDS) {
            map.put(f.key(), f);
        }
        BY_KEY = Collections.unmodifiableMap(map);
    }

    private static Field single(String key, int section, String label, List<Option> options, boolean required, boolean searchable) {
        return new Field(key, section, label, Type.SINGLE, options, required, searchable, 0, "");
    }

    private static Field multi(String key, int section, String label, List<Option> options, boolean required, boolean searchable) {
        return new Field(key, section, label, Type.MULTI, options, required, searchable, 0, "");
    }

    private static Field text(String key, int section, String label, int max, String hint) {
        return new Field(key, section, label, Type.TEXT, List.of(), false, false, max, hint);
    }

    public static List<Section> sections() {
        return SECTIONS;
    }

    public static List<Field> fields() {
        return FIELDS;
    }

    public static Field find(String key) {
        return BY_KEY.get(key);
    }

    // ---- 검증 ----

    private static ApiException bad(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid_request", message);
    }

    /** 예전에 하나만 고르던 항목이 복수 선택으로 바뀌었으므로, 저장된 글자 값을 목록으로 바꿔 읽는다. */
    public static Map<String, Object> coerceLegacy(Map<String, Object> content) {
        if (content == null) {
            return new LinkedHashMap<>();
        }
        for (Map.Entry<String, Object> e : content.entrySet()) {
            Field f = BY_KEY.get(e.getKey());
            if (f != null && f.type() == Type.MULTI && e.getValue() instanceof String s) {
                e.setValue(s.isBlank() ? new ArrayList<String>() : new ArrayList<>(List.of(s)));
            }
        }
        return content;
    }

    /** 받은 값을 정의에 맞게 걸러 낸다. 모르는 항목이나 선택지에 없는 값이면 400. 비어 있는 값은 뺀다. */
    public static Map<String, Object> normalize(Map<String, Object> raw) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (raw == null) {
            return out;
        }
        for (Map.Entry<String, Object> entry : raw.entrySet()) {
            Field f = BY_KEY.get(entry.getKey());
            if (f == null) {
                throw bad("알 수 없는 항목입니다.");
            }
            Object value = entry.getValue();
            if (value == null) {
                continue;
            }
            if (f.type() == Type.TEXT) {
                if (!(value instanceof String)) {
                    throw bad(f.label() + " 형식이 올바르지 않습니다.");
                }
                String s = ((String) value).trim();
                if (s.isEmpty()) {
                    continue;
                }
                if (s.length() > f.max()) {
                    throw bad(f.label() + "은(는) " + f.max() + "자까지 쓸 수 있습니다.");
                }
                out.put(f.key(), s);
            } else if (f.type() == Type.SINGLE) {
                if (!(value instanceof String)) {
                    throw bad(f.label() + " 형식이 올바르지 않습니다.");
                }
                String s = ((String) value).trim();
                if (s.isEmpty()) {
                    continue;
                }
                if (!allowed(f, s)) {
                    throw bad(f.label() + "에 없는 선택지입니다.");
                }
                out.put(f.key(), s);
            } else {
                if (!(value instanceof List)) {
                    throw bad(f.label() + " 형식이 올바르지 않습니다.");
                }
                Set<String> picked = new LinkedHashSet<>();
                for (Object item : (List<?>) value) {
                    if (!(item instanceof String) || !allowed(f, (String) item)) {
                        throw bad(f.label() + "에 없는 선택지입니다.");
                    }
                    picked.add((String) item);
                }
                if (!picked.isEmpty()) {
                    out.put(f.key(), new ArrayList<>(picked));
                }
            }
        }
        return out;
    }

    private static boolean allowed(Field f, String value) {
        for (Option o : f.options()) {
            if (o.value().equals(value)) {
                return true;
            }
        }
        return false;
    }

    /** 올리기 전에 필수 항목이 모두 채워졌는지 본다. */
    public static void requireComplete(Map<String, Object> content) {
        List<String> missing = new ArrayList<>();
        for (Field f : FIELDS) {
            if (f.required() && !content.containsKey(f.key())) {
                missing.add(f.label());
            }
        }
        if (!missing.isEmpty()) {
            throw bad("필수 항목을 채워 주세요: " + String.join(", ", missing));
        }
    }

    /** 글 항목의 모든 글자. 욕설 검사에 쓴다. */
    public static String[] textsOf(Map<String, Object> content) {
        List<String> texts = new ArrayList<>();
        for (Map.Entry<String, Object> e : content.entrySet()) {
            Field f = BY_KEY.get(e.getKey());
            if (f != null && f.type() == Type.TEXT && e.getValue() instanceof String) {
                texts.add((String) e.getValue());
            }
        }
        return texts.toArray(new String[0]);
    }

    /** 요청 값에서 검색 조건을 뽑는다. 검색에 쓰는 항목만, 선택지에 있는 값만 남긴다. */
    public static Map<String, Set<String>> filtersOf(Map<String, String> params) {
        Map<String, Set<String>> filters = new LinkedHashMap<>();
        for (Field f : FIELDS) {
            String raw = params.get(f.key());
            if (!f.searchable() || raw == null || raw.isBlank()) {
                continue;
            }
            Set<String> values = new LinkedHashSet<>();
            for (String v : raw.split(",")) {
                if (!v.isBlank()) {
                    values.add(v.trim());
                }
            }
            if (!values.isEmpty()) {
                filters.put(f.key(), values);
            }
        }
        return filters;
    }

    /** 저장할 검색 조건 글자(world=a&times=b,c)를 만들고 확인한다. 모르는 항목이나 값이면 400. */
    public static String canonicalQuery(Map<String, String> params) {
        Map<String, Set<String>> filters = filtersOf(params);
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, Set<String>> e : filters.entrySet()) {
            Field f = BY_KEY.get(e.getKey());
            for (String v : e.getValue()) {
                if (!allowed(f, v)) {
                    throw bad(f.label() + "에 없는 선택지입니다.");
                }
            }
            parts.add(e.getKey() + "=" + String.join(",", e.getValue()));
        }
        if (parts.isEmpty()) {
            throw bad("저장할 검색 조건을 하나 이상 골라 주세요.");
        }
        return String.join("&", parts);
    }

    /** canonicalQuery 가 만든 글자를 다시 요청 값 형태로 푼다. */
    public static Map<String, String> paramsOf(String query) {
        Map<String, String> params = new LinkedHashMap<>();
        if (query == null || query.isBlank()) {
            return params;
        }
        for (String part : query.split("&")) {
            int eq = part.indexOf('=');
            if (eq > 0) {
                params.put(part.substring(0, eq), part.substring(eq + 1));
            }
        }
        return params;
    }

    /**
     * 체크박스 검색. 한 항목 안에서는 하나라도 맞으면 통과(OR), 항목끼리는 모두 맞아야 한다(AND).
     * 검색에 쓰지 않는 항목이 들어 있으면 무시한다.
     */
    public static boolean matches(Map<String, Object> content, Map<String, Set<String>> filters) {
        for (Map.Entry<String, Set<String>> filter : filters.entrySet()) {
            Field f = BY_KEY.get(filter.getKey());
            if (f == null || !f.searchable() || filter.getValue().isEmpty()) {
                continue;
            }
            Object value = content.get(f.key());
            boolean ok = false;
            if (value instanceof String) {
                ok = filter.getValue().contains(value);
            } else if (value instanceof List) {
                for (Object item : (List<?>) value) {
                    if (filter.getValue().contains(item)) {
                        ok = true;
                        break;
                    }
                }
            }
            if (!ok) {
                return false;
            }
        }
        return true;
    }
}
