"use client";

import Link from "next/link";
import { useEffect, useMemo, useRef, useState } from "react";
import InvitationRenderer from "@/components/invitation/InvitationRenderer";
import { THEME_PRESETS } from "@/lib/invitation/presets";
import { useAuth } from "@/lib/auth/AuthProvider";
import { saveInvitation, type SavedInvitation } from "@/lib/wedding/api";
import { SAMPLE_CONTENT, sampleContentFor } from "@/lib/invitation/sample";
import { TEMPLATES, getTemplate } from "@/lib/invitation/templates";
import type { FontChoiceId, ThemePresetId } from "@/lib/invitation/types";
import ContentPanel, { type EditableFields, type Uploads } from "./ContentPanel";
import DesignPanel from "./DesignPanel";
import DeviceStage, { type DeviceId } from "./DeviceStage";
import SharePanel from "./SharePanel";
import { INK, MUTED, solidButton } from "./ui";

type Tab = "content" | "design" | "share";
const TABS: [Tab, string][] = [
  ["content", "내용"],
  ["design", "디자인"],
  ["share", "공유"],
];

function initialFields(saved: SavedInvitation | null): EditableFields {
  const c = SAMPLE_CONTENT;
  const s = saved?.content ?? {};
  return {
    title: saved?.title ?? c.title,
    groomName: s.groomName ?? c.groomName,
    brideName: s.brideName ?? c.brideName,
    world: s.world ?? c.world,
    ceremonyAt: s.ceremonyAt ?? c.ceremonyAt,
    place: s.place ?? c.place,
    meetingPlace: s.meetingPlace ?? c.meetingPlace,
    directions: s.directions ?? c.directions,
    introduction: saved?.introduction ?? c.introduction,
  };
}

/** 지금 쓰는 사진의 중심점만 보낸다. (빠진 사진의 값은 버린다) */
function usedFocus(u: Uploads): Record<string, { x: number; y: number; zoom?: number }> {
  const used = new Set([...(u.cover ? [u.cover] : []), ...u.photos]);
  return Object.fromEntries(Object.entries(u.focus).filter(([k]) => used.has(k)));
}

function savedPreset(saved: SavedInvitation | null, fallback: ThemePresetId): ThemePresetId {
  return saved && saved.themePreset in THEME_PRESETS ? (saved.themePreset as ThemePresetId) : fallback;
}

export default function PreviewClient({
  initialTemplateId,
  weddingId,
  saved = null,
}: {
  initialTemplateId: string;
  /** 있으면 내 웨딩을 편집하는 화면이고, 없으면 로그인 없이 보는 샘플 미리보기다. */
  weddingId?: number;
  saved?: SavedInvitation | null;
}) {
  const { user } = useAuth();
  const [tab, setTab] = useState<Tab>("content");
  const [device, setDevice] = useState<DeviceId>("mobile");

  const [templateId, setTemplateId] = useState(initialTemplateId);
  const template = getTemplate(templateId);
  const [preset, setPreset] = useState<ThemePresetId>(savedPreset(saved, template.defaultPreset));
  const [font, setFont] = useState<FontChoiceId>(
    saved && ["serif_a", "serif_b", "serif_c"].includes(saved.fontChoice) ? (saved.fontChoice as FontChoiceId) : template.defaultFont,
  );
  const [decorationOn, setDecorationOn] = useState(saved?.decorationOn ?? true);

  const [fields, setFields] = useState<EditableFields>(() => initialFields(saved));
  const [invitation, setInvitation] = useState<SavedInvitation | null>(saved);
  const [saving, setSaving] = useState(false);
  const [notice, setNotice] = useState<{ text: string; error: boolean } | null>(null);
  const [uploads, setUploads] = useState<Uploads>({
    cover: saved?.content?.coverImage ?? null,
    photos: saved?.content?.photos ?? [],
    focus: saved?.content?.focus ?? {},
  });

  // 화면을 떠날 때 임시 주소를 정리한다.
  const latest = useRef(uploads);
  useEffect(() => {
    latest.current = uploads;
  }, [uploads]);
  useEffect(() => {
    return () => {
      const u = latest.current;
      if (u.cover) URL.revokeObjectURL(u.cover);
      u.photos.forEach((p) => URL.revokeObjectURL(p));
    };
  }, []);

  const content = useMemo(() => {
    const art = sampleContentFor(template.id, THEME_PRESETS[preset].tokens);
    return {
      ...art,
      ...fields,
      coverImage: uploads.cover ?? art.coverImage,
      photos: uploads.photos.length ? uploads.photos : art.photos,
      focus: uploads.focus,
    };
  }, [template.id, preset, fields, uploads]);

  async function save() {
    if (weddingId === undefined || saving) return;
    setSaving(true);
    setNotice(null);
    const res = await saveInvitation(weddingId, {
      templateId,
      themePreset: preset,
      fontChoice: font,
      decorationOn,
      title: fields.title,
      introduction: fields.introduction,
      content: {
        groomName: fields.groomName,
        brideName: fields.brideName,
        world: fields.world,
        ceremonyAt: fields.ceremonyAt,
        place: fields.place,
        meetingPlace: fields.meetingPlace,
        directions: fields.directions,
        ...(saved?.content?.message ? { message: saved.content.message } : {}),
        coverImage: uploads.cover ?? undefined,
        photos: uploads.photos,
        focus: usedFocus(uploads),
      },
    });
    setSaving(false);
    if (res.ok) {
      setInvitation(res.data);
      setNotice({ text: "저장했습니다.", error: false });
    } else {
      setNotice({
        text: res.status === 401 ? "로그인이 만료됐습니다. 다시 로그인해 주세요." : res.messages[0] ?? "저장하지 못했습니다.",
        error: true,
      });
    }
  }

  function pickTemplate(id: string) {
    const next = getTemplate(id);
    setTemplateId(next.id);
    setPreset(next.defaultPreset);
    setFont(next.defaultFont);
  }

  return (
    <div style={{ background: "#F1EFEA", minHeight: "100vh" }}>
      <div className="mx-auto max-w-[1360px] px-5 py-6">
        <div style={{ display: "flex", flexWrap: "wrap", alignItems: "baseline", columnGap: 16, rowGap: 10, marginBottom: 20 }}>
          {weddingId === undefined && (
            <Link href="/" style={{ fontSize: 13, color: MUTED, textDecoration: "underline" }}>
              처음 화면
            </Link>
          )}
          <Link
            href={weddingId === undefined ? "/samples" : "/my"}
            style={{ fontSize: 13, color: MUTED, textDecoration: "underline" }}
          >
            {weddingId === undefined ? "샘플 목록" : "내 청첩장"}
          </Link>
          <h1 style={{ fontSize: 18, fontWeight: 600, margin: 0 }}>
            {weddingId === undefined ? "청첩장 미리보기" : "청첩장 편집"}
          </h1>
          <span style={{ fontSize: 13, color: MUTED }}>{TEMPLATES.length}개 샘플 중 {template.name}</span>
          <span style={{ marginLeft: "auto", display: "flex", alignItems: "center", gap: 12 }}>
            {notice && (
              <span role={notice.error ? "alert" : "status"} style={{ fontSize: 13, color: notice.error ? "#A33B2F" : MUTED }}>
                {notice.text}
              </span>
            )}
            {weddingId === undefined ? (
              user !== undefined && (
                <Link href={`/my?template=${templateId}`} style={{ ...solidButton, textDecoration: "none" }}>
                  이 샘플로 제작하기
                </Link>
              )
            ) : (
              <button type="button" onClick={save} disabled={saving} style={{ ...solidButton, opacity: saving ? 0.5 : 1 }}>
                {saving ? "저장 중…" : "저장"}
              </button>
            )}
          </span>
        </div>

        <div className="flex flex-col gap-8 lg:grid lg:grid-cols-[340px_minmax(0,1fr)]">
          <aside className="lg:sticky lg:top-6 lg:max-h-[calc(100vh-72px)] lg:self-start lg:overflow-y-auto lg:pr-2">
            <div style={{ display: "flex", gap: 24, borderBottom: "1px solid #D8CFC0", marginBottom: 24 }}>
              {TABS.map(([id, label]) => {
                const on = id === tab;
                return (
                  <button
                    key={id}
                    type="button"
                    onClick={() => setTab(id)}
                    aria-pressed={on}
                    style={{
                      padding: "8px 0",
                      background: "none",
                      border: 0,
                      borderBottom: `2px solid ${on ? INK : "transparent"}`,
                      marginBottom: -1,
                      color: on ? INK : MUTED,
                      fontSize: 14,
                      fontWeight: on ? 600 : 400,
                      cursor: "pointer",
                    }}
                  >
                    {label}
                  </button>
                );
              })}
            </div>

            {tab === "content" && (
              <ContentPanel
                fields={fields}
                onField={(k, v) => setFields((f) => ({ ...f, [k]: v }))}
                uploads={uploads}
                onUploads={setUploads}
                weddingId={weddingId}
              />
            )}
            {tab === "design" && (
              <DesignPanel
                templateId={templateId}
                onTemplate={pickTemplate}
                preset={preset}
                onPreset={setPreset}
                font={font}
                onFont={setFont}
                decorationOn={decorationOn}
                onDecoration={setDecorationOn}
              />
            )}
            {tab === "share" && (
              <SharePanel
                templateId={templateId}
                weddingId={weddingId}
                invitation={invitation}
                onInvitation={setInvitation}
              />
            )}
          </aside>

          <main style={{ minWidth: 0 }}>
            <DeviceStage device={device} onDevice={setDevice}>
              <InvitationRenderer
                template={template}
                content={content}
                customization={{ themePreset: preset, fontChoice: font, decorationOn }}
              />
            </DeviceStage>
          </main>
        </div>
      </div>
    </div>
  );
}
