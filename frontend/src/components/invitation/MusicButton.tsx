"use client";

import { useEffect, useState } from "react";
import { MUSIC_TRACKS, type MusicTrackId } from "@/lib/invitation/effects";
import { THEME_PRESETS } from "@/lib/invitation/presets";
import type { InvitationCustomization } from "@/lib/invitation/types";

/** 하객이 음악을 켜고 끄는 작은 버튼. 켜지는 순간 곡 이름과 한 줄 소개를 잠깐 보여 준다. */
export default function MusicButton({
  track,
  playing,
  onToggle,
  volume,
  onVolume,
  adjustable = true,
  customization,
  contained = false,
}: {
  track: MusicTrackId;
  playing: boolean;
  onToggle: () => void;
  /** 0~1 */
  volume: number;
  onVolume: (v: number) => void;
  adjustable?: boolean;
  customization: InvitationCustomization;
  contained?: boolean;
}) {
  const [caption, setCaption] = useState(false);

  useEffect(() => {
    if (!playing) return;
    const show = setTimeout(() => setCaption(true), 0);
    const hide = setTimeout(() => setCaption(false), 7000);
    return () => {
      clearTimeout(show);
      clearTimeout(hide);
    };
  }, [playing]);

  if (track === "none") return null;
  const t = THEME_PRESETS[customization.themePreset].tokens;
  const info = MUSIC_TRACKS[track];

  return (
    <div
      style={{
        position: contained ? "absolute" : "fixed",
        right: 14,
        bottom: 14,
        zIndex: 70,
        display: "flex",
        flexDirection: "column",
        alignItems: "flex-end",
        gap: 8,
        pointerEvents: "none",
      }}
    >
      <p
        aria-live="polite"
        style={{
          margin: 0,
          maxWidth: 240,
          padding: "10px 14px",
          background: `color-mix(in srgb, ${t.background} 94%, transparent)`,
          border: `1px solid ${t.border}`,
          color: t.text,
          fontSize: 12,
          lineHeight: 1.6,
          textAlign: "right",
          opacity: caption && playing ? 1 : 0,
          transform: caption && playing ? "none" : "translateY(6px)",
          transition: "opacity 700ms ease, transform 700ms ease",
          wordBreak: "keep-all",
        }}
      >
        <span style={{ display: "block", color: t.accent, letterSpacing: "0.06em" }}>{info.title}</span>
        {info.note}
        <span style={{ display: "block", color: t.muted, fontSize: 11 }}>AI로 만든 음악</span>
      </p>
      <div
        style={{
          pointerEvents: "auto",
          display: "flex",
          alignItems: "center",
          height: 38,
          background: `color-mix(in srgb, ${t.background} 94%, transparent)`,
          border: `1px solid ${playing ? t.accent : t.border}`,
          color: t.text,
          fontSize: 12,
          letterSpacing: "0.06em",
        }}
      >
        {playing && adjustable && (
          <label style={{ display: "flex", alignItems: "center", gap: 8, padding: "0 4px 0 14px" }}>
            <span style={{ color: t.muted }}>소리</span>
            <input
              type="range"
              min={0}
              max={100}
              step={5}
              value={Math.round(volume * 100)}
              onChange={(e) => onVolume(Number(e.target.value) / 100)}
              aria-label="음악 소리 크기"
              style={{ width: 84, accentColor: t.accent, cursor: "pointer" }}
            />
          </label>
        )}
        <button
          type="button"
          onClick={onToggle}
          aria-pressed={playing}
          style={{
            height: "100%",
            padding: "0 16px",
            background: "none",
            border: 0,
            color: t.text,
            fontSize: 12,
            letterSpacing: "0.06em",
            cursor: "pointer",
            fontFamily: "inherit",
          }}
        >
          {playing ? "음악 끄기" : "음악 켜기"}
        </button>
      </div>
    </div>
  );
}
