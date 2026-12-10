"use client";

import Link from "next/link";
import { useParams, usePathname } from "next/navigation";
import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import { loginHref } from "@/lib/auth/redirect";
import { listWeddings } from "@/lib/wedding/api";
import ChecklistTab from "./ChecklistTab";
import SummaryPanel from "./SummaryPanel";

export default function PrepareView() {
  const { id } = useParams<{ id: string }>();
  const weddingId = Number(id);
  const pathname = usePathname();
  const { user } = useAuth();
  /** null: 아직 모름, false: 읽기만 가능 */
  const [canEdit, setCanEdit] = useState<boolean | null>(null);

  useEffect(() => {
    if (!user || !Number.isInteger(weddingId)) return;
    let alive = true;
    listWeddings().then((res) => {
      if (!alive) return;
      const mine = res.ok ? res.data.find((w) => w.id === weddingId) : undefined;
      setCanEdit(mine ? mine.myPermission !== "read" : false);
    });
    return () => {
      alive = false;
    };
  }, [user, weddingId]);

  const wrap = "mx-auto w-full max-w-[720px] px-6 pb-24 pt-14 md:pt-20";

  if (user === undefined) return <main className={wrap} />;
  if (user === null) {
    return (
      <main className={wrap}>
        <p className="text-[16px] text-[#292B2F]">로그인이 필요합니다.</p>
        <Link href={loginHref(pathname)} className="mt-4 inline-block text-[16px] underline underline-offset-4">
          로그인
        </Link>
      </main>
    );
  }
  if (!Number.isInteger(weddingId)) return <main className={wrap}>찾을 수 없는 페이지입니다.</main>;

  return (
    <main className={wrap}>
      <Link href="/my" className="text-[14px] text-[#6F6B64] underline underline-offset-4">
        내 청첩장
      </Link>
      <h1 className="mt-3 font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">예식 준비</h1>
      <p className="mt-2 text-[14px] text-[#6F6B64]">
        스크린샷 촬영 장소가 필요하다면{" "}
        <Link href="/spots" className="underline underline-offset-4">
          촬영 장소 목록
        </Link>
        을 참고하세요.
      </p>

      <SummaryPanel weddingId={weddingId} />
      {canEdit !== null && <ChecklistTab weddingId={weddingId} canEdit={canEdit} />}
    </main>
  );
}
