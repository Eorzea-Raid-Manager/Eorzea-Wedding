import { sceneUri, type SceneKind } from "./sampleArt";
import type { InvitationContent, ThemeTokens } from "./types";

export const SAMPLE_CONTENT: InvitationContent = {
  title: "두 사람의 언약식에 초대합니다",
  groomName: "신랑 캐릭터",
  brideName: "신부 캐릭터",
  world: "서버 이름",
  ceremonyAt: "2027-04-17T20:00:00+09:00",
  place: "예식 장소 (게임 내 위치)",
  meetingPlace: "집합 장소 (게임 내 위치)",
  directions: "집합 장소에서 함께 이동합니다. 시작 10분 전까지 모여 주세요.",
  introduction:
    "오랜 시간 같은 길을 걸어온 두 사람이 언약을 맺으려 합니다. 함께 자리해 축하해 주시면 더없이 기쁘겠습니다.",
  message: "참석 여부를 알려 주시면 준비에 큰 도움이 됩니다.",
  photos: [],
};

// 템플릿마다 다른 장면 순서를 써서 샘플이 서로 달라 보이게 한다.
const SCENES: Record<string, SceneKind[]> = {
  classic: ["hills", "sea", "forest", "field"],
  minimal: ["sea", "hills", "field", "forest"],
  letter: ["field", "hills", "sea", "forest"],
  photo: ["hills", "forest", "sea", "field"],
  spring: ["field", "hills", "forest", "sea"],
  night: ["moon", "hills", "moon", "forest"],
  forest: ["forest", "hills", "field", "sea"],
};

export function sampleContentFor(
  templateId: string,
  tokens: ThemeTokens,
): InvitationContent {
  const kinds = SCENES[templateId] ?? ["hills", "sea", "forest", "field"];
  const photos = kinds.map((k) => sceneUri(k, tokens));
  return { ...SAMPLE_CONTENT, coverImage: photos[0], photos };
}
