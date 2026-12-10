"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useState } from "react";
import { verifyEmail } from "@/lib/auth/api";
import { useAuth } from "@/lib/auth/AuthProvider";

/** 링크를 열자마자 인증하지 않고 버튼을 한 번 누르게 한다. (메일 보안 검사기가 링크를 미리 열어도 소모되지 않게) */
export default function VerifyEmailView() {
  const token = useSearchParams().get("token") ?? "";
  const { user, setUser } = useAuth();
  const [state, setState] = useState<"idle" | "busy" | "done" | "error">("idle");
  const [message, setMessage] = useState("");

  async function onVerify() {
    if (state === "busy") return;
    setState("busy");
    const res = await verifyEmail(token);
    if (res.ok) {
      if (user) setUser({ ...user, emailVerified: true });
      setState("done");
    } else {
      setMessage(res.messages[0] ?? "인증하지 못했습니다. 잠시 후 다시 시도해 주세요.");
      setState("error");
    }
  }

  return (
    <main className="mx-auto w-full max-w-[420px] px-6 pb-24 pt-16 md:pt-24">
      <p className="font-display text-[18px] italic text-[#B99B68]">Verify</p>
      <h1 className="font-serif-kr mt-2 text-[32px] font-medium leading-tight text-[#292B2F]">이메일 인증</h1>

      {!token ? (
        <p className="mt-6 text-[15px] leading-7 text-[#A5483F]">링크가 올바르지 않습니다. 메일의 링크를 다시 열어 주세요.</p>
      ) : state === "done" ? (
        <>
          <p className="mt-6 text-[15px] leading-7 text-[#4A4741]">인증이 끝났습니다. 이제 청첩장을 공개하고 멤버를 초대할 수 있어요.</p>
          <Link href="/my" className="mt-8 inline-block bg-[#292B2F] px-8 py-3 text-[16px] text-[#FAF9F6]">
            내 청첩장으로
          </Link>
        </>
      ) : (
        <>
          <p className="mt-6 text-[15px] leading-7 text-[#89857E]">아래 버튼을 누르면 이메일 인증이 완료됩니다.</p>
          <div aria-live="polite" className="min-h-[1.5rem] pt-3">
            {state === "error" && <p className="text-[14px] text-[#A5483F]">{message}</p>}
          </div>
          <button
            type="button"
            onClick={onVerify}
            disabled={state === "busy"}
            className="mt-2 w-full bg-[#292B2F] py-4 text-[16px] text-[#FAF9F6] hover:bg-[#3A3C41] disabled:opacity-60"
          >
            {state === "busy" ? "처리 중…" : "인증 완료하기"}
          </button>
          {state === "error" && (
            <p className="mt-6 text-[14px] text-[#89857E]">
              로그인한 뒤 &lsquo;내 청첩장&rsquo; 화면에서 인증 메일을 다시 받을 수 있어요.
            </p>
          )}
        </>
      )}
    </main>
  );
}
