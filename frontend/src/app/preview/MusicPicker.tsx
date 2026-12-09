"use client";

import { useEffect, useRef, useState } from "react";
import { MUSIC_TRACKS, MUSIC_TRACK_IDS, musicSrc, type MusicTrackId } from "@/lib/invitation/effects";
import { INK, MUTED } from "./ui";

/** 곡을 고르고 바로 들어 볼 수 있는 목록. 들어 보기는 한 번에 한 곡만 재생된다. */
export default function MusicPicker({
  value,
  onChange,
}: {
  value: MusicTrackId;
  onChange: (id: MusicTrackId) => void;
}) {
  const audio = useRef<HTMLAudioElement | null>(null);
  const [listening, setListening] = useState<MusicTrackId | null>(null);

  const stop = () => {
    audio.current?.pause();
    audio.current = null;
    setListening(null);
  };

  useEffect(() => {
    return () => {
      audio.current?.pause();
      audio.current = null;
    };
  }, []);

  function toggleListen(id: MusicTrackId) {
    if (listening === id) {
      stop();
      return;
    }
    audio.current?.pause();
    const a = new Audio(musicSrc(id));
    a.volume = 0.7;
    a.addEventListener("ended", () => setListening(null));
    audio.current = a;
    setListening(id);
    a.play().catch(() => setListening(null));
  }

  return (
    <div role="radiogroup" style={{ display: "flex", flexDirection: "column", marginBottom: 12 }}>
      {MUSIC_TRACK_IDS.map((id) => {
        const on = id === value;
        const info = MUSIC_TRACKS[id];
        return (
          <div
            key={id}
            style={{ display: "flex", alignItems: "flex-start", gap: 8, borderLeft: `2px solid ${on ? INK : "transparent"}` }}
          >
            <button
              type="button"
              role="radio"
              aria-checked={on}
              onClick={() => onChange(id)}
              style={{ flex: 1, textAlign: "left", padding: "7px 0 7px 12px", background: "none", border: 0, cursor: "pointer", color: INK, fontSize: 14 }}
            >
              <strong style={{ fontWeight: on ? 600 : 500 }}>{info.label}</strong>
              {info.title && <span style={{ marginLeft: 8, fontSize: 12, color: MUTED }}>{info.title}</span>}
              <span style={{ display: "block", fontSize: 12, color: MUTED, lineHeight: 1.6 }}>{info.mood}</span>
            </button>
            {id !== "none" && (
              <button
                type="button"
                onClick={() => toggleListen(id)}
                aria-label={`${info.label} ${listening === id ? "멈추기" : "들어 보기"}`}
                style={{ marginTop: 8, padding: "4px 0", background: "none", border: 0, color: INK, fontSize: 12, textDecoration: "underline", textUnderlineOffset: 3, cursor: "pointer", whiteSpace: "nowrap" }}
              >
                {listening === id ? "멈추기" : "들어 보기"}
              </button>
            )}
          </div>
        );
      })}
      <p style={{ fontSize: 12, color: MUTED, lineHeight: 1.7, margin: "10px 0 0 14px" }}>
        하객이 첫 화면을 누르면 음악이 시작되고, 화면 오른쪽 아래의 버튼으로 끌 수 있습니다. 곡 이름과 한 줄 소개가
        잠깐 나타나며 &lsquo;AI로 만든 음악&rsquo;임을 함께 알립니다.
      </p>
    </div>
  );
}
