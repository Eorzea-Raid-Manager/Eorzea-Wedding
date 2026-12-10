import type {
  FontChoiceId,
  FontTokens,
  ThemePresetId,
  ThemeTokens,
} from "./types";

export const THEME_PRESETS: Record<
  ThemePresetId,
  { label: string; tokens: ThemeTokens }
> = {
  champagne: {
    label: "샴페인 골드",
    tokens: {
      background: "#FAF9F6",
      accent: "#B99B68",
      text: "#292B2F",
      muted: "#89857E",
      border: "#E9E5DD",
    },
  },
  mono: {
    label: "모노 미니멀",
    tokens: {
      background: "#FFFFFF",
      accent: "#292B2F",
      text: "#292B2F",
      muted: "#89857E",
      border: "#E9E5DD",
    },
  },
  rose: {
    label: "더스티 로즈",
    tokens: {
      background: "#FAF9F6",
      accent: "#D8B8B5",
      text: "#292B2F",
      muted: "#89857E",
      border: "#E9E5DD",
    },
  },
  beige: {
    label: "웜 베이지",
    tokens: {
      background: "#E9E5DD",
      accent: "#B99B68",
      text: "#292B2F",
      muted: "#89857E",
      border: "#D8CFC0",
    },
  },
  charcoal: {
    label: "딥 차콜",
    tokens: {
      background: "#292B2F",
      accent: "#B99B68",
      text: "#FAF9F6",
      muted: "#89857E",
      border: "#3A3C41",
    },
  },
  sage: {
    label: "세이지",
    tokens: {
      background: "#FAF9F6",
      accent: "#7D8F7A",
      text: "#292B2F",
      muted: "#89857E",
      border: "#E9E5DD",
    },
  },
};

const SANS = `"Pretendard Variable", Pretendard, "Noto Sans KR", system-ui, sans-serif`;

export const FONT_CHOICES: Record<
  FontChoiceId,
  { label: string; tokens: FontTokens }
> = {
  serif_a: {
    label: "Noto Serif KR",
    tokens: {
      heading: `"Noto Serif KR", serif`,
      body: SANS,
      ornament: null,
    },
  },
  serif_b: {
    label: "나눔명조",
    tokens: {
      heading: `"Nanum Myeongjo", serif`,
      body: SANS,
      ornament: null,
    },
  },
  serif_c: {
    label: "Noto Serif KR + Cormorant",
    tokens: {
      heading: `"Noto Serif KR", serif`,
      body: SANS,
      ornament: `"Cormorant Garamond", serif`,
    },
  },
  serif_d: {
    label: "고운바탕",
    tokens: {
      heading: `"Gowun Batang", "Noto Serif KR", serif`,
      body: SANS,
      ornament: null,
    },
  },
};

export const THEME_PRESET_IDS = Object.keys(THEME_PRESETS) as ThemePresetId[];
export const FONT_CHOICE_IDS = Object.keys(FONT_CHOICES) as FontChoiceId[];

/** 서버와 렌더러에서 공통으로 쓰는 허용 목록 검증. */
export function isThemePresetId(v: unknown): v is ThemePresetId {
  return typeof v === "string" && v in THEME_PRESETS;
}
export function isFontChoiceId(v: unknown): v is FontChoiceId {
  return typeof v === "string" && v in FONT_CHOICES;
}
