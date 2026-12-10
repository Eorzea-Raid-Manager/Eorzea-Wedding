"use client";

import { BRAND } from "@/lib/brand";
import Link from "next/link";
import LogoMark from "@/components/home/LogoMark";
import { useParams } from "next/navigation";
import { useEffect, useMemo, useState } from "react";
import InvitationIntro from "@/components/invitation/InvitationIntro";
import InvitationRenderer from "@/components/invitation/InvitationRenderer";
import ReportInvitation from "@/components/invitation/ReportInvitation";
import ShareInvitation from "@/components/invitation/ShareInvitation";
import { introOf, motionOf, musicOf } from "@/lib/invitation/effects";
import { useMusic } from "@/lib/invitation/useMusic";
import MusicButton from "@/components/invitation/MusicButton";
import { THEME_PRESETS } from "@/lib/invitation/presets";
import { SAMPLE_CONTENT, sampleContentFor } from "@/lib/invitation/sample";
import { getTemplate } from "@/lib/invitation/templates";
import type { FontChoiceId, ThemePresetId } from "@/lib/invitation/types";
import {
  getGuestbook,
  getPublicInvitation,
  reportGuestbook,
  submitGuestbook,
  submitResponse,
  type PublicInvitation,
} from "@/lib/wedding/api";
import type { GuestbookApi, GuestbookEntryView, RsvpHandler } from "@/lib/invitation/types";

type State = { kind: "loading" } | { kind: "missing" } | { kind: "error" } | { kind: "ok"; data: PublicInvitation };

export default function PublicInvitationView() {
  const { slug } = useParams<{ slug: string }>();
  const [state, setState] = useState<State>({ kind: "loading" });
  const [entries, setEntries] = useState<GuestbookEntryView[]>([]);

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

  useEffect(() => {
    let alive = true;
    getGuestbook(slug).then((res) => {
      if (alive && res.ok) setEntries(res.data);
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
    const font = (["serif_a", "serif_b", "serif_c", "serif_d"].includes(d.fontChoice) ? d.fontChoice : template.defaultFont) as FontChoiceId;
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
    return {
      template,
      content,
      customization: { themePreset: preset, fontChoice: font, decorationOn: d.decorationOn },
      intro: introOf(d.introStyle),
      motion: motionOf(d.motionStyle),
      music: musicOf(d.musicTrack),
    };
  }, [state]);

  const music = useMusic(view?.music ?? "none");

  const onRsvp: RsvpHandler = async (input) => {
    const res = await submitResponse(slug, input);
    if (res.ok) return null;
    if (res.status === 429) return "잠시 후에 다시 보내 주세요. 짧은 시간에 너무 많이 보냈습니다.";
    if (res.status === 404) return "이 청첩장은 더 이상 회신을 받지 않습니다.";
    return res.messages[0] ?? "보내지 못했습니다. 잠시 후 다시 시도해 주세요.";
  };

  const guestbook: GuestbookApi = {
    entries,
    onSubmit: async (input) => {
      const res = await submitGuestbook(slug, input);
      if (!res.ok) {
        if (res.status === 429) return "잠시 후에 다시 남겨 주세요. 짧은 시간에 너무 많이 남겼습니다.";
        if (res.status === 404) return "이 청첩장은 더 이상 방명록을 받지 않습니다.";
        return res.messages[0] ?? "남기지 못했습니다. 잠시 후 다시 시도해 주세요.";
      }
      const latest = await getGuestbook(slug);
      if (latest.ok) setEntries(latest.data);
      return null;
    },
    onReport: async (entryId, reason) => {
      const res = await reportGuestbook(slug, entryId, reason);
      if (res.ok) return null;
      if (res.status === 429) return "잠시 후에 다시 신고해 주세요.";
      if (res.status === 404) return "이미 볼 수 없는 글입니다.";
      return res.messages[0] ?? "보내지 못했습니다. 잠시 후 다시 시도해 주세요.";
    },
  };

  if (view) {
    return (
      <>
        <InvitationIntro
          style={view.intro}
          content={view.content}
          customization={view.customization}
          withMusic={view.music !== "none"}
          onOpen={music.start}
        />
        <MusicButton
          track={view.music}
          playing={music.playing}
          onToggle={music.toggle}
          volume={music.volume}
          onVolume={music.setVolume}
          adjustable={music.adjustable}
          customization={view.customization}
        />
        <InvitationRenderer
          template={view.template}
          content={view.content}
          customization={view.customization}
          onRsvp={onRsvp}
          guestbook={guestbook}
          motion={view.motion}
        />
        <ShareInvitation
          slug={slug}
          title={view.content.title}
          groomName={view.content.groomName}
          brideName={view.content.brideName}
        />
        <Link href="/" aria-label={`${BRAND.name} 처음 화면`} className="mx-auto mt-6 flex w-fit items-center gap-2 text-[14px] tracking-[0.14em] text-[#6F6B64]">
          <LogoMark className="h-5 w-auto" />
          <span>{BRAND.name}</span>
        </Link>
        <p className="px-6 pb-6 pt-3 text-center text-[14px] leading-6 text-[#6F6B64]">
          {BRAND.name}에서 만든 청첩장 · 개인이 만든 팬 서비스이며 스퀘어 에닉스와 관계가 없습니다.
          <br />
          FINAL FANTASY XIV © SQUARE ENIX CO., LTD. All Rights Reserved.
        </p>
        <ReportInvitation slug={slug} />
        <div className="h-8" />
      </>
    );
  }

  return (
    <main className="mx-auto max-w-[420px] px-6 py-32 text-center text-[16px] leading-7 text-[#292B2F]">
      {state.kind === "loading" && <p>불러오는 중…</p>}
      {state.kind === "missing" && (
        <>
          <p>이 주소의 청첩장을 찾을 수 없습니다.</p>
          <p className="mt-2 text-[14px] text-[#6F6B64]">주소가 바뀌었거나, 비공개로 전환되었을 수 있습니다.</p>
        </>
      )}
      {state.kind === "error" && <p>불러오지 못했습니다. 잠시 후 다시 시도해 주세요.</p>}
      <Link href="/" aria-label={`${BRAND.name} 처음 화면`} className="mx-auto mt-8 flex w-fit items-center gap-2 text-[14px] tracking-[0.14em]">
        <LogoMark className="h-6 w-auto" />
        <span>{BRAND.name}</span>
      </Link>
    </main>
  );
}
