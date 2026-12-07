"use client";

import Link from "next/link";
import { useParams, usePathname, useSearchParams } from "next/navigation";
import { useEffect, useState } from "react";
import PreviewClient from "@/app/preview/PreviewClient";
import { useAuth } from "@/lib/auth/AuthProvider";
import { loginHref } from "@/lib/auth/redirect";
import { TEMPLATES, hasTemplate } from "@/lib/invitation/templates";
import { getInvitation, type SavedInvitation } from "@/lib/wedding/api";

type Loaded = { saved: SavedInvitation | null } | { error: string };

export default function EditorLoader() {
  const { id } = useParams<{ id: string }>();
  const weddingId = Number(id);
  const search = useSearchParams();
  const wanted = search.get("template") ?? "";
  const pathname = usePathname();
  const here = search.toString() ? `${pathname}?${search.toString()}` : pathname;
  const { user } = useAuth();
  const [loaded, setLoaded] = useState<Loaded | null>(null);

  useEffect(() => {
    if (!user || !Number.isInteger(weddingId)) return;
    let alive = true;
    getInvitation(weddingId).then((res) => {
      if (!alive) return;
      if (res.ok) setLoaded({ saved: res.data });
      else if (res.status === 404 && res.code === "no_invitation") setLoaded({ saved: null });
      else setLoaded({ error: res.status === 404 ? "찾을 수 없는 청첩장입니다." : res.messages[0] ?? "불러오지 못했습니다." });
    });
    return () => {
      alive = false;
    };
  }, [user, weddingId]);

  const box = "mx-auto max-w-[560px] px-6 py-24 text-[15px] leading-7 text-[#292B2F]";

  if (user === undefined) return <div className={box} />;
  if (user === null) {
    return (
      <div className={box}>
        <p>로그인이 필요합니다.</p>
        <Link href={loginHref(here)} className="mt-4 inline-block underline underline-offset-4">
          로그인
        </Link>
      </div>
    );
  }
  if (!Number.isInteger(weddingId)) return <div className={box}>잘못된 주소입니다.</div>;
  if (loaded === null) return <div className={box}>불러오는 중…</div>;
  if ("error" in loaded) {
    return (
      <div className={box}>
        <p>{loaded.error}</p>
        <Link href="/my" className="mt-4 inline-block underline underline-offset-4">
          내 청첩장으로
        </Link>
      </div>
    );
  }

  const initialTemplateId = loaded.saved?.templateId ?? (hasTemplate(wanted) ? wanted : TEMPLATES[0].id);
  return <PreviewClient initialTemplateId={initialTemplateId} weddingId={weddingId} saved={loaded.saved} />;
}
