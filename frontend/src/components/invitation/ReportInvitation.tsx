"use client";

import { useState } from "react";
import { reportInvitation } from "@/lib/wedding/api";

export const REPORT_REASONS: Record<string, string> = {
  abuse: "욕설·비방",
  spam: "광고·도배",
  privacy: "개인정보 노출",
  other: "기타",
};

/** 공개 청첩장 아래의 신고 링크. 신고는 운영자에게 전달되고, 신고자의 이름이나 연락처는 받지 않는다. */
export default function ReportInvitation({ slug }: { slug: string }) {
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState("abuse");
  const [detail, setDetail] = useState("");
  const [busy, setBusy] = useState(false);
  const [done, setDone] = useState(false);
  const [error, setError] = useState("");

  async function onSend() {
    if (busy) return;
    setBusy(true);
    setError("");
    const res = await reportInvitation(slug, reason, detail.trim());
    setBusy(false);
    if (res.ok) {
      setDone(true);
      return;
    }
    setError(
      res.status === 429
        ? "잠시 후에 다시 신고해 주세요."
        : res.status === 404
          ? "이미 볼 수 없는 청첩장입니다."
          : (res.messages[0] ?? "보내지 못했습니다. 잠시 후 다시 시도해 주세요."),
    );
  }

  if (done) {
    return <p className="mt-3 text-center text-[14px] text-[#4A4741]">신고를 받았습니다. 운영자가 확인합니다.</p>;
  }

  if (!open) {
    return (
      <p className="mt-3 text-center text-[14px]">
        <button type="button" onClick={() => setOpen(true)} className="text-[#6F6B64] underline underline-offset-4">
          이 청첩장 신고하기
        </button>
      </p>
    );
  }

  return (
    <div className="mx-auto mt-4 max-w-[360px] px-6 text-left text-[14px] text-[#4A4741]">
      <label htmlFor="report-reason" className="block text-[14px] text-[#6F6B64]">
        신고 사유
      </label>
      <select
        id="report-reason"
        value={reason}
        onChange={(e) => setReason(e.target.value)}
        className="mt-1 block w-full border-0 border-b border-[#D8CFC0] bg-transparent py-2 text-[15px] outline-none"
      >
        {Object.entries(REPORT_REASONS).map(([value, label]) => (
          <option key={value} value={value}>
            {label}
          </option>
        ))}
      </select>
      <label htmlFor="report-detail" className="mt-4 block text-[14px] text-[#6F6B64]">
        내용 (선택, 300자까지)
      </label>
      <textarea
        id="report-detail"
        value={detail}
        onChange={(e) => setDetail(e.target.value)}
        maxLength={300}
        rows={3}
        className="mt-1 block w-full resize-none border-0 border-b border-[#D8CFC0] bg-transparent py-2 text-[15px] outline-none"
      />
      <p aria-live="polite" className="mt-2 min-h-[1.25rem] text-[14px] text-[#A33B2F]">
        {error}
      </p>
      <div className="mt-2 flex gap-5">
        <button type="button" onClick={onSend} disabled={busy} className="underline underline-offset-4 disabled:opacity-50">
          {busy ? "보내는 중…" : "신고하기"}
        </button>
        <button type="button" onClick={() => setOpen(false)} className="text-[#6F6B64] underline underline-offset-4">
          취소
        </button>
      </div>
    </div>
  );
}
