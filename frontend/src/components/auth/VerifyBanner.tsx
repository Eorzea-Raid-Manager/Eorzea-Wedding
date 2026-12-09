"use client";

import { useState } from "react";
import { resendVerification } from "@/lib/auth/api";
import { useAuth } from "@/lib/auth/AuthProvider";

/** 이메일 인증 전인 계정에게 안내한다. 인증하면 청첩장 공개와 멤버 초대를 쓸 수 있다. */
export default function VerifyBanner() {
  const { user } = useAuth();
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  if (!user || user.emailVerified) return null;

  async function onResend() {
    if (busy) return;
    setBusy(true);
    setMessage("");
    const res = await resendVerification();
    setBusy(false);
    setMessage(
      res.ok
        ? "인증 메일을 보냈습니다. 메일함(스팸함 포함)을 확인해 주세요."
        : (res.messages[0] ?? "보내지 못했습니다. 잠시 후 다시 시도해 주세요."),
    );
  }

  return (
    <div className="mt-6 border-l-2 border-[#B99B68] bg-[#F5F1E8] px-4 py-3 text-[14px] leading-6 text-[#4A4741]">
      <p>
        이메일 인증을 마치면 청첩장 공개와 멤버 초대를 쓸 수 있습니다. 편집은 지금도 할 수 있어요.
      </p>
      <p className="mt-1 text-[13px] text-[#89857E]">{user.email}으로 보낸 메일의 링크를 열어 주세요.</p>
      <button
        type="button"
        onClick={onResend}
        disabled={busy}
        className="mt-2 text-[13px] underline underline-offset-4 disabled:opacity-50"
      >
        {busy ? "보내는 중…" : "인증 메일 다시 받기"}
      </button>
      <p aria-live="polite" className="mt-1 text-[13px] text-[#8A6E43]">
        {message}
      </p>
    </div>
  );
}
