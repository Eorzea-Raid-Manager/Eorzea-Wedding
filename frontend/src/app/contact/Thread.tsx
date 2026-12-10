"use client";

import Link from "next/link";
import { useState, type FormEvent } from "react";
import {
  INQUIRY_CATEGORIES,
  INQUIRY_STATUS,
  MAX_BODY,
  type InquiryView,
} from "@/lib/inquiry/api";
import type { ApiResult } from "@/lib/auth/api";
import { areaInput, btn } from "../sheets/shared";

function time(iso: string): string {
  const d = new Date(iso);
  const p = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}.${p(d.getMonth() + 1)}.${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`;
}

/** 문의 한 건의 대화와 추가로 글을 남기는 칸. 문의 주소로 볼 때와 내 문의로 볼 때 같이 쓴다. */
export default function Thread({
  inquiry,
  onReply,
  onChange,
}: {
  inquiry: InquiryView;
  onReply: (body: string) => Promise<ApiResult<InquiryView>>;
  onChange: (next: InquiryView) => void;
}) {
  const [body, setBody] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const category = INQUIRY_CATEGORIES.find(([k]) => k === inquiry.category)?.[1] ?? inquiry.category;

  async function submit(e: FormEvent) {
    e.preventDefault();
    if (busy || !body.trim()) return;
    setBusy(true);
    setError("");
    const res = await onReply(body.trim());
    setBusy(false);
    if (res.ok) {
      setBody("");
      onChange(res.data);
    } else {
      setError(res.messages[0] ?? "보내지 못했습니다.");
    }
  }

  return (
    <section>
      <p className="text-[14px] text-[#6F6B64]">
        {category} · {INQUIRY_STATUS[inquiry.status] ?? inquiry.status} · {time(inquiry.createdAt)}
      </p>
      <h1 className="mt-2 font-serif-kr text-[26px] leading-tight text-[#292B2F] md:text-[30px]">{inquiry.subject}</h1>

      <ol className="mt-8 border-t border-[#E9E5DD]">
        {inquiry.messages.map((m, i) => (
          <li key={i} className="border-b border-[#E9E5DD] py-5">
            <p className="text-[14px] text-[#6F6B64]">
              <span className={m.sender === "admin" ? "font-semibold text-[#8A6E43]" : "text-[#292B2F]"}>
                {m.sender === "admin" ? "운영자" : "나"}
              </span>
              <span className="ml-3">{time(m.createdAt)}</span>
            </p>
            <p className="mt-2 whitespace-pre-wrap text-[16px] leading-7 text-[#292B2F]">{m.body}</p>
          </li>
        ))}
      </ol>

      {inquiry.canReply ? (
        <form onSubmit={submit} className="mt-8">
          <label htmlFor="reply" className="text-[14px] font-semibold text-[#292B2F]">
            추가로 남기기
          </label>
          <textarea
            id="reply"
            value={body}
            onChange={(e) => setBody(e.target.value)}
            maxLength={MAX_BODY}
            rows={4}
            className={`${areaInput} mt-2`}
          />
          <div className="mt-3 flex items-center gap-4">
            <button type="submit" disabled={busy || !body.trim()} className="h-11 bg-[#292B2F] px-5 text-[15px] text-[#E9E5DD] disabled:opacity-50">
              {busy ? "보내는 중" : "보내기"}
            </button>
            <span className="text-[13px] text-[#6F6B64] tabular-nums">
              {body.length}/{MAX_BODY}
            </span>
          </div>
          {error && (
            <p role="alert" className="mt-3 text-[15px] text-[#A33B2F]">
              {error}
            </p>
          )}
        </form>
      ) : (
        <p className="mt-8 text-[15px] leading-7 text-[#6F6B64]">
          {inquiry.status === "done"
            ? "처리가 끝난 문의입니다. 다른 내용은 새 문의로 보내 주세요."
            : "한 문의에 남길 수 있는 글 수를 넘었습니다. 새 문의로 보내 주세요."}{" "}
          <Link href="/contact" className={btn}>
            새 문의 보내기
          </Link>
        </p>
      )}
    </section>
  );
}
