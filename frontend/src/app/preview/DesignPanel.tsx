"use client";

import {
  FONT_CHOICES,
  FONT_CHOICE_IDS,
  THEME_PRESETS,
  THEME_PRESET_IDS,
} from "@/lib/invitation/presets";
import {
  INTRO_STYLES,
  INTRO_STYLE_IDS,
  MOTION_STYLES,
  MOTION_STYLE_IDS,
  type IntroStyleId,
  type MotionStyleId,
  type MusicTrackId,
} from "@/lib/invitation/effects";
import { TEMPLATES } from "@/lib/invitation/templates";
import type { FontChoiceId, ThemePresetId } from "@/lib/invitation/types";
import MusicPicker from "./MusicPicker";
import { INK, MUTED, labelStyle } from "./ui";

interface Props {
  templateId: string;
  onTemplate: (id: string) => void;
  preset: ThemePresetId;
  onPreset: (p: ThemePresetId) => void;
  font: FontChoiceId;
  onFont: (f: FontChoiceId) => void;
  decorationOn: boolean;
  onDecoration: (on: boolean) => void;
  intro: IntroStyleId;
  onIntro: (v: IntroStyleId) => void;
  motion: MotionStyleId;
  onMotion: (v: MotionStyleId) => void;
  music: MusicTrackId;
  onMusic: (v: MusicTrackId) => void;
  onReplay: () => void;
}

/** 이름과 짧은 설명이 있는 선택 목록. 고른 줄에 왼쪽 선을 긋는다. */
function Choices<T extends string>({
  ids,
  items,
  value,
  onChange,
}: {
  ids: T[];
  items: Record<T, { label: string; description: string }>;
  value: T;
  onChange: (v: T) => void;
}) {
  return (
    <div role="radiogroup" style={{ display: "flex", flexDirection: "column", marginBottom: 24 }}>
      {ids.map((id) => {
        const on = id === value;
        return (
          <button
            key={id}
            type="button"
            role="radio"
            aria-checked={on}
            onClick={() => onChange(id)}
            style={{
              textAlign: "left",
              padding: "7px 0 7px 12px",
              borderLeft: `2px solid ${on ? INK : "transparent"}`,
              background: "none",
              cursor: "pointer",
              color: INK,
              fontSize: 15,
            }}
          >
            <strong style={{ fontWeight: on ? 600 : 500 }}>{items[id].label}</strong>
            <span style={{ display: "block", fontSize: 14, color: MUTED }}>{items[id].description}</span>
          </button>
        );
      })}
    </div>
  );
}

export default function DesignPanel(p: Props) {
  return (
    <div>
      <span style={labelStyle}>템플릿</span>
      <div style={{ display: "flex", flexDirection: "column", marginBottom: 28 }}>
        {TEMPLATES.map((t) => {
          const on = t.id === p.templateId;
          return (
            <button
              key={t.id}
              type="button"
              onClick={() => p.onTemplate(t.id)}
              aria-pressed={on}
              style={{
                textAlign: "left",
                padding: "8px 0 8px 12px",
                borderLeft: `2px solid ${on ? INK : "transparent"}`,
                background: "none",
                cursor: "pointer",
                color: INK,
                fontSize: 15,
              }}
            >
              <strong style={{ fontWeight: 600 }}>{t.name}</strong>
              <span style={{ display: "block", fontSize: 14, color: MUTED }}>
                {t.tags.join(" · ")}
              </span>
            </button>
          );
        })}
      </div>

      <span style={labelStyle}>색</span>
      <div style={{ display: "flex", flexWrap: "wrap", gap: 12, marginBottom: 28 }}>
        {THEME_PRESET_IDS.map((id) => {
          const t = THEME_PRESETS[id].tokens;
          const on = id === p.preset;
          return (
            <button
              key={id}
              type="button"
              onClick={() => p.onPreset(id)}
              aria-pressed={on}
              title={THEME_PRESETS[id].label}
              style={{
                width: 44,
                height: 44,
                padding: 0,
                cursor: "pointer",
                background: t.background,
                border: `2px solid ${on ? INK : "#D8CFC0"}`,
                position: "relative",
              }}
            >
              <span
                aria-hidden
                style={{
                  position: "absolute",
                  left: 8,
                  right: 8,
                  bottom: 8,
                  height: 6,
                  background: t.accent,
                }}
              />
              <span className="sr-only">{THEME_PRESETS[id].label}</span>
            </button>
          );
        })}
      </div>
      <p style={{ fontSize: 14, color: MUTED, margin: "-18px 0 28px" }}>
        {THEME_PRESETS[p.preset].label}
      </p>

      <label style={labelStyle} htmlFor="font">
        글꼴
      </label>
      <select
        id="font"
        value={p.font}
        onChange={(e) => p.onFont(e.target.value as FontChoiceId)}
        style={{
          width: "100%",
          padding: "8px 0",
          border: 0,
          borderBottom: "1px solid #D8CFC0",
          background: "transparent",
          fontSize: 15,
          marginBottom: 24,
        }}
      >
        {FONT_CHOICE_IDS.map((id) => (
          <option key={id} value={id}>
            {FONT_CHOICES[id].label}
          </option>
        ))}
      </select>

      <label style={{ display: "flex", alignItems: "center", gap: 8, fontSize: 15 }}>
        <input
          type="checkbox"
          checked={p.decorationOn}
          onChange={(e) => p.onDecoration(e.target.checked)}
        />
        장식 사용
      </label>

      <div style={{ borderTop: "1px solid #D8CFC0", margin: "28px 0 24px" }} />

      <span style={labelStyle}>첫 화면 연출</span>
      <Choices ids={INTRO_STYLE_IDS} items={INTRO_STYLES} value={p.intro} onChange={p.onIntro} />

      <span style={labelStyle}>스크롤 연출</span>
      <Choices ids={MOTION_STYLE_IDS} items={MOTION_STYLES} value={p.motion} onChange={p.onMotion} />

      <span style={labelStyle}>배경음악</span>
      <MusicPicker value={p.music} onChange={p.onMusic} />
      {p.music !== "none" && p.intro === "none" && (
        <p style={{ margin: "8px 0 0", fontSize: 14, lineHeight: 1.7, color: MUTED }}>
          첫 화면을 &lsquo;없음&rsquo;으로 하면 하객이 오른쪽 아래 &lsquo;음악 켜기&rsquo; 버튼을 눌러야 음악이 나옵니다. 브라우저가
          자동 재생을 막기 때문입니다. 첫 화면을 하나 고르면 하객이 그 화면을 누르는 순간 음악이 시작됩니다.
        </p>
      )}

      <button
        type="button"
        onClick={p.onReplay}
        style={{ background: "none", border: 0, padding: 0, color: INK, fontSize: 15, textDecoration: "underline", textUnderlineOffset: 4, cursor: "pointer" }}
      >
        미리보기에서 연출 다시 보기
      </button>
      <p style={{ fontSize: 14, color: MUTED, lineHeight: 1.7, margin: "8px 0 0" }}>
        기기에서 &lsquo;동작 줄이기&rsquo;를 켠 하객에게는 연출 없이 바로 보입니다.
      </p>
    </div>
  );
}
