"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { getDashboard, type WeddingDashboard } from "@/lib/wedding/api";

function dDay(iso: string | null): string | null {
  if (!iso) return null;
  const days = Math.ceil((new Date(iso).getTime() - Date.now()) / 86_400_000);
  if (days > 0) return `D-${days}`;
  if (days === 0) return "D-DAY";
  return `D+${-days}`;
}

/** 한눈에 보는 요약. 이미 받은 회신, 체크리스트, 방명록만 세며 방문 수는 모으지 않는다. */
export default function SummaryPanel({ weddingId }: { weddingId: number }) {
  const [data, setData] = useState<WeddingDashboard | null>(null);

  useEffect(() => {
    let alive = true;
    getDashboard(weddingId).then((res) => {
      if (alive && res.ok) setData(res.data);
    });
    return () => {
      alive = false;
    };
  }, [weddingId]);

  if (!data) return null;
  const d = dDay(data.ceremonyDate);

  return (
    <section className="mt-8 border-y border-[#E9E5DD] py-5">
      <dl className="grid grid-cols-2 gap-y-4 text-[15px] md:grid-cols-4">
        <div>
          <dt className="text-[14px] text-[#6F6B64]">예식</dt>
          <dd className="mt-1 text-[#292B2F]">{d ?? "날짜 미정"}</dd>
        </div>
        <div>
          <dt className="text-[14px] text-[#6F6B64]">회신</dt>
          <dd className="mt-1 text-[#292B2F]">
            <Link href={`/weddings/${weddingId}/responses`} className="underline underline-offset-4">
              {data.replies}건
            </Link>
            <span className="block text-[14px] text-[#6F6B64]">
              참석 {data.attending} · 불참 {data.declined} · 미정 {data.undecided}
            </span>
          </dd>
        </div>
        <div>
          <dt className="text-[14px] text-[#6F6B64]">준비</dt>
          <dd className="mt-1 text-[#292B2F]">
            {data.checklistTotal === 0 ? "항목 없음" : `${data.checklistDone} / ${data.checklistTotal} 완료`}
          </dd>
        </div>
        <div>
          <dt className="text-[14px] text-[#6F6B64]">방명록</dt>
          <dd className="mt-1 text-[#292B2F]">{data.guestbook}건</dd>
        </div>
      </dl>
    </section>
  );
}
