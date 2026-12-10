"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import { loginHref } from "@/lib/auth/redirect";
import {
  getMyInquiry,
  INQUIRY_CATEGORIES,
  INQUIRY_STATUS,
  listMyInquiries,
  replyMine,
  type InquirySummary,
  type InquiryView,
} from "@/lib/inquiry/api";
import { btn, wrap } from "../../sheets/shared";
import Thread from "../Thread";

export default function MineView() {
  const { user } = useAuth();
  const pathname = usePathname();
  if (user === undefined) return <main className={wrap} />;
  if (user === null) {
    return (
      <main className={wrap}>
        <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">내 문의</h1>
        <p className="mt-4 text-[16px] leading-7 text-[#5E5A54]">
          로그인한 상태로 보낸 문의를 모아 볼 수 있습니다. 로그인하지 않고 보낸 문의는 접수 메일의 주소로 확인해 주세요.
        </p>
        <Link href={loginHref(pathname)} className="mt-6 inline-block text-[16px] underline underline-offset-4">
          로그인
        </Link>
      </main>
    );
  }
  return <Inner />;
}

function Inner() {
  const [list, setList] = useState<InquirySummary[] | null>(null);
  const [open, setOpen] = useState<InquiryView | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let alive = true;
    listMyInquiries().then((res) => {
      if (!alive) return;
      if (res.ok) setList(res.data);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, []);

  async function show(id: number) {
    setError("");
    const res = await getMyInquiry(id);
    if (res.ok) setOpen(res.data);
    else setError(res.messages[0] ?? "불러오지 못했습니다.");
  }

  if (open) {
    return (
      <main className={wrap}>
        <button type="button" onClick={() => setOpen(null)} className={`${btn} mb-6 text-[15px]`}>
          목록으로
        </button>
        <Thread inquiry={open} onReply={(b) => replyMine(open.id, b)} onChange={setOpen} />
      </main>
    );
  }

  return (
    <main className={wrap}>
      <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">내 문의</h1>
      <p className="mt-3 text-[15px] text-[#6F6B64]">
        <Link href="/contact" className={btn}>
          새 문의 보내기
        </Link>
      </p>
      {error && (
        <p role="alert" className="mt-4 text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}
      {list && list.length === 0 && <p className="mt-8 text-[16px] text-[#6F6B64]">보낸 문의가 없습니다.</p>}
      {list && list.length > 0 && (
        <ul className="mt-8 border-t border-[#E9E5DD]">
          {list.map((i) => (
            <li key={i.id} className="border-b border-[#E9E5DD]">
              <button type="button" onClick={() => show(i.id)} className="block w-full py-4 text-left">
                <span className="block text-[13px] text-[#6F6B64]">
                  {INQUIRY_CATEGORIES.find(([k]) => k === i.category)?.[1] ?? i.category} ·{" "}
                  <span className={i.status === "answered" ? "font-semibold text-[#8A6E43]" : ""}>
                    {INQUIRY_STATUS[i.status] ?? i.status}
                  </span>
                </span>
                <span className="mt-1 block text-[16px] text-[#292B2F]">{i.subject}</span>
              </button>
            </li>
          ))}
        </ul>
      )}
    </main>
  );
}
