"use client";

import { useState, type FormEvent } from "react";
import { releaseEmailBan } from "@/lib/wedding/api";
import { btn, field } from "./ui";

/** 강제 탈퇴로 막힌 이메일의 재가입 차단을 푼다. 이메일은 기록에 남지 않는다. */
export default function BanRelease() {
  const [email, setEmail] = useState("");
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<{ text: string; error: boolean } | null>(null);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    if (busy || !email.trim() || !reason.trim()) return;
    setBusy(true);
    setMsg(null);
    const res = await releaseEmailBan(email.trim(), reason.trim());
    setBusy(false);
    if (res.ok) {
      setEmail("");
      setReason("");
      setMsg({ text: "재가입 차단을 풀었습니다.", error: false });
    } else {
      setMsg({
        text: res.status === 404 ? "차단된 이메일이 아닙니다." : (res.messages[0] ?? "처리하지 못했습니다."),
        error: true,
      });
    }
  }

  return (
    <form onSubmit={onSubmit} className="mt-12 border-t border-[#E9E5DD] pt-6">
      <h2 className="text-[18px] font-semibold text-[#292B2F]">재가입 차단 풀기</h2>
      <p className="mt-1 text-[14px] leading-5 text-[#6F6B64]">
        강제 탈퇴된 이메일은 다시 가입할 수 없습니다. 잘못 막았을 때만 풉니다.
      </p>
      <div className="mt-3 grid grid-cols-1 gap-4 md:grid-cols-2">
        <input
          type="email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          placeholder="이메일"
          aria-label="차단을 풀 이메일"
          className={field}
        />
        <input
          value={reason}
          onChange={(e) => setReason(e.target.value)}
          maxLength={200}
          placeholder="사유"
          aria-label="사유"
          className={field}
        />
      </div>
      <div className="mt-3 flex items-center gap-4 text-[14px]">
        <button type="submit" disabled={busy || !email.trim() || !reason.trim()} className={btn}>
          차단 풀기
        </button>
        {msg && (
          <span role={msg.error ? "alert" : "status"} className={msg.error ? "text-[#A33B2F]" : "text-[#6F6B64]"}>
            {msg.text}
          </span>
        )}
      </div>
    </form>
  );
}
