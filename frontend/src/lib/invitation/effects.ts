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

/**
 * 배경음악. 파일은 public/music/{id}.mp3, 서버의 InvitationOptions.MUSIC_TRACKS 와 같은 값을 유지한다.
 * title 은 영어 곡명, note 는 하객에게 잠깐 보여 주는 한 줄 소개이고 mood 는 편집 화면의 설명이다.
 */
export const MUSIC_TRACKS = {
  none: { title: "", label: "없음", mood: "음악 없이 조용히 보여 줍니다.", note: "" },
  orchestral: {
    title: "Covenant of Light",
    label: "오케스트라 서사",
    mood: "현악과 하프, 호른이 이끄는 웅장하고 따뜻한 곡. 가장 무난하고 격식 있는 분위기.",
    note: "빛 아래에서 맺는 약속을 담은 곡입니다.",
  },
  folk: {
    title: "Hearth and Home",
    label: "어쿠스틱 기타 포크",
    mood: "기타와 플루트의 아늑한 곡. 친구와 지인 중심의 소박하고 편안한 분위기.",
    note: "벽난로 곁처럼 포근한 곡입니다.",
  },
  piano: {
    title: "Vow",
    label: "피아노 발라드",
    mood: "피아노 한 대로 담백하게 흐르는 곡. 조용하고 깔끔한 분위기.",
    note: "서약의 순간처럼 차분한 곡입니다.",
  },
  ambient: {
    title: "Under the Starlit Sky",
    label: "몽환적 앰비언트",
    mood: "별빛이 번지는 듯한 신비로운 곡. 밤 분위기와 어두운 색 조합에 잘 어울립니다.",
    note: "별빛 아래를 걷는 듯한 곡입니다.",
  },
  waltz: {
    title: "Dance in the Garden",
    label: "경쾌한 축하 왈츠",
    mood: "밝고 경쾌한 3박자 곡. 봄과 밝은 색 조합에 잘 어울리는 가장 활기찬 분위기.",
    note: "정원에서 춤추는 듯한 경쾌한 곡입니다.",
  },
} as const;

export type MusicTrackId = keyof typeof MUSIC_TRACKS;
export const MUSIC_TRACK_IDS = Object.keys(MUSIC_TRACKS) as MusicTrackId[];
export const DEFAULT_MUSIC: MusicTrackId = "none";

export function musicOf(value: string | null | undefined): MusicTrackId {
  return value && value in MUSIC_TRACKS ? (value as MusicTrackId) : DEFAULT_MUSIC;
}

export const musicSrc = (id: MusicTrackId) => `/music/${id}.mp3`;
