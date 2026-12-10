"use client";

import { BRAND } from "@/lib/brand";
import Link from "next/link";
import LogoMark from "@/components/home/LogoMark";
import { useEffect, useMemo, useRef, useState, useSyncExternalStore, type CSSProperties } from "react";
import InvitationIntro from "@/components/invitation/InvitationIntro";
import InvitationRenderer from "@/components/invitation/InvitationRenderer";
import { introOf, motionOf, musicOf, type IntroStyleId, type MotionStyleId, type MusicTrackId } from "@/lib/invitation/effects";
import { THEME_PRESETS } from "@/lib/invitation/presets";
import { useAuth } from "@/lib/auth/AuthProvider";
import { saveInvitation, type SavedInvitation } from "@/lib/wedding/api";
import { clearDraft, loadDraft, saveDraft, type Draft } from "@/lib/invitation/draft";
import { loginHref } from "@/lib/auth/redirect";
import { SAMPLE_CONTENT, sampleContentFor } from "@/lib/invitation/sample";
import { TEMPLATES, getTemplate } from "@/lib/invitation/templates";
import type { FontChoiceId, ThemePresetId } from "@/lib/invitation/types";
import ContentPanel, { type EditableFields, type Uploads } from "./ContentPanel";
import DesignPanel from "./DesignPanel";
import DeviceStage, { type DeviceId } from "./DeviceStage";
import FullPreview from "./FullPreview";
import SharePanel from "./SharePanel";
import { INK, MUTED } from "./ui";

type Tab = "content" | "design" | "share";
const TABS: [Tab, string][] = [
  ["content", "내용"],
  ["design", "디자인"],
  ["share", "공유"],
];

function initialFields(saved: SavedInvitation | null, draft: Draft | null): EditableFields {
  const c = SAMPLE_CONTENT;
  const s = saved?.content ?? {};
  const base: EditableFields = {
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
  return saved ? base : { ...base, ...(draft?.fields ?? {}) };
}

/** 지금 쓰는 사진의 중심점만 보낸다. (빠진 사진의 값은 버린다) */
function usedFocus(u: Uploads): Record<string, { x: number; y: number; zoom?: number }> {
  const used = new Set([...(u.cover ? [u.cover] : []), ...u.photos]);
  return Object.fromEntries(Object.entries(u.focus).filter(([k]) => used.has(k)));
}

/** 머리글의 버튼은 높이와 글자 크기를 똑같이 맞춘다. */
const headerButton: CSSProperties = {
  minWidth: 96,
  height: 44,
  padding: "0 24px",
  fontSize: 16,
  fontWeight: 600,
  fontFamily: "inherit",
  cursor: "pointer",
};

function savedPreset(saved: SavedInvitation | null, fallback: ThemePresetId): ThemePresetId {
  return saved && saved.themePreset in THEME_PRESETS ? (saved.themePreset as ThemePresetId) : fallback;
}

type Props = {
  initialTemplateId: string;
  /** 있으면 내 웨딩을 편집하는 화면이고, 없으면 로그인 없이 보는 샘플 미리보기다. */
  weddingId?: number;
  saved?: SavedInvitation | null;
};

const noopSubscribe = () => () => {};

/** 임시 내용은 이 브라우저에서만 읽을 수 있으므로, 화면이 붙은 뒤에 그린다. */
export default function PreviewClient(props: Props) {
  const mounted = useSyncExternalStore(noopSubscribe, () => true, () => false);
  if (!mounted) return <div style={{ background: "#F1EFEA", minHeight: "100vh" }} />;
  return <PreviewEditor {...props} />;
}

function PreviewEditor({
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
  // 미리보기이거나, 아직 한 번도 저장하지 않은 새 청첩장이면 이어서 쓸 임시 내용이 있는지 본다.
  const [draft] = useState<Draft | null>(() => (saved ? null : loadDraft(initialTemplateId)));
  const [tab, setTab] = useState<Tab>("content");
  const [device, setDevice] = useState<DeviceId>("mobile");

  const [templateId, setTemplateId] = useState(initialTemplateId);
  const template = getTemplate(templateId);
  const [preset, setPreset] = useState<ThemePresetId>(savedPreset(saved, draft?.preset ?? template.defaultPreset));
  const [font, setFont] = useState<FontChoiceId>(
    saved && ["serif_a", "serif_b", "serif_c", "serif_d"].includes(saved.fontChoice) ? (saved.fontChoice as FontChoiceId) : (draft?.font ?? template.defaultFont),
  );
  const [decorationOn, setDecorationOn] = useState(saved?.decorationOn ?? draft?.decorationOn ?? true);
  const [intro, setIntro] = useState<IntroStyleId>(introOf(saved?.introStyle ?? draft?.intro));
  const [motion, setMotion] = useState<MotionStyleId>(motionOf(saved?.motionStyle ?? draft?.motion));
  const [music, setMusic] = useState<MusicTrackId>(musicOf(saved?.musicTrack ?? draft?.music));
  // 0이면 첫 화면 연출을 보여 주지 않는다. 연출을 고르거나 다시 보기를 누를 때마다 올려서 처음부터 다시 그린다.
  const [replay, setReplay] = useState(0);
  const replayNow = () => setReplay((n) => n + 1);
  const [fullPreview, setFullPreview] = useState(false);

  const [fields, setFields] = useState<EditableFields>(() => initialFields(saved, draft));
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

  // 아직 서버에 저장하지 않은 동안에는 바뀔 때마다 이 브라우저에 임시로 남긴다.
  useEffect(() => {
    if (invitation) return;
    saveDraft({ templateId, preset, font, decorationOn, intro, motion, music, fields });
  }, [invitation, templateId, preset, font, decorationOn, intro, motion, music, fields]);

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
      introStyle: intro,
      motionStyle: motion,
      musicTrack: music,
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
      clearDraft();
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
          <Link
            href="/"
            aria-label={`${BRAND.name} 처음 화면`}
            style={{ display: "inline-flex", alignItems: "center", gap: 10, color: INK, textDecoration: "none", alignSelf: "center" }}
          >
            <LogoMark className="h-6 w-auto" />
            <span className="font-display" style={{ fontSize: 16, letterSpacing: "0.14em" }}>{BRAND.name}</span>
          </Link>
          <Link
            href={weddingId === undefined ? "/samples" : "/my"}
            style={{ fontSize: 14, color: MUTED, textDecoration: "underline" }}
          >
            {weddingId === undefined ? "샘플 목록" : "내 청첩장"}
          </Link>
          <h1 style={{ fontSize: 18, fontWeight: 600, margin: 0 }}>
            {weddingId === undefined ? "청첩장 미리보기" : "청첩장 편집"}
          </h1>
          <span style={{ fontSize: 14, color: MUTED }}>{TEMPLATES.length}개 샘플 중 {template.name}</span>
          <span style={{ marginLeft: "auto", display: "flex", alignItems: "center", gap: 12, flexWrap: "wrap" }}>
            {notice && (
              <span role={notice.error ? "alert" : "status"} style={{ fontSize: 14, color: notice.error ? "#A33B2F" : MUTED }}>
                {notice.text}
              </span>
            )}
            <button
              type="button"
              onClick={() => setFullPreview(true)}
              title="하객이 보는 그대로 전체 화면으로 봅니다"
              style={{ ...headerButton, border: `1px solid ${INK}`, background: "#FFFFFF", color: INK }}
            >
              미리보기
            </button>
            {weddingId === undefined ? (
              user !== undefined && (
                <Link
                  href={`/my?template=${templateId}`}
                  style={{ ...headerButton, display: "inline-flex", alignItems: "center", border: `1px solid ${INK}`, background: INK, color: "#FAF9F6", textDecoration: "none" }}
                >
                  이 샘플로 제작하기
                </Link>
              )
            ) : (
              <button
                type="button"
                onClick={save}
                disabled={saving}
                style={{ ...headerButton, border: `1px solid ${INK}`, background: INK, color: "#FAF9F6", opacity: saving ? 0.5 : 1 }}
              >
                {saving ? "저장 중…" : "저장"}
              </button>
            )}
          </span>
        </div>

        {weddingId === undefined && (
          <section
            aria-label="미리보기 안내"
            style={{ border: "1px solid #B99B68", background: "#FAF9F6", padding: "16px 20px", marginBottom: 24 }}
          >
            <p style={{ margin: 0, fontSize: 16, fontWeight: 600, color: INK }}>
              지금은 미리보기입니다. 서버에 저장되지 않고, 공유 주소도 만들 수 없습니다.
            </p>
            <p style={{ margin: "8px 0 0", fontSize: 15, lineHeight: 1.8, color: "#5E5A54" }}>
              저장하고 하객에게 보내려면 로그인해야 합니다. 쓰던 내용과 고른 디자인은 이 브라우저에 임시로 남아서, 로그인한 뒤 이어서
              쓸 수 있습니다. 사진은 남지 않아 다시 올려야 합니다.
            </p>
            <p style={{ margin: "12px 0 0", display: "flex", flexWrap: "wrap", gap: 20, fontSize: 15 }}>
              {user ? (
                <Link href={`/my?template=${templateId}`} style={{ color: INK, fontWeight: 600 }}>
                  이 내용으로 청첩장 만들기
                </Link>
              ) : (
                <>
                  <Link href={loginHref(`/my?template=${templateId}`)} style={{ color: INK, fontWeight: 600 }}>
                    로그인하고 저장하기
                  </Link>
                  <Link href={loginHref(`/my?template=${templateId}`, "/signup")} style={{ color: INK }}>
                    회원가입
                  </Link>
                </>
              )}
              <button
                type="button"
                onClick={() => {
                  clearDraft();
                  window.location.reload();
                }}
                style={{ background: "none", border: 0, padding: 0, color: MUTED, textDecoration: "underline", cursor: "pointer", fontSize: 15, fontFamily: "inherit" }}
              >
                임시 내용 지우기
              </button>
            </p>
          </section>
        )}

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
                      fontSize: 15,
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
                intro={intro}
                onIntro={(v) => {
                  setIntro(v);
                  replayNow();
                }}
                motion={motion}
                onMotion={(v) => {
                  setMotion(v);
                  replayNow();
                }}
                music={music}
                onMusic={setMusic}
                onReplay={replayNow}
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
            <DeviceStage
              device={device}
              onDevice={setDevice}
              overlay={
                replay > 0 ? (
                  <InvitationIntro
                    key={replay}
                    style={intro}
                    content={content}
                    customization={{ themePreset: preset, fontChoice: font, decorationOn }}
                    contained
                  />
                ) : null
              }
            >
              <InvitationRenderer
                key={replay}
                template={template}
                content={content}
                customization={{ themePreset: preset, fontChoice: font, decorationOn }}
                motion={motion}
              />
            </DeviceStage>
          </main>
        </div>
      </div>
      {fullPreview && (
        <FullPreview
          template={template}
          content={content}
          customization={{ themePreset: preset, fontChoice: font, decorationOn }}
          intro={intro}
          motion={motion}
          music={music}
          onClose={() => setFullPreview(false)}
        />
      )}
    </div>
  );
}
