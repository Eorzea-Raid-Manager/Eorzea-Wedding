// 청첩장 템플릿 시스템의 타입 정의.
// 템플릿은 코드가 아니라 설정 데이터(TemplateConfig)로 관리하고, 렌더러는 하나만 둔다.

export type BlockType =
  | "cover"
  | "intro"
  | "datePlace"
  | "gallery"
  | "rsvp"
  | "guestbook";

export type DecorationSet = "frame" | "line" | "paper" | "corner" | "rule";

/** 커버 구성. photo: 사진 위에 이름, fullbleed: 사진을 가득 채움, typo: 사진 없이 글자 중심 */
export type CoverVariant = "photo" | "fullbleed" | "typo";

/** 갤러리 구성. grid: 2열, stack: 1열 큰 사진, strip: 가로로 넘기기 */
export type GalleryLayout = "grid" | "stack" | "strip";

export type TextAlign = "center" | "left";

export type ThemePresetId =
  | "champagne"
  | "mono"
  | "rose"
  | "beige"
  | "charcoal"
  | "sage";

export type FontChoiceId = "serif_a" | "serif_b" | "serif_c";

export interface TemplateBlock {
  type: BlockType;
  /** 블록의 구성 변형. 템플릿마다 고정되어 있고 사용자는 바꿀 수 없다. */
  variant?: CoverVariant | GalleryLayout;
}

export interface TemplateConfig {
  id: string;
  name: string;
  description: string;
  /** 샘플 목록에 표시하는 스타일 키워드. 필터에도 쓴다. */
  tags: string[];
  /** 사진 없이 쓸 수 있는 샘플인지 */
  photoless: boolean;
  align: TextAlign;
  blocks: TemplateBlock[];
  decorationSet: DecorationSet;
  defaultPreset: ThemePresetId;
  defaultFont: FontChoiceId;
}

export interface ThemeTokens {
  background: string;
  accent: string;
  text: string;
  muted: string;
  border: string;
}

export interface FontTokens {
  heading: string;
  body: string;
  ornament: string | null;
}

/** 사용자가 고를 수 있는 값은 이 세 가지뿐이다 (허용 목록으로 검증). */
export interface InvitationCustomization {
  themePreset: ThemePresetId;
  fontChoice: FontChoiceId;
  decorationOn: boolean;
}

/** 사용자가 채우는 내용. */
export interface InvitationContent {
  title: string;
  groomName: string;
  brideName: string;
  world: string;
  /** ISO 8601 (예: 2027-04-17T20:00:00+09:00) */
  ceremonyAt: string;
  place: string;
  meetingPlace: string;
  directions: string;
  introduction: string;
  message: string;
  coverImage?: string;
  photos: string[];
  /** 사진마다 틀 안에서 보여 줄 중심점(%)과 확대 비율. 사진 주소를 키로 쓴다. 없으면 가운데. */
  focus?: Record<string, FocusPoint>;
}

export interface FocusPoint {
  x: number;
  y: number;
  /** 확대 비율(%). 100~300, 없으면 100 */
  zoom?: number;
}
