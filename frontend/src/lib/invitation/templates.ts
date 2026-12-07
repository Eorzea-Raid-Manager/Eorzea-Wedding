import type { TemplateBlock, TemplateConfig } from "./types";

// 템플릿은 설정 데이터다. 새 샘플은 이 배열에 항목을 추가하는 것으로 끝난다.
// 사진 없이 쓸 수 있는 샘플(photoless)은 갤러리 블록을 두지 않는다.

const b = (type: TemplateBlock["type"], variant?: TemplateBlock["variant"]): TemplateBlock =>
  variant ? { type, variant } : { type };

export const TEMPLATES: TemplateConfig[] = [
  {
    id: "classic",
    name: "클래식",
    description: "테두리 장식이 있는 정돈된 구성",
    tags: ["클래식", "테두리"],
    photoless: false,
    align: "center",
    blocks: [
      b("cover", "photo"),
      b("intro"),
      b("datePlace"),
      b("gallery", "grid"),
      b("rsvp"),
      b("guestbook"),
    ],
    decorationSet: "frame",
    defaultPreset: "champagne",
    defaultFont: "serif_a",
  },
  {
    id: "minimal",
    name: "미니멀",
    description: "여백 중심, 정보를 먼저 보여주는 구성",
    tags: ["미니멀", "여백"],
    photoless: false,
    align: "left",
    blocks: [
      b("cover", "photo"),
      b("datePlace"),
      b("intro"),
      b("gallery", "grid"),
      b("rsvp"),
      b("guestbook"),
    ],
    decorationSet: "line",
    defaultPreset: "mono",
    defaultFont: "serif_b",
  },
  {
    id: "letter",
    name: "편지",
    description: "손으로 쓴 편지와 수첩 같은 구성",
    tags: ["편지", "수첩"],
    photoless: false,
    align: "center",
    blocks: [
      b("cover", "photo"),
      b("intro"),
      b("datePlace"),
      b("rsvp"),
      b("gallery", "grid"),
      b("guestbook"),
    ],
    decorationSet: "paper",
    defaultPreset: "beige",
    defaultFont: "serif_c",
  },
  {
    id: "photo",
    name: "포토 에디션",
    description: "대표 사진을 화면 가득 보여주는 구성",
    tags: ["사진 중심", "풀 커버"],
    photoless: false,
    align: "left",
    blocks: [
      b("cover", "fullbleed"),
      b("intro"),
      b("gallery", "stack"),
      b("datePlace"),
      b("rsvp"),
      b("guestbook"),
    ],
    decorationSet: "line",
    defaultPreset: "champagne",
    defaultFont: "serif_a",
  },
  {
    id: "spring",
    name: "봄바람",
    description: "로즈 색과 가로 갤러리의 가벼운 봄 분위기",
    tags: ["자연·계절", "가로 갤러리"],
    photoless: false,
    align: "center",
    blocks: [
      b("cover", "fullbleed"),
      b("datePlace"),
      b("gallery", "strip"),
      b("intro"),
      b("rsvp"),
      b("guestbook"),
    ],
    decorationSet: "corner",
    defaultPreset: "rose",
    defaultFont: "serif_b",
  },
  {
    id: "typo-note",
    name: "타이포 노트",
    description: "사진 없이 글자만으로 완성하는 구성",
    tags: ["사진 없음", "타이포"],
    photoless: true,
    align: "left",
    blocks: [
      b("cover", "typo"),
      b("intro"),
      b("datePlace"),
      b("rsvp"),
      b("guestbook"),
    ],
    decorationSet: "line",
    defaultPreset: "mono",
    defaultFont: "serif_b",
  },
  {
    id: "typo-gold",
    name: "골드 타이포",
    description: "사진 없이 이중선 장식으로 격식을 갖춘 구성",
    tags: ["사진 없음", "클래식"],
    photoless: true,
    align: "center",
    blocks: [
      b("cover", "typo"),
      b("intro"),
      b("datePlace"),
      b("rsvp"),
      b("guestbook"),
    ],
    decorationSet: "rule",
    defaultPreset: "champagne",
    defaultFont: "serif_c",
  },
  {
    id: "night",
    name: "나이트",
    description: "딥 차콜 바탕의 차분한 구성",
    tags: ["어두운 톤", "사진 중심"],
    photoless: false,
    align: "center",
    blocks: [
      b("cover", "photo"),
      b("intro"),
      b("datePlace"),
      b("gallery", "stack"),
      b("rsvp"),
      b("guestbook"),
    ],
    decorationSet: "corner",
    defaultPreset: "charcoal",
    defaultFont: "serif_c",
  },
  {
    id: "midnight-typo",
    name: "미드나이트 타이포",
    description: "어두운 바탕에 글자만으로 만드는 구성",
    tags: ["어두운 톤", "사진 없음"],
    photoless: true,
    align: "left",
    blocks: [
      b("cover", "typo"),
      b("datePlace"),
      b("intro"),
      b("rsvp"),
      b("guestbook"),
    ],
    decorationSet: "rule",
    defaultPreset: "charcoal",
    defaultFont: "serif_a",
  },
  {
    id: "forest",
    name: "숲길",
    description: "세이지 색의 부드러운 자연 분위기",
    tags: ["자연·계절", "사진 중심"],
    photoless: false,
    align: "left",
    blocks: [
      b("cover", "photo"),
      b("intro"),
      b("gallery", "strip"),
      b("datePlace"),
      b("rsvp"),
      b("guestbook"),
    ],
    decorationSet: "paper",
    defaultPreset: "sage",
    defaultFont: "serif_a",
  },
];

export const TEMPLATE_TAGS: string[] = Array.from(
  new Set(TEMPLATES.flatMap((t) => t.tags)),
);

export function getTemplate(id: string): TemplateConfig {
  return TEMPLATES.find((t) => t.id === id) ?? TEMPLATES[0];
}

export function hasTemplate(id: string): boolean {
  return TEMPLATES.some((t) => t.id === id);
}
