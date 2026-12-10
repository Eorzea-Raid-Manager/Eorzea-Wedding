package com.eorzeawedding.invitation;

import java.util.List;

/**
 * 청첩장에서 사용자가 고를 수 있는 값의 허용 목록.
 * 프론트엔드의 templates.ts / presets.ts 와 같은 값을 유지해야 한다.
 * 서버는 이 목록에 없는 값을 저장하지 않는다. (기획서 4.5)
 */
public final class InvitationOptions {

    public static final List<String> TEMPLATE_IDS = List.of(
            "classic", "minimal", "letter", "photo", "spring",
            "typo-note", "typo-gold", "night", "midnight-typo", "forest");

    public static final List<String> THEME_PRESETS = List.of(
            "champagne", "mono", "rose", "beige", "charcoal", "sage");

    public static final List<String> FONT_CHOICES = List.of(
            "serif_a", "serif_b", "serif_c", "serif_d");

    /** 하객이 링크를 열었을 때의 첫 화면 연출. */
    public static final List<String> INTRO_STYLES = List.of("none", "veil", "curtain", "letter", "frame");

    /** 스크롤할 때 섹션이 나타나는 방식. */
    public static final List<String> MOTION_STYLES = List.of("none", "rise", "fade", "slide", "unveil");

    /** 배경음악. 파일은 프런트 public/music/{id}.mp3. 'none'이면 음악 없음. */
    public static final List<String> MUSIC_TRACKS = List.of("none", "orchestral", "folk", "piano", "ambient", "waltz");

    public static final String DEFAULT_MUSIC = "none";

    public static final String DEFAULT_INTRO = "veil";
    public static final String DEFAULT_MOTION = "rise";

    private InvitationOptions() {
    }

    public static boolean isTemplate(String id) {
        return id != null && TEMPLATE_IDS.contains(id);
    }

    public static boolean isThemePreset(String id) {
        return id != null && THEME_PRESETS.contains(id);
    }

    public static boolean isMusicTrack(String id) {
        return id != null && MUSIC_TRACKS.contains(id);
    }

    public static boolean isIntroStyle(String id) {
        return id != null && INTRO_STYLES.contains(id);
    }

    public static boolean isMotionStyle(String id) {
        return id != null && MOTION_STYLES.contains(id);
    }

    public static boolean isFontChoice(String id) {
        return id != null && FONT_CHOICES.contains(id);
    }
}
