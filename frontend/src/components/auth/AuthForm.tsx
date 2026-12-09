"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useState, type FormEvent } from "react";
import { login, register } from "@/lib/auth/api";
import { useAuth } from "@/lib/auth/AuthProvider";
import { loginHref, safeNext } from "@/lib/auth/redirect";

type Mode = "login" | "signup";

const COPY = {
  login: {
    en: "Sign in",
    title: "로그인",
    lead: "청첩장을 저장하고 이어서 만들 수 있어요.",
    submit: "로그인",
    switchText: "아직 계정이 없나요?",
    switchLink: "/signup",
    switchLabel: "회원가입",
  },
  signup: {
    en: "Sign up",
    title: "회원가입",
    lead: "이메일만 있으면 바로 시작할 수 있어요.",
    submit: "가입하고 시작하기",
    switchText: "이미 계정이 있나요?",
    switchLink: "/login",
    switchLabel: "로그인",
  },
} as const;

const input =
  "block w-full border-0 border-b border-[#D8CFC0] bg-transparent py-3 text-[16px] text-[#292B2F] outline-none placeholder:text-[#B5B0A6] focus:border-[#292B2F]";
const label = "mb-1 block text-[12px] text-[#89857E]";

export default function AuthForm({ mode }: { mode: Mode }) {
  const router = useRouter();
  const next = safeNext(useSearchParams().get("next"));
  const { setUser } = useAuth();
  const [errors, setErrors] = useState<string[]>([]);
  const [busy, setBusy] = useState(false);
  const copy = COPY[mode];

  // 이동한 화면은 숨겨진 채 보존되므로, 비밀번호가 입력칸에 남지 않게 직접 비운다.
  function clearPassword(formEl: HTMLFormElement) {
    const field = formEl.elements.namedItem("password");
    if (field instanceof HTMLInputElement) field.value = "";
  }

  async function onSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (busy) return;
    const formEl = e.currentTarget;
    const form = new FormData(formEl);
    const email = String(form.get("email") ?? "").trim();
    const password = String(form.get("password") ?? "");
    if (mode === "signup" && form.get("agree") !== "on") {
      setErrors(["이용약관과 개인정보 처리방침에 동의해 주세요."]);
      return;
    }
    setBusy(true);
    setErrors([]);

    if (mode === "signup") {
      const nickname = String(form.get("nickname") ?? "").trim();
      const world = String(form.get("world") ?? "").trim();
      const created = await register(email, password, nickname, world);
      if (!created.ok) {
        setBusy(false);
        clearPassword(formEl);
        setErrors(created.messages.length ? created.messages : ["가입하지 못했습니다. 잠시 후 다시 시도해 주세요."]);
        return;
      }
    }

    const res = await login(email, password);
    setBusy(false);
    clearPassword(formEl);
    if (!res.ok) {
      setErrors(
        res.status === 401
          ? ["이메일 또는 비밀번호가 올바르지 않습니다."]
          : res.messages.length
            ? res.messages
            : ["로그인하지 못했습니다. 잠시 후 다시 시도해 주세요."],
      );
      return;
    }
    formEl.reset();
    setUser(res.data);
    router.push(next);
  }

  return (
    <main className="mx-auto w-full max-w-[420px] px-6 pb-24 pt-16 md:pt-24">
      <p className="font-display text-[18px] italic text-[#B99B68]">{copy.en}</p>
      <h1 className="font-serif-kr mt-2 text-[32px] font-medium leading-tight text-[#292B2F]">{copy.title}</h1>
      <p className="mt-3 text-[14px] leading-relaxed text-[#89857E]">{copy.lead}</p>

      <form onSubmit={onSubmit} className="mt-10" noValidate>
        <div className="mb-7">
          <label htmlFor="email" className={label}>
            이메일
          </label>
          <input id="email" name="email" type="email" autoComplete="email" required className={input} />
        </div>
        {mode === "signup" && (
          <div className="mb-7">
            <label htmlFor="nickname" className={label}>
              닉네임 (2~20자)
            </label>
            <input id="nickname" name="nickname" type="text" autoComplete="nickname" required className={input} />
          </div>
        )}
        {mode === "signup" && (
          <div className="mb-7">
            <label htmlFor="world" className={label}>
              서버 (선택, 닉네임 옆에 표시)
            </label>
            <input id="world" name="world" type="text" maxLength={30} placeholder="예: 톤베리" className={input} />
          </div>
        )}
        <div className="mb-7">
          <label htmlFor="password" className={label}>
            비밀번호{mode === "signup" ? " (8자 이상)" : ""}
          </label>
          <input
            id="password"
            name="password"
            type="password"
            autoComplete={mode === "signup" ? "new-password" : "current-password"}
            required
            className={input}
          />
        </div>

        {mode === "signup" && (
          <div className="mb-3">
            <label className="flex items-start gap-3 text-[13px] leading-6 text-[#4A4741]">
              <input type="checkbox" name="agree" className="mt-[5px] h-4 w-4 shrink-0 accent-[#8A6E43]" />
              <span>
                <Link href="/terms" target="_blank" className="underline underline-offset-4">
                  이용약관
                </Link>
                과{" "}
                <Link href="/privacy" target="_blank" className="underline underline-offset-4">
                  개인정보 처리방침
                </Link>
                을 읽었고 동의합니다. (필수, 만 14세 이상)
              </span>
            </label>
          </div>
        )}

        <div aria-live="polite" className="min-h-[1.5rem]">
          {errors.map((m) => (
            <p key={m} className="text-[13px] text-[#A5483F]">
              {m}
            </p>
          ))}
        </div>

        <button
          type="submit"
          disabled={busy}
          className="mt-4 w-full bg-[#292B2F] py-4 text-[15px] text-[#FAF9F6] hover:bg-[#3A3C41] disabled:opacity-60"
        >
          {busy ? "처리 중…" : copy.submit}
        </button>
      </form>

      <p className="mt-8 text-[13px] text-[#89857E]">
        {copy.switchText}{" "}
        <Link href={loginHref(next, copy.switchLink)} className="text-[#292B2F] underline underline-offset-4">
          {copy.switchLabel}
        </Link>
      </p>
    </main>
  );
}
