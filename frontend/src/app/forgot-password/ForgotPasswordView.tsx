"use client";

import Link from "next/link";
import { useState, type FormEvent } from "react";
import { requestPasswordReset } from "@/lib/auth/api";

const input =
  "block w-full border-0 border-b border-[#D8CFC0] bg-transparent py-3 text-[16px] text-[#292B2F] outline-none placeholder:text-[#B5B0A6] focus:border-[#292B2F]";

export default function ForgotPasswordView() {
  const [busy, setBusy] = useState(false);
  const [sent, setSent] = useState(false);
  const [error, setError] = useState("");

  async function onSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (busy) return;
    const email = String(new FormData(e.currentTarget).get("email") ?? "").trim();
    setBusy(true);
    setError("");
    const res = await requestPasswordReset(email);
    setBusy(false);
    if (res.ok) setSent(true);
    else setError(res.messages[0] ?? "요청하지 못했습니다. 잠시 후 다시 시도해 주세요.");
  }

  return (
    <main className="mx-auto w-full max-w-[420px] px-6 pb-24 pt-16 md:pt-24">
      <p className="font-display text-[18px] italic text-[#B99B68]">Reset</p>
      <h1 className="font-serif-kr mt-2 text-[32px] font-medium leading-tight text-[#292B2F]">비밀번호 찾기</h1>

      {sent ? (
        <p className="mt-6 text-[14px] leading-7 text-[#4A4741]">
          입력한 이메일로 가입한 계정이 있다면 재설정 메일을 보냈습니다. 링크는 1시간 동안 한 번만 쓸 수 있어요. 메일이 오지
          않으면 스팸함도 확인해 주세요.
        </p>
      ) : (
        <form onSubmit={onSubmit} className="mt-10" noValidate>
          <p className="mb-7 text-[14px] leading-relaxed text-[#89857E]">
            가입한 이메일을 입력하면 비밀번호를 다시 정하는 링크를 보내 드려요.
          </p>
          <label htmlFor="email" className="mb-1 block text-[12px] text-[#89857E]">
            이메일
          </label>
          <input id="email" name="email" type="email" autoComplete="email" required className={input} />
          <div aria-live="polite" className="min-h-[1.5rem] pt-3">
            {error && <p className="text-[13px] text-[#A5483F]">{error}</p>}
          </div>
          <button
            type="submit"
            disabled={busy}
            className="mt-2 w-full bg-[#292B2F] py-4 text-[15px] text-[#FAF9F6] hover:bg-[#3A3C41] disabled:opacity-60"
          >
            {busy ? "보내는 중…" : "재설정 메일 받기"}
          </button>
        </form>
      )}

      <p className="mt-8 text-[13px] text-[#89857E]">
        <Link href="/login" className="text-[#292B2F] underline underline-offset-4">
          로그인으로 돌아가기
        </Link>
      </p>
    </main>
  );
}
