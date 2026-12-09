// 청첩장의 연출 목록. 서버의 InvitationOptions.INTRO_STYLES / MOTION_STYLES 와 같은 값을 유지한다.

export const INTRO_STYLES = {
  none: { label: "없음", description: "첫 화면 없이 바로 청첩장을 보여 줍니다." },
  veil: { label: "베일", description: "이름과 날짜가 안개가 걷히듯 떠오른 뒤 사라집니다." },
  curtain: { label: "커튼", description: "가운데에서 양옆으로 천천히 열립니다." },
  letter: { label: "봉인 편지", description: "두 사람의 이니셜 봉인을 하객이 눌러야 열립니다." },
  frame: { label: "금테 액자", description: "가는 테두리가 그려진 뒤 이름이 나타납니다." },
} as const;

export const MOTION_STYLES = {
  none: { label: "없음", description: "연출 없이 모두 바로 보입니다." },
  rise: { label: "떠오르기", description: "글과 사진이 아래에서 차례로 떠오릅니다." },
  fade: { label: "은은하게", description: "흐릿했던 글이 선명해지며 나타납니다." },
  slide: { label: "번갈아", description: "섹션마다 왼쪽과 오른쪽에서 번갈아 들어옵니다." },
  unveil: { label: "걷어 올리기", description: "가려 둔 글이 아래에서 위로 드러납니다." },
} as const;

export type IntroStyleId = keyof typeof INTRO_STYLES;
export type MotionStyleId = keyof typeof MOTION_STYLES;

export const INTRO_STYLE_IDS = Object.keys(INTRO_STYLES) as IntroStyleId[];
export const MOTION_STYLE_IDS = Object.keys(MOTION_STYLES) as MotionStyleId[];

export const DEFAULT_INTRO: IntroStyleId = "veil";
export const DEFAULT_MOTION: MotionStyleId = "rise";

export function introOf(value: string | null | undefined): IntroStyleId {
  return value && value in INTRO_STYLES ? (value as IntroStyleId) : DEFAULT_INTRO;
}

export function motionOf(value: string | null | undefined): MotionStyleId {
  return value && value in MOTION_STYLES ? (value as MotionStyleId) : DEFAULT_MOTION;
}
