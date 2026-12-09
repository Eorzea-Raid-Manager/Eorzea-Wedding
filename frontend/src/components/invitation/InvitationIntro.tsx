"use client";

import { useEffect, useState, type CSSProperties, type ReactNode } from "react";
import { kstDate, usePrefersReducedMotion } from "@/lib/invitation/dday";
import type { IntroStyleId } from "@/lib/invitation/effects";
import { FONT_CHOICES, THEME_PRESETS } from "@/lib/invitation/presets";
import type { InvitationContent, InvitationCustomization } from "@/lib/invitation/types";

type Phase = "in" | "show" | "out" | "gone";

const EASE = "cubic-bezier(.22,.61,.36,1)";
const EASE_DOOR = "cubic-bezier(.77,0,.18,1)";

/** 연출마다 보여 주는 시간과 걷히는 시간(ms). show 가 null 이면 하객이 누를 때까지 기다린다. */
const TIMING: Record<Exclude<IntroStyleId, "none">, { show: number | null; out: number }> = {
  veil: { show: 3000, out: 1100 },
  curtain: { show: 2600, out: 1600 },
  letter: { show: null, out: 1200 },
  frame: { show: 3400, out: 1100 },
};

/**
 * 하객이 링크를 열었을 때 잠깐 보이는 첫 화면. 저절로 걷히거나(봉인 편지는 하객이 눌러야) 화면을 누르면 걷힌다.
 * '동작 줄이기'를 켠 사람에게는 보여 주지 않는다.
 * contained 이면 편집 미리보기 안에서만 보이고, 페이지 스크롤과 키보드는 건드리지 않는다.
 */
export default function InvitationIntro({
  style,
  content,
  customization,
  contained = false,
  withMusic = false,
  onOpen,
}: {
  style: IntroStyleId;
  content: InvitationContent;
  customization: InvitationCustomization;
  contained?: boolean;
  /** 음악이 있으면 안내 문구에 알린다. */
  withMusic?: boolean;
  /** 하객이 화면을 눌러 열 때 불린다. 이 안에서 음악 재생을 시작해야 브라우저가 허용한다. */
  onOpen?: () => void;
}) {
  const reduced = usePrefersReducedMotion();
  const [phase, setPhase] = useState<Phase>("in");
  const active = style !== "none" && !reduced && phase !== "gone";
  const timing = style === "none" ? null : TIMING[style];

  useEffect(() => {
    if (!active || !timing) return;
    const wait = phase === "in" ? 80 : phase === "show" ? timing.show : timing.out;
    if (wait === null) return;
    const next: Record<Phase, Phase> = { in: "show", show: "out", out: "gone", gone: "gone" };
    const timer = setTimeout(() => setPhase(next[phase]), wait);
    return () => clearTimeout(timer);
  }, [active, phase, timing]);

  useEffect(() => {
    if (!active || contained) return;
    const html = document.documentElement;
    const before = html.style.overflow;
    html.style.overflow = "hidden";
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape" || e.key === "Enter" || e.key === " ") setPhase((p) => (p === "gone" ? p : "out"));
    };
    window.addEventListener("keydown", onKey);
    return () => {
      html.style.overflow = before;
      window.removeEventListener("keydown", onKey);
    };
  }, [active, contained]);

  if (!active) return null;

  const theme = THEME_PRESETS[customization.themePreset].tokens;
  const font = FONT_CHOICES[customization.fontChoice].tokens;
  const d = kstDate(content.ceremonyAt);
  const date = d ? `${d.y}.${String(d.m).padStart(2, "0")}.${String(d.d).padStart(2, "0")}` : "";
  const look: Look = {
    theme,
    heading: font.heading,
    body: font.body,
    ornament: font.ornament ?? font.body,
    hasOrnament: font.ornament !== null,
    groom: content.groomName,
    bride: content.brideName,
    date,
    world: content.world,
    shown: phase === "show",
    out: phase === "out",
    withMusic,
  };

  const open = () => {
    onOpen?.();
    setPhase((p) => (p === "gone" || p === "out" ? p : "out"));
  };

  const shell: CSSProperties = {
    position: contained ? "absolute" : "fixed",
    inset: 0,
    zIndex: 60,
    overflow: "hidden",
    border: 0,
    padding: 0,
    margin: 0,
    width: "100%",
    height: "100%",
    background: "transparent",
    color: theme.text,
    fontFamily: font.body,
    textAlign: "center",
    cursor: "pointer",
    pointerEvents: phase === "out" ? "none" : "auto",
    wordBreak: "keep-all",
  };

  return (
    <button type="button" aria-label="청첩장 열기" onClick={open} style={shell}>
      {style === "veil" && <Veil look={look} />}
      {style === "curtain" && <Curtain look={look} />}
      {style === "letter" && <Letter look={look} />}
      {style === "frame" && <Frame look={look} />}
    </button>
  );
}

type Look = {
  theme: { background: string; accent: string; text: string; muted: string; border: string };
  heading: string;
  body: string;
  ornament: string;
  hasOrnament: boolean;
  groom: string;
  bride: string;
  date: string;
  world: string;
  shown: boolean;
  out: boolean;
  withMusic: boolean;
};

const fill: CSSProperties = { position: "absolute", inset: 0 };
const center: CSSProperties = {
  ...fill,
  display: "flex",
  flexDirection: "column",
  alignItems: "center",
  justifyContent: "center",
  padding: 32,
};

/** 처음에 흐릿하고 넓게 벌어져 있던 글자가 제자리로 모이며 선명해진다. */
function appear(shown: boolean, delay: number, from = "translateY(12px)"): CSSProperties {
  return {
    opacity: shown ? 1 : 0,
    transform: shown ? "none" : from,
    filter: shown ? "none" : "blur(6px)",
    transition: `opacity 1100ms ${EASE} ${delay}ms, transform 1300ms ${EASE} ${delay}ms, filter 1300ms ${EASE} ${delay}ms`,
  };
}

function Label({ look, delay }: { look: Look; delay: number }) {
  return (
    <span
      style={{
        ...appear(look.shown, delay, "none"),
        display: "block",
        fontFamily: look.ornament,
        fontSize: 11,
        letterSpacing: look.shown ? (look.hasOrnament ? "0.38em" : "0.18em") : "0.7em",
        textTransform: "uppercase",
        color: look.theme.accent,
        transition: `${appear(look.shown, delay).transition}, letter-spacing 2200ms ${EASE} ${delay}ms`,
      }}
    >
      {look.hasOrnament ? "The Covenant" : "언약식"}
    </span>
  );
}

function Names({ look, delay, size = 34 }: { look: Look; delay: number; size?: number }) {
  return (
    <span style={{ ...appear(look.shown, delay), display: "block", fontFamily: look.heading, fontSize: size, fontWeight: 500, lineHeight: 1.3 }}>
      <span style={{ display: "block" }}>{look.groom}</span>
      <span
        style={{
          display: "block",
          fontFamily: look.ornament,
          fontSize: Math.round(size * 0.48),
          fontStyle: "italic",
          fontWeight: 400,
          color: look.theme.accent,
          lineHeight: 1.7,
        }}
      >
        &amp;
      </span>
      <span style={{ display: "block" }}>{look.bride}</span>
    </span>
  );
}

function Hairline({ look, delay, width = 40 }: { look: Look; delay: number; width?: number }) {
  return (
    <span
      aria-hidden
      style={{
        display: "block",
        width,
        height: 1,
        background: look.theme.accent,
        transform: look.shown ? "scaleX(1)" : "scaleX(0)",
        transition: `transform 1400ms ${EASE} ${delay}ms`,
      }}
    />
  );
}

function DateLine({ look, delay }: { look: Look; delay: number }) {
  return (
    <>
      <span style={{ ...appear(look.shown, delay), display: "block", fontFamily: look.heading, fontSize: 17, letterSpacing: "0.14em" }}>
        {look.date}
      </span>
      {look.world && (
        <span style={{ ...appear(look.shown, delay + 120), display: "block", marginTop: 6, fontSize: 12, letterSpacing: "0.06em", color: look.theme.muted }}>
          {look.world}
        </span>
      )}
    </>
  );
}

function Hint({ look, delay, children }: { look: Look; delay: number; children: ReactNode }) {
  return (
    <span
      style={{
        position: "absolute",
        left: 0,
        right: 0,
        bottom: 40,
        fontSize: 11,
        letterSpacing: "0.12em",
        color: look.theme.muted,
        opacity: look.shown ? 0.9 : 0,
        transition: `opacity 1200ms ease ${delay}ms`,
      }}
    >
      {children}
    </span>
  );
}

/* ---------- 베일: 안개가 걷히듯 ---------- */

function Veil({ look }: { look: Look }) {
  return (
    <span
      style={{
        ...center,
        background: look.theme.background,
        opacity: look.out ? 0 : 1,
        transform: look.out ? "scale(1.03)" : "none",
        filter: look.out ? "blur(4px)" : "none",
        transition: `opacity 1100ms ${EASE}, transform 1100ms ${EASE}, filter 1100ms ${EASE}`,
      }}
    >
      <Label look={look} delay={0} />
      <span style={{ height: 36 }} />
      <Names look={look} delay={350} />
      <span style={{ height: 32 }} />
      <Hairline look={look} delay={800} />
      <span style={{ height: 24 }} />
      <DateLine look={look} delay={1000} />
      <Hint look={look} delay={1800}>
        {look.withMusic ? "화면을 누르면 열리고 음악이 흐릅니다" : "화면을 누르면 열립니다"}
      </Hint>
    </span>
  );
}

/* ---------- 커튼: 가운데에서 양옆으로 ---------- */

function Curtain({ look }: { look: Look }) {
  const panel = (side: "left" | "right"): CSSProperties => ({
    position: "absolute",
    top: 0,
    bottom: 0,
    [side]: 0,
    width: "50.5%",
    background: look.theme.background,
    transform: look.out ? `translateX(${side === "left" ? "-100%" : "100%"})` : "none",
    transition: `transform 1500ms ${EASE_DOOR}`,
  });
  // 두 장이 맞닿는 가운데의 가는 금선. 열릴 때 반씩 나뉘어 따라간다.
  const seam = (side: "left" | "right"): CSSProperties => ({
    position: "absolute",
    top: 0,
    bottom: 0,
    [side === "left" ? "right" : "left"]: 0,
    width: 1,
    background: look.theme.accent,
    opacity: look.shown || look.out ? 0.55 : 0,
    transform: look.shown || look.out ? "scaleY(1)" : "scaleY(0)",
    transition: `transform 1600ms ${EASE} 200ms, opacity 800ms ease 200ms`,
  });
  return (
    <span style={fill}>
      <span style={panel("left")}>
        <span style={seam("left")} />
      </span>
      <span style={panel("right")}>
        <span style={seam("right")} />
      </span>
      <span
        style={{
          ...center,
          opacity: look.out ? 0 : 1,
          transition: `opacity 500ms ease`,
        }}
      >
        <span style={{ background: look.theme.background, padding: "28px 8px" }}>
          <Label look={look} delay={300} />
          <span style={{ display: "block", height: 28 }} />
          <Names look={look} delay={600} />
          <span style={{ display: "block", height: 28 }} />
          <DateLine look={look} delay={1000} />
        </span>
      </span>
    </span>
  );
}

/* ---------- 봉인 편지: 하객이 눌러야 열린다 ---------- */

function initial(name: string): string {
  return Array.from(name.trim())[0] ?? "";
}

function Letter({ look }: { look: Look }) {
  const { theme } = look;
  const monogram = [initial(look.groom), initial(look.bride)].filter(Boolean).join(" · ");
  return (
    <span
      style={{
        ...center,
        background: `color-mix(in srgb, ${theme.text} 6%, ${theme.background})`,
        opacity: look.out ? 0 : 1,
        transition: `opacity 1000ms ${EASE} 250ms`,
      }}
    >
      <span
        style={{
          position: "relative",
          width: "min(84vw, 340px)",
          aspectRatio: "3 / 4",
          maxHeight: "78%",
          background: theme.background,
          border: `1px solid ${theme.border}`,
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          justifyContent: "center",
          padding: "40px 24px",
          opacity: look.shown || look.out ? 1 : 0,
          transform: look.out ? "translateY(-28px) scale(1.02)" : look.shown ? "none" : "translateY(16px)",
          transition: `opacity 1000ms ${EASE}, transform 1200ms ${EASE}`,
        }}
      >
        <span aria-hidden style={{ position: "absolute", inset: 10, border: `1px solid ${theme.accent}`, opacity: 0.6 }} />
        <span aria-hidden style={{ position: "absolute", inset: 14, border: `1px solid ${theme.border}` }} />
        <Label look={look} delay={300} />
        <span style={{ height: 28 }} />
        <Names look={look} delay={500} size={28} />
        <span style={{ height: 32 }} />
        <span
          aria-hidden
          style={{
            width: 72,
            height: 72,
            borderRadius: "50%",
            display: "grid",
            placeItems: "center",
            background: theme.accent,
            color: theme.background,
            fontFamily: look.heading,
            fontSize: 17,
            letterSpacing: "0.04em",
            boxShadow: `inset 0 0 0 4px color-mix(in srgb, ${theme.background} 22%, transparent), inset 0 0 0 5px color-mix(in srgb, ${theme.background} 45%, transparent)`,
            opacity: look.out ? 0 : look.shown ? 1 : 0,
            transform: look.out ? "scale(1.35) rotate(-8deg)" : look.shown ? "none" : "scale(0.8)",
            transition: `opacity 700ms ${EASE} ${look.out ? 0 : 900}ms, transform 800ms ${EASE} ${look.out ? 0 : 900}ms`,
          }}
        >
          {monogram}
        </span>
        <span style={{ height: 20 }} />
        <span style={{ ...appear(look.shown, 1300), fontSize: 12, letterSpacing: "0.1em", color: theme.muted }}>
          {look.withMusic ? "봉인을 누르면 열리고 음악이 흐릅니다" : "봉인을 눌러 열어 주세요"}
        </span>
      </span>
    </span>
  );
}

/* ---------- 금테 액자: 테두리가 그려진 뒤 이름이 나타난다 ---------- */

function Frame({ look }: { look: Look }) {
  const { theme } = look;
  const inset = 22;
  const draw = (pos: CSSProperties, horizontal: boolean, origin: string, delay: number): CSSProperties => ({
    position: "absolute",
    background: theme.accent,
    ...(horizontal ? { height: 1 } : { width: 1 }),
    ...pos,
    transformOrigin: origin,
    transform: look.shown ? "scale(1)" : horizontal ? "scaleX(0)" : "scaleY(0)",
    transition: `transform 900ms ${EASE} ${delay}ms`,
  });
  return (
    <span
      style={{
        ...center,
        background: theme.background,
        opacity: look.out ? 0 : 1,
        transition: `opacity 1100ms ${EASE}`,
      }}
    >
      <span aria-hidden style={draw({ top: inset, left: inset, right: inset }, true, "left", 0)} />
      <span aria-hidden style={draw({ top: inset, bottom: inset, right: inset }, false, "top", 500)} />
      <span aria-hidden style={draw({ bottom: inset, left: inset, right: inset }, true, "right", 1000)} />
      <span aria-hidden style={draw({ top: inset, bottom: inset, left: inset }, false, "bottom", 1500)} />
      <span
        aria-hidden
        style={{
          position: "absolute",
          inset: inset + 6,
          border: `1px solid ${theme.border}`,
          opacity: look.shown ? 1 : 0,
          transition: `opacity 1200ms ease 1700ms`,
        }}
      />
      <Label look={look} delay={1500} />
      <span style={{ height: 32 }} />
      <Names look={look} delay={1800} />
      <span style={{ height: 30 }} />
      <Hairline look={look} delay={2200} width={28} />
      <span style={{ height: 22 }} />
      <DateLine look={look} delay={2300} />
    </span>
  );
}
