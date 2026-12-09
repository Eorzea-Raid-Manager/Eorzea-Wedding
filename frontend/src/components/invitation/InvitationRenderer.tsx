"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useRef,
  useState,
  type CSSProperties,
  type ReactNode,
} from "react";
import { ddayOf, useNow } from "@/lib/invitation/dday";
import type { MotionStyleId } from "@/lib/invitation/effects";
import { FONT_CHOICES, THEME_PRESETS } from "@/lib/invitation/presets";
import type {
  CoverVariant,
  DecorationSet,
  GalleryLayout,
  Attendance,
  GuestbookApi,
  InvitationContent,
  RsvpHandler,
  InvitationCustomization,
  TemplateBlock,
  TemplateConfig,
  TextAlign,
} from "@/lib/invitation/types";

interface Props {
  template: TemplateConfig;
  content: InvitationContent;
  customization: InvitationCustomization;
  /** 앞에서부터 이 개수의 블록만 그린다 (샘플 목록의 썸네일용) */
  limit?: number;
  /** 있으면 참석 회신을 실제로 보낸다. 없으면(미리보기) 전송하지 않는다. */
  onRsvp?: RsvpHandler;
  /** 있으면 방명록을 실제로 보여 주고 남긴다. 없으면(미리보기) 예시 글을 보여 준다. */
  guestbook?: GuestbookApi;
  /** 스크롤 연출. 실제 청첩장과 편집 미리보기에서만 켠다. '동작 줄이기'를 켠 기기에서는 꺼진다. */
  motion?: MotionStyleId;
}

type Deco = DecorationSet | null;

/** 렌더러가 놓인 칸이 넓으면(태블릿 이상) true. 본문 폭을 제한하고 갤러리 열을 늘린다. */
const WideContext = createContext(false);
const MotionContext = createContext(false);
/** 섹션의 순서. '번갈아' 연출에서 들어오는 방향을 정한다. */
const IndexContext = createContext(0);

/**
 * 스크롤 연출. 섹션 안의 요소가 차례로 나타난다. 연출마다 처음 상태만 다르다.
 * 동작 줄이기를 켠 기기에서는 이 규칙이 적용되지 않아 처음부터 모두 보인다.
 */
const EASE = "cubic-bezier(.22,.61,.36,1)";
const MOTION_CSS = `
@media (prefers-reduced-motion: no-preference) {
  .ew-root .ew-reveal > * {
    transition: opacity 1000ms ${EASE}, transform 1000ms ${EASE}, filter 1200ms ${EASE}, clip-path 1300ms ${EASE};
  }
  .ew-root .ew-reveal > :nth-child(2) { transition-delay: 120ms; }
  .ew-root .ew-reveal > :nth-child(3) { transition-delay: 240ms; }
  .ew-root .ew-reveal > :nth-child(4) { transition-delay: 360ms; }
  .ew-root .ew-reveal > :nth-child(n+5) { transition-delay: 480ms; }

  .ew-m-rise .ew-reveal[data-shown="0"] > * { opacity: 0; transform: translateY(22px); }
  .ew-m-fade .ew-reveal[data-shown="0"] > * { opacity: 0; filter: blur(8px); }
  .ew-m-slide .ew-reveal[data-side="l"][data-shown="0"] > * { opacity: 0; transform: translateX(-32px); }
  .ew-m-slide .ew-reveal[data-side="r"][data-shown="0"] > * { opacity: 0; transform: translateX(32px); }
  .ew-m-unveil .ew-reveal > * { clip-path: inset(0 0 0 0); }
  .ew-m-unveil .ew-reveal[data-shown="0"] > * { opacity: 0; clip-path: inset(0 0 100% 0); transform: translateY(10px); }

  .ew-root .ew-reveal > .ew-line { transition: transform 1400ms ${EASE} 200ms, opacity 600ms ease; }
  .ew-root .ew-reveal[data-shown="0"] > .ew-line { opacity: 1; filter: none; clip-path: none; transform: scaleX(0); }

  .ew-root .ew-photo { transition: opacity 1200ms ${EASE}; }
  .ew-root .ew-photo:nth-child(2) { transition-delay: 150ms; }
  .ew-root .ew-photo:nth-child(3) { transition-delay: 300ms; }
  .ew-root .ew-photo:nth-child(n+4) { transition-delay: 450ms; }
  .ew-root .ew-reveal[data-shown="0"] .ew-photo { opacity: 0; }
  .ew-root .ew-img { transition: scale 2200ms ${EASE}; }
  .ew-root .ew-reveal[data-shown="0"] .ew-img { scale: 1.08; }

  .ew-root .ew-kenburns { animation: ew-kenburns 18s ${EASE} both; }
  @keyframes ew-kenburns { from { scale: 1.12; } to { scale: 1; } }
}
`;

/** 화면에 들어오면 한 번만 true 가 된다. */
function useReveal(enabled: boolean) {
  const ref = useRef<HTMLElement | null>(null);
  const [shown, setShown] = useState(false);
  useEffect(() => {
    const el = ref.current;
    if (!enabled || !el) return;
    if (typeof IntersectionObserver === "undefined") {
      const frame = requestAnimationFrame(() => setShown(true));
      return () => cancelAnimationFrame(frame);
    }
    const io = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          setShown(true);
          io.disconnect();
        }
      },
      { threshold: 0.12, rootMargin: "0px 0px -6% 0px" },
    );
    io.observe(el);
    return () => io.disconnect();
  }, [enabled]);
  return { ref, shown };
}
const WIDE_AT = 720;
const COLUMN_MAX = 560;

function formatDate(iso: string) {
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return { date: "", time: "" };
  const date = new Intl.DateTimeFormat("ko-KR", {
    timeZone: "Asia/Seoul",
    year: "numeric",
    month: "long",
    day: "numeric",
    weekday: "long",
  }).format(d);
  const time = new Intl.DateTimeFormat("ko-KR", {
    timeZone: "Asia/Seoul",
    hour: "numeric",
    minute: "2-digit",
    hour12: true,
  }).format(d);
  return { date, time };
}

function dateParts(iso: string) {
  const d = new Date(iso);
  if (Number.isNaN(d.getTime()))
    return { y: "", m: "", d: "", weekday: "", time: "" };
  const p = Object.fromEntries(
    new Intl.DateTimeFormat("ko-KR", {
      timeZone: "Asia/Seoul",
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
      weekday: "long",
    })
      .formatToParts(d)
      .map((x) => [x.type, x.value]),
  );
  return {
    y: p.year as string,
    m: p.month as string,
    d: p.day as string,
    weekday: p.weekday as string,
    time: formatDate(iso).time,
  };
}

/** 렌더러는 하나. 템플릿 설정과 사용자 선택값을 합쳐 화면을 만든다. */
/** 사진마다 사용자가 고른 중심점. 없으면 가운데. */
function objectPos(content: InvitationContent, src: string): string {
  const f = content.focus?.[src];
  return f ? `${f.x}% ${f.y}%` : "50% 50%";
}

/** 확대는 고른 중심점을 기준으로 한다. 1배보다 작아지지는 않는다. */
function zoomStyle(content: InvitationContent, src: string): CSSProperties {
  const f = content.focus?.[src];
  const z = Math.min(3, Math.max(1, (f?.zoom ?? 100) / 100));
  return z === 1 ? {} : { transform: `scale(${z})`, transformOrigin: objectPos(content, src) };
}

/** 틀(비율)을 고정하고, 사진은 그 안에서 중심점과 확대에 따라 보인다. */
function FramedImage({
  content,
  src,
  ratio,
  style,
  className,
}: {
  content: InvitationContent;
  src: string;
  ratio: string;
  style?: CSSProperties;
  className?: string;
}) {
  return (
    <div className={className} style={{ width: "100%", aspectRatio: ratio, overflow: "hidden", ...style }}>
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img
        src={src}
        alt=""
        className="ew-img"
        style={{
          width: "100%",
          height: "100%",
          objectFit: "cover",
          objectPosition: objectPos(content, src),
          display: "block",
          ...zoomStyle(content, src),
        }}
      />
    </div>
  );
}

export default function InvitationRenderer({
  template,
  content,
  customization,
  limit,
  onRsvp,
  guestbook,
  motion,
}: Props) {
  const motionOn = motion !== undefined && motion !== "none";
  const theme = THEME_PRESETS[customization.themePreset].tokens;
  const font = FONT_CHOICES[customization.fontChoice].tokens;
  const deco: Deco = customization.decorationOn ? template.decorationSet : null;
  const blocks = limit ? template.blocks.slice(0, limit) : template.blocks;

  const [width, setWidth] = useState(0);
  const observer = useRef<ResizeObserver | null>(null);
  const measure = useCallback((el: HTMLElement | null) => {
    observer.current?.disconnect();
    if (!el) return;
    const ro = new ResizeObserver(([entry]) => setWidth(entry.contentRect.width));
    ro.observe(el);
    observer.current = ro;
  }, []);
  const wide = width >= WIDE_AT;

  const rootStyle: CSSProperties = {
    ["--bg" as string]: theme.background,
    ["--accent" as string]: theme.accent,
    ["--text" as string]: theme.text,
    ["--muted" as string]: theme.muted,
    ["--border" as string]: theme.border,
    ["--font-heading" as string]: font.heading,
    ["--font-body" as string]: font.body,
    ["--font-ornament" as string]: font.ornament ?? font.body,
    background: "var(--bg)",
    color: "var(--text)",
    fontFamily: "var(--font-body)",
    lineHeight: 1.85,
    wordBreak: "keep-all",
    display: "flow-root",
    textWrap: "pretty",
    ...(deco === "paper"
      ? {
          backgroundImage:
            "repeating-linear-gradient(to bottom, transparent 0, transparent 31px, color-mix(in srgb, var(--border) 70%, transparent) 31px, color-mix(in srgb, var(--border) 70%, transparent) 32px)",
        }
      : {}),
  };

  return (
    <article ref={measure} style={rootStyle} className={motionOn ? `w-full ew-root ew-m-${motion}` : "w-full"}>
      {motionOn && <style>{MOTION_CSS}</style>}
      <MotionContext.Provider value={motionOn}>
      <WideContext.Provider value={wide}>
        {blocks.map((block, i) => (
          <IndexContext.Provider key={`${block.type}-${i}`} value={i}>
          <Block
            block={block}
            content={content}
            deco={deco}
            align={template.align}
            hasOrnament={font.ornament !== null}
            onRsvp={onRsvp}
            guestbook={guestbook}
          />
          </IndexContext.Provider>
        ))}
      </WideContext.Provider>
      </MotionContext.Provider>
    </article>
  );
}

function Block({
  block,
  content,
  deco,
  align,
  hasOrnament,
  onRsvp,
  guestbook,
}: {
  block: TemplateBlock;
  content: InvitationContent;
  deco: Deco;
  align: TextAlign;
  hasOrnament: boolean;
  onRsvp?: RsvpHandler;
  guestbook?: GuestbookApi;
}) {
  switch (block.type) {
    case "cover":
      return (
        <Cover
          content={content}
          variant={(block.variant as CoverVariant | undefined) ?? "photo"}
          align={align}
          deco={deco}
          hasOrnament={hasOrnament}
        />
      );
    case "intro":
      return <Intro content={content} deco={deco} align={align} />;
    case "datePlace":
      return <DatePlace content={content} deco={deco} align={align} />;
    case "gallery":
      return (
        <Gallery
          content={content}
          deco={deco}
          align={align}
          layout={(block.variant as GalleryLayout | undefined) ?? "grid"}
        />
      );
    case "rsvp":
      return <Rsvp deco={deco} align={align} onRsvp={onRsvp} />;
    case "guestbook":
      return <Guestbook deco={deco} align={align} api={guestbook} />;
  }
}

/* ---------- 공통 ---------- */

function Divider({ deco, align }: { deco: Deco; align: TextAlign }) {
  const margin = align === "center" ? "0 auto 24px" : "0 0 24px";
  if (deco === "frame" || deco === "line") {
    return (
      <div
        aria-hidden
        className="ew-line"
        style={{
          width: deco === "frame" ? 32 : 24,
          height: 1,
          background: "var(--accent)",
          margin,
          transformOrigin: align === "center" ? "center" : "left",
        }}
      />
    );
  }
  if (deco === "rule") {
    return (
      <div
        aria-hidden
        className="ew-line"
        style={{
          width: 40,
          height: 4,
          borderTop: "1px solid var(--accent)",
          borderBottom: "1px solid var(--accent)",
          margin,
          transformOrigin: align === "center" ? "center" : "left",
        }}
      />
    );
  }
  return null;
}

function Section({
  label,
  deco,
  align,
  children,
  maxWide = COLUMN_MAX,
}: {
  label: string;
  deco: Deco;
  align: TextAlign;
  children: ReactNode;
  maxWide?: number;
}) {
  const wide = useContext(WideContext);
  const motion = useContext(MotionContext);
  const index = useContext(IndexContext);
  const { ref, shown } = useReveal(motion);
  return (
    <section
      ref={ref}
      className={motion ? "ew-reveal" : undefined}
      data-shown={motion ? (shown ? "1" : "0") : undefined}
      data-side={motion ? (index % 2 === 0 ? "l" : "r") : undefined}
      style={{
        padding: wide ? "96px 40px" : "72px 28px",
        textAlign: align,
        maxWidth: wide ? maxWide : undefined,
        margin: "0 auto",
      }}
    >
      <Divider deco={deco} align={align} />
      <h2
        style={{
          fontFamily: "var(--font-ornament)",
          fontSize: 11,
          letterSpacing: "0.22em",
          color: "var(--accent)",
          fontWeight: 500,
          margin: "0 0 24px",
        }}
      >
        {label}
      </h2>
      {children}
    </section>
  );
}

function Placeholder({
  ratio,
  label,
  style,
}: {
  ratio: string;
  label: string;
  style?: CSSProperties;
}) {
  return (
    <div
      style={{
        aspectRatio: ratio,
        border: "1px dashed var(--border)",
        display: "grid",
        placeItems: "center",
        color: "var(--muted)",
        fontSize: 13,
        ...style,
      }}
    >
      {label}
    </div>
  );
}

/* ---------- 커버 ---------- */

const corner = (pos: CSSProperties): CSSProperties => ({
  position: "absolute",
  width: 18,
  height: 18,
  ...pos,
});

/** 장식 세트에 따라 커버를 감싼다. */
function CoverFrame({ deco, children }: { deco: Deco; children: ReactNode }) {
  if (deco === "frame") {
    return (
      <div style={{ padding: 12 }}>
        <div style={{ border: "1px solid var(--accent)", padding: 6 }}>
          <div style={{ border: "1px solid var(--border)" }}>{children}</div>
        </div>
      </div>
    );
  }
  if (deco === "paper") {
    return (
      <div style={{ padding: "20px 16px 0" }}>
        <div style={{ background: "var(--bg)", border: "1px solid var(--border)" }}>
          {children}
        </div>
      </div>
    );
  }
  if (deco === "corner") {
    const line = "1px solid var(--accent)";
    return (
      <div style={{ position: "relative", margin: 16 }}>
        <span aria-hidden style={corner({ top: 0, left: 0, borderTop: line, borderLeft: line })} />
        <span aria-hidden style={corner({ top: 0, right: 0, borderTop: line, borderRight: line })} />
        <span aria-hidden style={corner({ bottom: 0, left: 0, borderBottom: line, borderLeft: line })} />
        <span aria-hidden style={corner({ bottom: 0, right: 0, borderBottom: line, borderRight: line })} />
        {children}
      </div>
    );
  }
  if (deco === "rule") {
    return (
      <div
        style={{
          margin: "16px 16px 0",
          borderTop: "3px double var(--accent)",
          borderBottom: "3px double var(--accent)",
        }}
      >
        {children}
      </div>
    );
  }
  return <>{children}</>;
}

/** 신랑 & 신부 이름. 항상 세 줄로 쌓아 긴 이름도 어색하게 꺾이지 않게 한다. */
function Names({
  content,
  size,
  align,
  light,
}: {
  content: InvitationContent;
  size: number;
  align: TextAlign;
  light?: boolean;
}) {
  return (
    <h1
      style={{
        fontFamily: "var(--font-heading)",
        fontSize: size,
        fontWeight: 500,
        lineHeight: 1.3,
        margin: 0,
        textAlign: align,
      }}
    >
      <span style={{ display: "block" }}>{content.groomName}</span>
      <span
        style={{
          display: "block",
          fontFamily: "var(--font-ornament)",
          fontSize: Math.round(size * 0.5),
          fontWeight: 400,
          fontStyle: "italic",
          color: light ? "#FAF9F6" : "var(--accent)",
          opacity: light ? 0.8 : 1,
          lineHeight: 1.5,
        }}
      >
        &amp;
      </span>
      <span style={{ display: "block" }}>{content.brideName}</span>
    </h1>
  );
}

function CoverLabel({
  hasOrnament,
  align,
  light,
}: {
  hasOrnament: boolean;
  align: TextAlign;
  light?: boolean;
}) {
  return (
    <p
      style={{
        fontFamily: "var(--font-ornament)",
        fontSize: 12,
        letterSpacing: hasOrnament ? "0.32em" : "0.14em",
        textTransform: "uppercase",
        color: light ? "#FAF9F6" : "var(--accent)",
        opacity: light ? 0.85 : 1,
        margin: "0 0 28px",
        textAlign: align,
      }}
    >
      {hasOrnament ? "The Covenant" : "언약식"}
    </p>
  );
}

function CoverInner({
  content,
  variant,
  align,
  deco,
  hasOrnament,
}: {
  content: InvitationContent;
  variant: CoverVariant;
  align: TextAlign;
  deco: Deco;
  hasOrnament: boolean;
}) {
  const wide = useContext(WideContext);
  const dp = dateParts(content.ceremonyAt);
  const meta = `${dp.weekday} · ${dp.time} · ${content.world}`;
  const fullH = wide ? 720 : 600;

  const dateLine = (light?: boolean) => (
    <div style={{ textAlign: align, color: light ? "#FAF9F6" : "inherit" }}>
      <p
        style={{
          fontFamily: "var(--font-heading)",
          fontSize: 20,
          letterSpacing: "0.08em",
          margin: "0 0 4px",
        }}
      >
        {dp.y}.{dp.m}.{dp.d}
      </p>
      <p
        style={{
          margin: 0,
          fontSize: 13,
          color: light ? "#FAF9F6" : "var(--muted)",
          opacity: light ? 0.85 : 1,
        }}
      >
        {meta}
      </p>
    </div>
  );

  /* 풀 커버: 사진을 화면 가득 채우고 이름을 아래에 둔다 */
  if (variant === "fullbleed") {
    return (
      <div
        style={{
          position: "relative",
          isolation: "isolate",
          overflow: "hidden",
          minHeight: fullH,
          background: "#3A3C41",
          color: "#FAF9F6",
        }}
      >
        {content.coverImage && (
          <div
            aria-hidden
            className="ew-kenburns"
            style={{
              position: "absolute",
              inset: 0,
              zIndex: -1,
              background: `url("${content.coverImage}") ${objectPos(content, content.coverImage)} / cover`,
              ...zoomStyle(content, content.coverImage),
            }}
          />
        )}
        <div
          aria-hidden
          style={{ position: "absolute", inset: 0, background: "linear-gradient(to bottom, rgba(24,25,28,0.10) 0%, rgba(24,25,28,0.10) 35%, rgba(24,25,28,0.72) 100%)" }}
        />
        {deco && (
          <div
            aria-hidden
            style={{
              position: "absolute",
              inset: 14,
              border: "1px solid rgba(250,249,246,0.5)",
            }}
          />
        )}
        <div
          style={{
            position: "relative",
            minHeight: fullH,
            width: "100%",
            maxWidth: wide ? COLUMN_MAX : undefined,
            margin: "0 auto",
            padding: "40px 36px 52px",
            display: "flex",
            flexDirection: "column",
            justifyContent: "space-between",
          }}
        >
          <CoverLabel hasOrnament={hasOrnament} align={align} light />
          <div>
            <div style={{ color: "#FAF9F6" }}>
              <Names content={content} size={32} align={align} light />
            </div>
            <div
              aria-hidden
              style={{
                width: 28,
                height: 1,
                background: "#FAF9F6",
                opacity: 0.7,
                margin: align === "center" ? "24px auto" : "24px 0",
              }}
            />
            {dateLine(true)}
          </div>
        </div>
      </div>
    );
  }

  /* 타이포: 사진 없이 글자와 날짜 숫자가 주인공 */
  if (variant === "typo") {
    return (
      <CoverFrame deco={deco}>
        <div style={{ padding: "88px 32px 72px", textAlign: align }}>
          <CoverLabel hasOrnament={hasOrnament} align={align} />
          <Names content={content} size={36} align={align} />
          <div
            aria-hidden
            style={{
              width: 28,
              height: 1,
              background: "var(--accent)",
              margin: align === "center" ? "40px auto" : "40px 0",
            }}
          />
          <p
            style={{
              fontFamily: "var(--font-heading)",
              fontSize: 64,
              fontWeight: 400,
              lineHeight: 1,
              letterSpacing: "0.02em",
              color: "var(--accent)",
              margin: "0 0 12px",
            }}
          >
            {dp.m}.{dp.d}
          </p>
          <p style={{ margin: 0, fontSize: 13, color: "var(--muted)" }}>
            {dp.y} · {meta}
          </p>
        </div>
      </CoverFrame>
    );
  }

  /* 사진: 가운데 정렬은 사진을 먼저, 왼쪽 정렬은 이름을 먼저 */
  const photo = content.coverImage ? (
    <FramedImage
      content={content}
      src={content.coverImage}
      ratio={align === "center" ? "4 / 5" : "1 / 1"}
      style={{ display: "block" }}
    />
  ) : (
    <Placeholder ratio={align === "center" ? "4 / 5" : "1 / 1"} label="대표 사진" />
  );

  if (align === "left") {
    return (
      <CoverFrame deco={deco}>
        <div style={{ padding: "64px 28px 48px" }}>
          <CoverLabel hasOrnament={hasOrnament} align="left" />
          <Names content={content} size={38} align="left" />
          <div style={{ margin: "40px 0 28px" }}>{photo}</div>
          {dateLine()}
        </div>
      </CoverFrame>
    );
  }

  return (
    <CoverFrame deco={deco}>
      <div style={{ padding: "56px 28px 56px", textAlign: "center" }}>
        <CoverLabel hasOrnament={hasOrnament} align="center" />
        <div style={{ marginBottom: 36 }}>{photo}</div>
        <Names content={content} size={30} align="center" />
        <div
          aria-hidden
          style={{
            width: 28,
            height: 1,
            background: "var(--accent)",
            margin: "28px auto",
          }}
        />
        {dateLine()}
      </div>
    </CoverFrame>
  );
}

function Cover(props: {
  content: InvitationContent;
  variant: CoverVariant;
  align: TextAlign;
  deco: Deco;
  hasOrnament: boolean;
}) {
  const wide = useContext(WideContext);
  if (props.variant === "fullbleed" || !wide) return <CoverInner {...props} />;
  return (
    <div style={{ maxWidth: COLUMN_MAX, margin: "0 auto" }}>
      <CoverInner {...props} />
    </div>
  );
}

/* ---------- 본문 블록 ---------- */

function Intro({
  content,
  deco,
  align,
}: {
  content: InvitationContent;
  deco: Deco;
  align: TextAlign;
}) {
  return (
    <Section label="INVITATION" deco={deco} align={align}>
      <h3
        style={{
          fontFamily: "var(--font-heading)",
          fontSize: 22,
          fontWeight: 500,
          lineHeight: 1.55,
          margin: "0 0 24px",
          textWrap: "balance",
        }}
      >
        {content.title}
      </h3>
      <p style={{ margin: 0, fontSize: 15, lineHeight: 2, whiteSpace: "pre-line" }}>
        {content.introduction}
      </p>
    </Section>
  );
}

function DatePlace({
  content,
  deco,
  align,
}: {
  content: InvitationContent;
  deco: Deco;
  align: TextAlign;
}) {
  const dp = dateParts(content.ceremonyAt);
  const now = useNow();
  const dday = now ? ddayOf(content.ceremonyAt, now) : null;
  const rows: [string, string][] = [
    ["서버", content.world],
    ["장소", content.place],
    ["집합", content.meetingPlace],
  ];
  return (
    <Section label="DATE & PLACE" deco={deco} align={align}>
      <p
        style={{
          fontFamily: "var(--font-heading)",
          fontSize: 30,
          fontWeight: 400,
          lineHeight: 1.2,
          margin: "0 0 6px",
        }}
      >
        {dp.y}.{dp.m}.{dp.d}
      </p>
      <p style={{ margin: dday && dday.kind !== "past" ? "0 0 20px" : "0 0 32px", fontSize: 14, color: "var(--muted)" }}>
        {dp.weekday} {dp.time}
      </p>
      {dday && dday.kind !== "past" && (
        <p
          style={{
            margin: "0 0 32px",
            display: "flex",
            flexWrap: "wrap",
            alignItems: "baseline",
            justifyContent: align === "center" ? "center" : "flex-start",
            gap: "4px 12px",
          }}
        >
          <span
            style={{
              fontFamily: "var(--font-heading)",
              fontSize: 20,
              letterSpacing: "0.06em",
              color: "var(--accent)",
            }}
          >
            {dday.kind === "today" ? "D-DAY" : `D-${dday.days}`}
          </span>
          <span style={{ fontSize: 13, color: "var(--muted)" }}>
            {dday.kind === "today" ? "오늘이 예식일입니다" : `예식까지 ${dday.days}일 남았습니다`}
          </span>
        </p>
      )}
      <dl style={{ margin: 0, textAlign: "left" }}>
        {rows.map(([k, v]) => (
          <div
            key={k}
            style={{
              display: "grid",
              gridTemplateColumns: "48px 1fr",
              gap: 12,
              padding: "14px 0",
              borderTop: "1px solid var(--border)",
              fontSize: 15,
            }}
          >
            <dt style={{ color: "var(--muted)", margin: 0, fontSize: 13 }}>{k}</dt>
            <dd style={{ margin: 0 }}>{v}</dd>
          </div>
        ))}
      </dl>
      <p
        style={{
          margin: "8px 0 0",
          paddingTop: 16,
          borderTop: "1px solid var(--border)",
          fontSize: 14,
          lineHeight: 1.9,
          color: "var(--muted)",
          textAlign: "left",
        }}
      >
        {content.directions}
      </p>
    </Section>
  );
}

function Gallery({
  content,
  deco,
  align,
  layout,
}: {
  content: InvitationContent;
  deco: Deco;
  align: TextAlign;
  layout: GalleryLayout;
}) {
  const wide = useContext(WideContext);
  const count = Math.max(content.photos.length, layout === "stack" ? 3 : 4);
  const items = Array.from({ length: count }).map((_, i) => {
    const src = content.photos[i];
    const ratio = layout === "stack" ? "4 / 5" : "3 / 4";
    return src ? (
      <FramedImage
        key={i}
        className="ew-photo"
        content={content}
        src={src}
        ratio={ratio}
        style={layout === "strip" ? { flex: "0 0 72%", scrollSnapAlign: "start", width: "auto" } : undefined}
      />
    ) : (
      <Placeholder
        key={i}
        ratio={ratio}
        label="사진"
        style={
          layout === "strip" ? { flex: "0 0 72%", scrollSnapAlign: "start" } : undefined
        }
      />
    );
  });

  const container: CSSProperties =
    layout === "grid"
      ? {
          display: "grid",
          gridTemplateColumns: wide ? "repeat(3, 1fr)" : "1fr 1fr",
          gap: 8,
        }
      : layout === "stack"
        ? {
            display: "grid",
            gridTemplateColumns: wide ? "1fr 1fr" : "1fr",
            gap: 12,
          }
        : {
            display: "flex",
            gap: 8,
            overflowX: "auto",
            scrollSnapType: "x mandatory",
            margin: wide ? 0 : "0 -28px",
            padding: wide ? 0 : "0 28px",
          };

  return (
    <Section label="GALLERY" deco={deco} align={align} maxWide={960}>
      <div style={container}>{items}</div>
    </Section>
  );
}

function Rsvp({
  deco,
  align,
  onRsvp,
}: {
  deco: Deco;
  align: TextAlign;
  onRsvp?: RsvpHandler;
}) {
  const [status, setStatus] = useState<Attendance>("attending");
  const [name, setName] = useState("");
  const [world, setWorld] = useState("");
  const [companions, setCompanions] = useState(0);
  const [message, setMessage] = useState("");
  const [sending, setSending] = useState(false);
  const [error, setError] = useState("");
  const [sent, setSent] = useState(false);
  const options: [Attendance, string][] = [
    ["attending", "참석"],
    ["declined", "불참"],
    ["undecided", "미정"],
  ];
  const field: CSSProperties = {
    width: "100%",
    padding: "12px 0",
    border: 0,
    borderBottom: "1px solid var(--border)",
    background: "transparent",
    color: "var(--text)",
    fontSize: 15,
    fontFamily: "inherit",
    outline: "none",
    borderRadius: 0,
  };

  async function submit() {
    if (!onRsvp) {
      setSent(true);
      return;
    }
    if (!name.trim()) {
      setError("캐릭터명을 입력해 주세요.");
      return;
    }
    setSending(true);
    setError("");
    const failure = await onRsvp({
      guestName: name.trim(),
      world: world.trim(),
      attendanceStatus: status,
      companionCount: status === "attending" ? companions : 0,
      message: message.trim(),
    });
    setSending(false);
    if (failure) setError(failure);
    else setSent(true);
  }

  return (
    <Section label="RSVP" deco={deco} align={align}>
      {sent && onRsvp ? (
        <p style={{ margin: 0, fontSize: 15, textAlign: "center" }}>
          회신을 보냈습니다. 감사합니다.
        </p>
      ) : (
        <form
          onSubmit={(e) => {
            e.preventDefault();
            void submit();
          }}
          style={{ textAlign: "left" }}
        >
          <div style={{ display: "flex", gap: 8, marginBottom: 20 }}>
            {options.map(([value, label]) => {
              const on = status === value;
              return (
                <button
                  key={value}
                  type="button"
                  onClick={() => setStatus(value)}
                  aria-pressed={on}
                  style={{
                    flex: 1,
                    padding: "10px 0",
                    fontSize: 14,
                    cursor: "pointer",
                    border: "1px solid var(--accent)",
                    background: on ? "var(--accent)" : "transparent",
                    color: on ? "var(--bg)" : "var(--text)",
                    fontFamily: "inherit",
                  }}
                >
                  {label}
                </button>
              );
            })}
          </div>
          <input
            style={field}
            placeholder="캐릭터명"
            aria-label="캐릭터명"
            maxLength={50}
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
          <input
            style={field}
            placeholder="서버"
            aria-label="서버"
            maxLength={30}
            value={world}
            onChange={(e) => setWorld(e.target.value)}
          />
          {status === "attending" && (
            <label
              style={{
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                padding: "12px 0",
                borderBottom: "1px solid var(--border)",
                fontSize: 15,
              }}
            >
              함께 오는 인원
              <select
                value={companions}
                onChange={(e) => setCompanions(Number(e.target.value))}
                style={{
                  border: 0,
                  background: "transparent",
                  color: "var(--text)",
                  fontSize: 15,
                  fontFamily: "inherit",
                }}
              >
                {Array.from({ length: 11 }, (_, n) => (
                  <option key={n} value={n}>
                    {n === 0 ? "혼자" : `${n}명`}
                  </option>
                ))}
              </select>
            </label>
          )}
          <input
            style={{ ...field, marginBottom: 24 }}
            placeholder="전달 사항"
            aria-label="전달 사항"
            maxLength={500}
            value={message}
            onChange={(e) => setMessage(e.target.value)}
          />
          <button
            type="submit"
            disabled={sending}
            style={{
              width: "100%",
              padding: "14px 0",
              border: 0,
              cursor: "pointer",
              background: "var(--text)",
              color: "var(--bg)",
              fontSize: 15,
              fontFamily: "inherit",
              opacity: sending ? 0.6 : 1,
            }}
          >
            {sending ? "보내는 중…" : "회신 보내기"}
          </button>
          <p style={{ margin: "14px 0 0", fontSize: 12, lineHeight: 1.7, color: "var(--muted)" }}>
            보내는 이름과 내용은 신랑·신부와 함께 준비하는 분께 전달됩니다.{" "}
            <a href="/privacy" target="_blank" rel="noopener noreferrer" style={{ color: "inherit", textDecoration: "underline" }}>
              개인정보 처리방침
            </a>
          </p>
          {error && (
            <p role="alert" style={{ margin: "12px 0 0", fontSize: 13, color: "var(--text)" }}>
              {error}
            </p>
          )}
          {sent && !onRsvp && (
            <p style={{ margin: "12px 0 0", fontSize: 13, color: "var(--muted)" }}>
              미리보기에서는 실제로 전송되지 않습니다.
            </p>
          )}
        </form>
      )}
    </Section>
  );
}

const SAMPLE_GUESTBOOK = [
  { name: "하객 캐릭터 A", text: "두 분의 앞날을 진심으로 축하드립니다." },
  { name: "하객 캐릭터 B", text: "행복하게 지내세요. 그날 뵙겠습니다." },
];

function Guestbook({
  deco,
  align,
  api,
}: {
  deco: Deco;
  align: TextAlign;
  api?: GuestbookApi;
}) {
  const [name, setName] = useState("");
  const [world, setWorld] = useState("");
  const [content, setContent] = useState("");
  const [sending, setSending] = useState(false);
  const [error, setError] = useState("");
  // 신고: 어떤 글의 신고 칸이 열려 있는지, 신고를 마친 글, 사유
  const [reportingId, setReportingId] = useState<number | null>(null);
  const [reportedIds, setReportedIds] = useState<number[]>([]);
  const [reportReason, setReportReason] = useState("abuse");
  const [reportError, setReportError] = useState("");

  const entries = api
    ? api.entries.map((e, i) => ({
        id: e.id,
        key: `${i}-${e.createdAt ?? ""}`,
        name: e.world ? `${e.authorName} · ${e.world}` : e.authorName,
        text: e.content,
      }))
    : SAMPLE_GUESTBOOK.map((e) => ({ id: undefined, key: e.name, name: e.name, text: e.text }));

  const field: CSSProperties = {
    width: "100%",
    padding: "12px 0",
    border: 0,
    borderBottom: "1px solid var(--border)",
    background: "transparent",
    color: "var(--text)",
    fontSize: 15,
    fontFamily: "inherit",
    outline: "none",
    borderRadius: 0,
  };

  async function submit() {
    if (!api) return;
    if (!name.trim() || !content.trim()) {
      setError("캐릭터명과 내용을 입력해 주세요.");
      return;
    }
    setSending(true);
    setError("");
    const failure = await api.onSubmit({ authorName: name.trim(), world: world.trim(), content: content.trim() });
    setSending(false);
    if (failure) {
      setError(failure);
    } else {
      setContent("");
    }
  }

  async function sendReport(entryId: number) {
    if (!api?.onReport) return;
    setReportError("");
    const failure = await api.onReport(entryId, reportReason);
    if (failure) {
      setReportError(failure);
      return;
    }
    setReportedIds((ids) => [...ids, entryId]);
    setReportingId(null);
  }

  return (
    <Section label="GUESTBOOK" deco={deco} align={align}>
      {api && (
        <form
          onSubmit={(e) => {
            e.preventDefault();
            void submit();
          }}
          style={{ textAlign: "left", marginBottom: 28 }}
        >
          <div style={{ display: "flex", gap: 16 }}>
            <input
              style={field}
              placeholder="캐릭터명"
              aria-label="캐릭터명"
              maxLength={50}
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
            <input
              style={field}
              placeholder="서버"
              aria-label="서버"
              maxLength={30}
              value={world}
              onChange={(e) => setWorld(e.target.value)}
            />
          </div>
          <textarea
            style={{ ...field, resize: "none", marginBottom: 20, lineHeight: 1.7 }}
            rows={3}
            placeholder="축하의 말을 남겨 주세요"
            aria-label="방명록 내용"
            maxLength={300}
            value={content}
            onChange={(e) => setContent(e.target.value)}
          />
          <button
            type="submit"
            disabled={sending}
            style={{
              width: "100%",
              padding: "14px 0",
              border: 0,
              cursor: "pointer",
              background: "var(--text)",
              color: "var(--bg)",
              fontSize: 15,
              fontFamily: "inherit",
              opacity: sending ? 0.6 : 1,
            }}
          >
            {sending ? "남기는 중…" : "방명록 남기기"}
          </button>
          <p style={{ margin: "14px 0 0", fontSize: 12, lineHeight: 1.7, color: "var(--muted)" }}>
            남긴 이름과 내용은 청첩장을 보는 모든 분께 공개됩니다.{" "}
            <a href="/privacy" target="_blank" rel="noopener noreferrer" style={{ color: "inherit", textDecoration: "underline" }}>
              개인정보 처리방침
            </a>
          </p>
          {error && (
            <p role="alert" style={{ margin: "12px 0 0", fontSize: 13, color: "var(--text)" }}>
              {error}
            </p>
          )}
        </form>
      )}
      {api && entries.length === 0 ? (
        <p style={{ margin: 0, fontSize: 14, color: "var(--muted)" }}>첫 번째 방명록을 남겨 주세요.</p>
      ) : (
        <ul style={{ listStyle: "none", margin: 0, padding: 0, textAlign: "left" }}>
          {entries.map((e) => (
            <li
              key={e.key}
              style={{
                padding: "14px 0",
                borderBottom: "1px solid var(--border)",
                fontSize: 14,
              }}
            >
              <strong style={{ fontWeight: 600 }}>{e.name}</strong>
              <p style={{ margin: "4px 0 0", color: "var(--muted)", whiteSpace: "pre-wrap" }}>{e.text}</p>
              {api?.onReport && e.id !== undefined && (
                <div style={{ marginTop: 6, fontSize: 12, color: "var(--muted)" }}>
                  {reportedIds.includes(e.id) ? (
                    <span>신고를 받았습니다.</span>
                  ) : reportingId === e.id ? (
                    <span style={{ display: "inline-flex", flexWrap: "wrap", gap: 12, alignItems: "center" }}>
                      <select
                        aria-label="신고 사유"
                        value={reportReason}
                        onChange={(ev) => setReportReason(ev.target.value)}
                        style={{ fontSize: 12, fontFamily: "inherit", background: "transparent", color: "inherit" }}
                      >
                        <option value="abuse">욕설·비방</option>
                        <option value="spam">광고·도배</option>
                        <option value="privacy">개인정보 노출</option>
                        <option value="other">기타</option>
                      </select>
                      <button
                        type="button"
                        onClick={() => void sendReport(e.id as number)}
                        style={{ border: 0, background: "none", padding: 0, color: "inherit", textDecoration: "underline", cursor: "pointer", fontFamily: "inherit", fontSize: 12 }}
                      >
                        신고하기
                      </button>
                      <button
                        type="button"
                        onClick={() => setReportingId(null)}
                        style={{ border: 0, background: "none", padding: 0, color: "inherit", cursor: "pointer", fontFamily: "inherit", fontSize: 12 }}
                      >
                        취소
                      </button>
                      {reportError && <span role="alert">{reportError}</span>}
                    </span>
                  ) : (
                    <button
                      type="button"
                      onClick={() => {
                        setReportingId(e.id as number);
                        setReportError("");
                      }}
                      style={{ border: 0, background: "none", padding: 0, color: "inherit", textDecoration: "underline", cursor: "pointer", fontFamily: "inherit", fontSize: 12 }}
                    >
                      신고
                    </button>
                  )}
                </div>
              )}
            </li>
          ))}
        </ul>
      )}
    </Section>
  );
}
