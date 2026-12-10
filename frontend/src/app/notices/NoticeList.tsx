"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { kindLabel, listNotices, noticeDate, type NoticeSummary } from "@/lib/notice/api";
import { wrap } from "../sheets/shared";

export default function NoticeList() {
  const [list, setList] = useState<NoticeSummary[] | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let alive = true;
    listNotices().then((res) => {
      if (!alive) return;
      if (res.ok) setList(res.data);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, []);

  return (
    <main className={wrap}>
      <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">공지사항</h1>
      <p className="mt-3 text-[16px] text-[#5E5A54]">점검, 업데이트, 서비스 소식을 알려 드립니다.</p>
      {error && (
        <p role="alert" className="mt-6 text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}
      {list && list.length === 0 && <p className="mt-10 text-[16px] text-[#6F6B64]">아직 공지가 없습니다.</p>}
      {list && list.length > 0 && (
        <ul className="mt-10 border-t border-[#292B2F]">
          {list.map((n) => (
            <li key={n.id} className="border-b border-[#E9E5DD]">
              <Link href={`/notices/${n.id}`} className="flex items-baseline gap-4 py-4">
                <span
                  className={`w-[64px] shrink-0 text-[13px] ${
                    n.kind === "maintenance" ? "font-semibold text-[#A33B2F]" : "text-[#8A6E43]"
                  }`}
                >
                  {kindLabel(n.kind)}
                </span>
                <span className="min-w-0 flex-1 text-[16px] text-[#292B2F]">
                  {n.pinned && <span className="mr-2 text-[13px] font-semibold text-[#8A6E43]">고정</span>}
                  {n.title}
                </span>
                <span className="shrink-0 text-[13px] tabular-nums text-[#6F6B64]">{noticeDate(n.createdAt)}</span>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </main>
  );
}
