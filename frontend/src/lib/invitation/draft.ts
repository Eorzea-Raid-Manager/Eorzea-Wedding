import type { EditableFields } from "@/app/preview/ContentPanel";
import { introOf, motionOf, musicOf, type IntroStyleId, type MotionStyleId, type MusicTrackId } from "./effects";
import { THEME_PRESETS } from "./presets";
import { hasTemplate } from "./templates";
import type { FontChoiceId, ThemePresetId } from "./types";

/**
 * 로그인 전에 샘플을 만져 본 내용을 이 브라우저에만 잠깐 남긴다.
 * 서버로 보내지 않는다. 사진은 브라우저 안 임시 주소라서 남기지 않는다.
 */
const KEY = "ew-preview-draft";

export type Draft = {
  templateId: string;
  preset?: ThemePresetId;
  font?: FontChoiceId;
  decorationOn: boolean;
  intro: IntroStyleId;
  motion: MotionStyleId;
  music: MusicTrackId;
  fields: Partial<EditableFields>;
};

const FIELD_KEYS: (keyof EditableFields)[] = [
  "title",
  "groomName",
  "brideName",
  "world",
  "ceremonyAt",
  "place",
  "meetingPlace",
  "directions",
  "introduction",
];

export function saveDraft(draft: Draft): void {
  try {
    localStorage.setItem(KEY, JSON.stringify(draft));
  } catch {
    // 저장 공간이 막혀 있어도 화면은 그대로 쓴다.
  }
}

export function clearDraft(): void {
  try {
    localStorage.removeItem(KEY);
  } catch {
    // 무시
  }
}

/** 저장된 임시 내용을 읽는다. 다른 샘플의 것이거나 깨졌으면 null. */
export function loadDraft(templateId: string): Draft | null {
  try {
    const raw = localStorage.getItem(KEY);
    if (!raw) return null;
    const v = JSON.parse(raw) as Partial<Draft> | null;
    if (!v || typeof v !== "object" || v.templateId !== templateId || !hasTemplate(templateId)) return null;
    const fields: Partial<EditableFields> = {};
    for (const k of FIELD_KEYS) {
      const x = v.fields?.[k];
      if (typeof x === "string") fields[k] = x;
    }
    return {
      templateId,
      preset: v.preset && v.preset in THEME_PRESETS ? v.preset : undefined,
      font: v.font && ["serif_a", "serif_b", "serif_c", "serif_d"].includes(v.font) ? v.font : undefined,
      decorationOn: typeof v.decorationOn === "boolean" ? v.decorationOn : true,
      intro: introOf(v.intro),
      motion: motionOf(v.motion),
      music: musicOf(v.music),
      fields,
    };
  } catch {
    return null;
  }
}
