"use client";

import Link from "next/link";
import { useEffect, useMemo, useRef, useState } from "react";
import InvitationRenderer from "@/components/invitation/InvitationRenderer";
import { THEME_PRESETS } from "@/lib/invitation/presets";
import { SAMPLE_CONTENT, sampleContentFor } from "@/lib/invitation/sample";
import { TEMPLATES, getTemplate } from "@/lib/invitation/templates";
import type { FontChoiceId, ThemePresetId } from "@/lib/invitation/types";
import ContentPanel, { type EditableFields, type Uploads } from "./ContentPanel";
import DesignPanel from "./DesignPanel";
import DeviceStage, { type DeviceId } from "./DeviceStage";
import SharePanel from "./SharePanel";
import { INK, MUTED } from "./ui";

type Tab = "content" | "design" | "share";
const TABS: [Tab, string][] = [
  ["content", "내용"],
  ["design", "디자인"],
  ["share", "공유"],
];

function initialFields(): EditableFields {
  const c = SAMPLE_CONTENT;
  return {
    title: c.title,
    groomName: c.groomName,
    brideName: c.brideName,
    world: c.world,
    ceremonyAt: c.ceremonyAt,
    place: c.place,
    meetingPlace: c.meetingPlace,
    directions: c.directions,
    introduction: c.introduction,
  };
}

export default function PreviewClient({
  initialTemplateId,
}: {
  initialTemplateId: string;
}) {
  const [tab, setTab] = useState<Tab>("content");
  const [device, setDevice] = useState<DeviceId>("mobile");

  const [templateId, setTemplateId] = useState(initialTemplateId);
  const template = getTemplate(templateId);
  const [preset, setPreset] = useState<ThemePresetId>(template.defaultPreset);
  const [font, setFont] = useState<FontChoiceId>(template.defaultFont);
  const [decorationOn, setDecorationOn] = useState(true);

  const [fields, setFields] = useState<EditableFields>(initialFields);
  const [uploads, setUploads] = useState<Uploads>({ cover: null, photos: [] });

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
    };
  }, [template.id, preset, fields, uploads]);

  function pickTemplate(id: string) {
    const next = getTemplate(id);
    setTemplateId(next.id);
    setPreset(next.defaultPreset);
    setFont(next.defaultFont);
  }

  return (
    <div style={{ background: "#F1EFEA", minHeight: "100vh" }}>
      <div className="mx-auto max-w-[1360px] px-5 py-6">
        <div style={{ display: "flex", alignItems: "baseline", gap: 16, marginBottom: 20 }}>
          <Link href="/samples" style={{ fontSize: 13, color: MUTED, textDecoration: "underline" }}>
            샘플 목록
          </Link>
          <h1 style={{ fontSize: 18, fontWeight: 600, margin: 0 }}>청첩장 미리보기</h1>
          <span style={{ fontSize: 13, color: MUTED }}>{TEMPLATES.length}개 샘플 중 {template.name}</span>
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
            {tab === "share" && <SharePanel templateId={templateId} />}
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
