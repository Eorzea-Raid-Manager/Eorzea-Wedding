"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useMemo, useState } from "react";
import InvitationRenderer from "@/components/invitation/InvitationRenderer";
import { THEME_PRESETS } from "@/lib/invitation/presets";
import { SAMPLE_CONTENT, sampleContentFor } from "@/lib/invitation/sample";
import { getTemplate } from "@/lib/invitation/templates";
import type { FontChoiceId, ThemePresetId } from "@/lib/invitation/types";
import { getPublicInvitation, type PublicInvitation } from "@/lib/wedding/api";

type State = { kind: "loading" } | { kind: "missing" } | { kind: "error" } | { kind: "ok"; data: PublicInvitation };

export default function PublicInvitationView() {
  const { slug } = useParams<{ slug: string }>();
  const [state, setState] = useState<State>({ kind: "loading" });

  useEffect(() => {
    let alive = true;
    getPublicInvitation(slug).then((res) => {
      if (!alive) return;
      if (res.ok) setState({ kind: "ok", data: res.data });
      else setState({ kind: res.status === 404 ? "missing" : "error" });
    });
    return () => {
      alive = false;
    };
  }, [slug]);

  const view = useMemo(() => {
    if (state.kind !== "ok") return null;
    const d = state.data;
    const template = getTemplate(d.templateId);
    const preset = (d.themePreset in THEME_PRESETS ? d.themePreset : template.defaultPreset) as ThemePresetId;
    const font = (["serif_a", "serif_b", "serif_c"].includes(d.fontChoice) ? d.fontChoice : template.defaultFont) as FontChoiceId;
    const art = sampleContentFor(template.id, THEME_PRESETS[preset].tokens);
    const c = d.content ?? {};
    // 올린 사진이 없으면 템플릿의 기본 그림을 쓴다.
    const photos = c.photos?.length ? c.photos : art.photos;
    const content = {
      ...art,
      coverImage: c.coverImage ?? art.coverImage,
      photos,
      focus: c.focus ?? {},
      title: d.title,
      introduction: d.introduction ?? "",
      groomName: c.groomName ?? "",
      brideName: c.brideName ?? "",
      world: c.world ?? "",
      ceremonyAt: c.ceremonyAt ?? SAMPLE_CONTENT.ceremonyAt,
      place: c.place ?? "",
      meetingPlace: c.meetingPlace ?? "",
      directions: c.directions ?? "",
      message: c.message ?? "",
    };
    return { template, content, customization: { themePreset: preset, fontChoice: font, decorationOn: d.decorationOn } };
  }, [state]);

  if (view) {
    return <InvitationRenderer template={view.template} content={view.content} customization={view.customization} />;
  }

  return (
    <main className="mx-auto max-w-[420px] px-6 py-32 text-center text-[15px] leading-7 text-[#292B2F]">
      {state.kind === "loading" && <p>불러오는 중…</p>}
      {state.kind === "missing" && (
        <>
          <p>이 주소의 청첩장을 찾을 수 없습니다.</p>
          <p className="mt-2 text-[13px] text-[#89857E]">주소가 바뀌었거나, 비공개로 전환되었을 수 있습니다.</p>
        </>
      )}
      {state.kind === "error" && <p>불러오지 못했습니다. 잠시 후 다시 시도해 주세요.</p>}
      <Link href="/" className="mt-8 inline-block text-[13px] underline underline-offset-4">
        EORZEA WEDDING
      </Link>
    </main>
  );
}
