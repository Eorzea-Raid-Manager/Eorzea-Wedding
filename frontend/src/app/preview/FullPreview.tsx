"use client";

import { useEffect, useState } from "react";
import InvitationIntro from "@/components/invitation/InvitationIntro";
import InvitationRenderer from "@/components/invitation/InvitationRenderer";
import MusicButton from "@/components/invitation/MusicButton";
import { useMusic } from "@/lib/invitation/useMusic";
import type { IntroStyleId, MotionStyleId, MusicTrackId } from "@/lib/invitation/effects";
import type { InvitationContent, InvitationCustomization, TemplateConfig } from "@/lib/invitation/types";
import { DEVICES, type DeviceId } from "./DeviceStage";

/**
 * 하객이 보는 그대로 전체 화면으로 재생하는 미리보기.
 * 첫 화면 연출 → 청첩장 → 스크롤 연출 순서이고, 회신·방명록은 실제로 보내지 않는다.
 */
export default function FullPreview({
  template,
  content,
  customization,
  intro,
  motion,
  music,
  onClose,
}: {
  template: TemplateConfig;
  content: InvitationContent;
  customization: InvitationCustomization;
  intro: IntroStyleId;
  motion: MotionStyleId;
  music: MusicTrackId;
  onClose: () => void;
}) {
  const [device, setDevice] = useState<DeviceId>("mobile");
  const [run, setRun] = useState(1);
  const player = useMusic(music);

  useEffect(() => {
    const html = document.documentElement;
    const before = html.style.overflow;
    html.style.overflow = "hidden";
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKey);
    return () => {
      html.style.overflow = before;
      window.removeEventListener("keydown", onKey);
    };
  }, [onClose]);

  const tab = (on: boolean) => ({
    padding: "6px 0",
    background: "none",
    border: 0,
    borderBottom: `2px solid ${on ? "#FAF9F6" : "transparent"}`,
    color: on ? "#FAF9F6" : "#A9A59D",
    fontSize: 14,
    cursor: "pointer",
  });

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="하객 화면 미리보기"
      style={{ position: "fixed", inset: 0, zIndex: 100, background: "#1E1F22", display: "flex", flexDirection: "column" }}
    >
      <div style={{ display: "flex", alignItems: "center", gap: 20, padding: "12px 20px", color: "#FAF9F6", flexWrap: "wrap" }}>
        <strong style={{ fontSize: 15, fontWeight: 600 }}>하객 화면 미리보기</strong>
        {(Object.keys(DEVICES) as DeviceId[]).map((id) => (
          <button key={id} type="button" aria-pressed={id === device} onClick={() => setDevice(id)} style={tab(id === device)}>
            {DEVICES[id].label}
          </button>
        ))}
        <button
          type="button"
          onClick={() => {
            player.stop();
            setRun((n) => n + 1);
          }}
          style={{ marginLeft: "auto", background: "none", border: "1px solid #6B6860", color: "#FAF9F6", padding: "7px 14px", fontSize: 13, cursor: "pointer" }}
        >
          처음부터 다시
        </button>
        <button
          type="button"
          onClick={onClose}
          style={{ background: "#FAF9F6", border: 0, color: "#292B2F", padding: "8px 16px", fontSize: 13, fontWeight: 600, cursor: "pointer" }}
        >
          닫기
        </button>
      </div>

      <div style={{ flex: 1, minHeight: 0, padding: "0 16px 16px", display: "flex", justifyContent: "center" }}>
        <div
          style={{
            position: "relative",
            width: DEVICES[device].width,
            maxWidth: "100%",
            height: "100%",
            overflow: "hidden",
            background: "#FFFFFF",
          }}
        >
          <div key={run} style={{ height: "100%", overflowY: "auto" }}>
            <InvitationRenderer template={template} content={content} customization={customization} motion={motion} />
          </div>
          <InvitationIntro
            key={`i${run}`}
            style={intro}
            content={content}
            customization={customization}
            contained
            withMusic={music !== "none"}
            onOpen={player.start}
          />
          <MusicButton
            track={music}
            playing={player.playing}
            onToggle={player.toggle}
            volume={player.volume}
            onVolume={player.setVolume}
            adjustable={player.adjustable}
            customization={customization}
            contained
          />
        </div>
      </div>
    </div>
  );
}
