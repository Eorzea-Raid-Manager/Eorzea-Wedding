// 샘플 미리보기용 이미지. 게임 이미지나 사진을 쓰지 않고, 색 프리셋에서 뽑은 색으로
// 평면 도형만 겹쳐 그린다. 실제 청첩장에서는 사용자가 올린 사진으로 바뀐다.
import type { ThemeTokens } from "./types";

export type SceneKind = "hills" | "sea" | "forest" | "moon" | "field";

function toRgb(hex: string): [number, number, number] {
  const h = hex.replace("#", "");
  return [
    parseInt(h.slice(0, 2), 16),
    parseInt(h.slice(2, 4), 16),
    parseInt(h.slice(4, 6), 16),
  ];
}

function mix(a: string, b: string, t: number): string {
  const [ar, ag, ab] = toRgb(a);
  const [br, bg, bb] = toRgb(b);
  const c = (x: number, y: number) =>
    Math.round(x + (y - x) * t)
      .toString(16)
      .padStart(2, "0");
  return `#${c(ar, br)}${c(ag, bg)}${c(ab, bb)}`;
}

function isDark(hex: string): boolean {
  const [r, g, b] = toRgb(hex);
  return (0.299 * r + 0.587 * g + 0.114 * b) / 255 < 0.45;
}

function palette(t: ThemeTokens) {
  const dark = isDark(t.background);
  const sky = t.border;
  return {
    dark,
    sky,
    sun: t.accent,
    far: mix(sky, t.accent, dark ? 0.25 : 0.4),
    mid: mix(sky, t.muted, dark ? 0.35 : 0.55),
    near: dark ? mix(t.background, "#000000", 0.45) : mix(t.text, sky, 0.2),
  };
}

const STARS: [number, number, number][] = [
  [120, 140, 2.4],
  [260, 90, 1.8],
  [330, 230, 2],
  [90, 330, 1.6],
  [430, 120, 1.8],
  [640, 150, 2.2],
  [700, 270, 1.6],
  [560, 60, 1.6],
  [200, 260, 1.4],
];

function trees(base: number, color: string, h: number, step: number, shift: number) {
  let out = "";
  for (let x = -40 + shift; x < 840; x += step) {
    const hh = h + ((x * 7) % 5) * 14;
    out += `<polygon points="${x},${base} ${x + step / 2},${base - hh} ${x + step},${base}" fill="${color}"/>`;
  }
  return out;
}

export function sceneSvg(kind: SceneKind, t: ThemeTokens): string {
  const p = palette(t);
  let body = `<rect width="800" height="1000" fill="${p.sky}"/>`;

  if (kind === "hills") {
    body += `<circle cx="540" cy="380" r="92" fill="${p.sun}"/>
<path d="M0 650 Q200 540 420 620 T800 580 V1000 H0Z" fill="${p.far}"/>
<path d="M0 750 Q260 650 520 740 T800 710 V1000 H0Z" fill="${p.mid}"/>
<path d="M0 870 Q300 790 600 860 T800 840 V1000 H0Z" fill="${p.near}"/>`;
  } else if (kind === "sea") {
    body += `<circle cx="400" cy="500" r="120" fill="${p.sun}"/>
<rect y="620" width="800" height="380" fill="${p.mid}"/>
<rect x="250" y="650" width="300" height="10" fill="${p.sun}"/>
<rect x="300" y="690" width="200" height="8" fill="${p.sun}"/>
<rect x="340" y="725" width="120" height="6" fill="${p.sun}"/>
<path d="M0 900 Q400 840 800 900 V1000 H0Z" fill="${p.near}"/>`;
  } else if (kind === "forest") {
    body += `<circle cx="250" cy="300" r="70" fill="${p.sun}"/>
${trees(720, p.far, 180, 90, 0)}
${trees(800, p.mid, 230, 110, 30)}
<rect y="780" width="800" height="220" fill="${p.near}"/>
${trees(1000, p.near, 330, 150, 10)}`;
  } else if (kind === "moon") {
    const stars = STARS.map(
      ([x, y, r]) => `<circle cx="${x}" cy="${y}" r="${r}" fill="${p.sun}"/>`,
    ).join("");
    body += `${stars}
<circle cx="560" cy="330" r="78" fill="${p.sun}"/>
<circle cx="592" cy="312" r="70" fill="${p.sky}"/>
<path d="M0 700 Q220 610 460 690 T800 660 V1000 H0Z" fill="${p.mid}"/>
<path d="M0 840 Q300 760 560 830 T800 810 V1000 H0Z" fill="${p.near}"/>`;
  } else {
    body += `<circle cx="600" cy="300" r="64" fill="${p.sun}"/>
<rect y="560" width="800" height="440" fill="${p.far}"/>
<path d="M0 640 L800 600 V700 L0 760Z" fill="${p.mid}"/>
<path d="M0 780 L800 720 V840 L0 920Z" fill="${p.near}" opacity="0.9"/>
<path d="M0 940 L800 860 V1000 H0Z" fill="${p.mid}"/>`;
  }
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 800 1000" preserveAspectRatio="xMidYMid slice">${body}</svg>`;
}

export function sceneUri(kind: SceneKind, t: ThemeTokens): string {
  return `data:image/svg+xml;utf8,${encodeURIComponent(sceneSvg(kind, t))}`;
}
