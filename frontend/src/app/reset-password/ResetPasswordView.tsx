"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useState, type FormEvent } from "react";
import { confirmPasswordReset } from "@/lib/auth/api";
import { useAuth } from "@/lib/auth/AuthProvider";

const input =
  "block w-full border-0 border-b border-[#D8CFC0] bg-transparent py-3 text-[17px] text-[#292B2F] outline-none placeholder:text-[#B5B0A6] focus:border-[#292B2F]";
const label = "mb-1 block text-[14px] text-[#6F6B64]";

export default function ResetPasswordView() {
  const token = useSearchParams().get("token") ?? "";
  const { setUser } = useAuth();
  const [busy, setBusy] = useState(false);
  const [done, setDone] = useState(false);
  const [error, setError] = useState("");

  async function onSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (busy) return;
    const formEl = e.currentTarget;
    const form = new FormData(formEl);
    const password = String(form.get("password") ?? "");
    if (password !== String(form.get("confirm") ?? "")) {
      setError("비밀번호가 서로 다릅니다.");
      return;
    }
    setBusy(true);
    setError("");
    const res = await confirmPasswordReset(token, password);
    setBusy(false);
    formEl.reset();
    if (res.ok) {
      // 모든 기기가 로그아웃되므로 이 화면의 로그인 상태도 비운다.
      setUser(null);
      setDone(true);
    } else {
      setError(res.messages[0] ?? "바꾸지 못했습니다. 잠시 후 다시 시도해 주세요.");
    }
  }

  return (
    <main className="mx-auto w-full max-w-[420px] px-6 pb-24 pt-16 md:pt-24">
      <p className="font-display text-[18px] italic text-[#B99B68]">Reset</p>
      <h1 className="font-serif-kr mt-2 text-[32px] font-medium leading-tight text-[#292B2F]">비밀번호 재설정</h1>

      {!token ? (
        <p className="mt-6 text-[15px] leading-7 text-[#A5483F]">
          링크가 올바르지 않습니다.{" "}
          <Link href="/forgot-password" className="underline underline-offset-4">
            재설정 메일을 다시 받아 주세요.
          </Link>
        </p>
      ) : done ? (
        <>
          <p className="mt-6 text-[15px] leading-7 text-[#4A4741]">
            비밀번호를 바꿨습니다. 보안을 위해 로그인했던 모든 기기에서 로그아웃되었어요. 새 비밀번호로 로그인해 주세요.
          </p>
          <Link href="/login" className="mt-8 inline-block bg-[#292B2F] px-8 py-3 text-[16px] text-[#FAF9F6]">
            로그인
          </Link>
        </>
      ) : (
        <form onSubmit={onSubmit} className="mt-10" noValidate>
          <div className="mb-7">
            <label htmlFor="password" className={label}>
              새 비밀번호 (8자 이상)
            </label>
            <input id="password" name="password" type="password" autoComplete="new-password" required className={input} />
          </div>
          <div className="mb-3">
            <label htmlFor="confirm" className={label}>
              새 비밀번호 확인
            </label>
            <input id="confirm" name="confirm" type="password" autoComplete="new-password" required className={input} />
          </div>
          <div aria-live="polite" className="min-h-[1.5rem] pt-2">
            {error && <p className="text-[14px] text-[#A5483F]">{error}</p>}
          </div>
          <button
            type="submit"
            disabled={busy}
            className="mt-2 w-full bg-[#292B2F] py-4 text-[16px] text-[#FAF9F6] hover:bg-[#3A3C41] disabled:opacity-60"
          >
            {busy ? "처리 중…" : "비밀번호 바꾸기"}
          </button>
        </form>
      )}
    </main>
  );
}
