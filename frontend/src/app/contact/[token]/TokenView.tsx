"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { getInquiryByToken, replyByToken, type InquiryView } from "@/lib/inquiry/api";
import { wrap } from "../../sheets/shared";
import Thread from "../Thread";

export default function TokenView() {
  const params = useParams<{ token: string }>();
  const token = params.token;
  const [inquiry, setInquiry] = useState<InquiryView | null>(null);
  const [missing, setMissing] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    let alive = true;
    getInquiryByToken(token).then((res) => {
      if (!alive) return;
      if (res.ok) setInquiry(res.data);
      else if (res.status === 404) setMissing(true);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, [token]);

  if (missing) {
    return (
      <main className={wrap}>
        <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">문의를 찾을 수 없습니다</h1>
        <p className="mt-4 text-[16px] leading-7 text-[#5E5A54]">
          주소가 잘못되었거나, 처리가 끝나고 1년이 지나 지워졌거나, 문의를 보낸 계정이 탈퇴했을 수 있습니다.
        </p>
        <Link href="/contact" className="mt-6 inline-block text-[16px] underline underline-offset-4">
          새 문의 보내기
        </Link>
      </main>
    );
  }
  return (
    <main className={wrap}>
      {error && (
        <p role="alert" className="text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}
      {inquiry && <Thread inquiry={inquiry} onReply={(b) => replyByToken(token, b)} onChange={setInquiry} />}
    </main>
  );
}
