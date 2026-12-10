"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { getNotice, kindLabel, noticeDate, type Notice } from "@/lib/notice/api";
import { wrap } from "../../sheets/shared";

export default function NoticeDetail() {
  const params = useParams<{ id: string }>();
  const id = Number(params.id);
  const [notice, setNotice] = useState<Notice | null>(null);
  const [state, setState] = useState<"loading" | "missing" | "error">("loading");

  useEffect(() => {
    let alive = true;
    if (!Number.isInteger(id)) {
      Promise.resolve().then(() => alive && setState("missing"));
      return () => {
        alive = false;
      };
    }
    getNotice(id).then((res) => {
      if (!alive) return;
      if (res.ok) setNotice(res.data);
      else setState(res.status === 404 ? "missing" : "error");
    });
    return () => {
      alive = false;
    };
  }, [id]);

  return (
    <main className={wrap}>
      <Link href="/notices" className="text-[15px] underline underline-offset-4">
        공지사항 목록
      </Link>
      {!notice && state === "missing" && <p className="mt-8 text-[16px] text-[#6F6B64]">찾을 수 없는 공지입니다.</p>}
      {!notice && state === "error" && <p className="mt-8 text-[16px] text-[#A33B2F]">불러오지 못했습니다.</p>}
      {notice && (
        <article className="mt-8">
          <p className="text-[14px] text-[#6F6B64]">
            <span className={notice.kind === "maintenance" ? "font-semibold text-[#A33B2F]" : "text-[#8A6E43]"}>
              {kindLabel(notice.kind)}
            </span>
            <span className="ml-3 tabular-nums">{noticeDate(notice.createdAt)}</span>
            {notice.updatedAt !== notice.createdAt && <span className="ml-3">(수정 {noticeDate(notice.updatedAt)})</span>}
          </p>
          <h1 className="mt-2 font-serif-kr text-[26px] leading-tight text-[#292B2F] md:text-[30px]">{notice.title}</h1>
          <p className="mt-8 whitespace-pre-wrap text-[16px] leading-8 text-[#292B2F]">{notice.body}</p>
        </article>
      )}
    </main>
  );
}
