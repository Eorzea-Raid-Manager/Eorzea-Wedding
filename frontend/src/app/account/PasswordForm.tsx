"use client";

import Link from "next/link";
import { useState, type FormEvent } from "react";
import { changePassword } from "@/lib/auth/api";
import { useAuth } from "@/lib/auth/AuthProvider";

const input =
  "block w-full border-0 border-b border-[#D8CFC0] bg-transparent py-3 text-[17px] text-[#292B2F] outline-none placeholder:text-[#B5B0A6] focus:border-[#292B2F]";
const label = "mb-1 block text-[14px] text-[#89857E]";

/** 로그인한 상태에서 비밀번호를 바꾼다. 소셜로만 가입한 계정은 재설정 링크로 안내한다. */
export default function PasswordForm() {
  const { user, setUser } = useAuth();
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<{ text: string; error: boolean } | null>(null);

  if (!user) return null;

  if (!user.hasPassword) {
    return (
      <section className="mt-10 border-t border-[#E9E5DD] pt-8">
        <h2 className="text-[17px] font-semibold text-[#292B2F]">비밀번호</h2>
        <p className="mt-2 text-[14px] leading-6 text-[#89857E]">
          비밀번호 없이 가입한 계정입니다. 비밀번호로도 로그인하고 싶다면{" "}
          <Link href="/forgot-password" className="underline underline-offset-4">
            비밀번호 재설정
          </Link>
          으로 만들 수 있습니다.
        </p>
      </section>
    );
  }

  async function onSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (busy) return;
    const formEl = e.currentTarget;
    const form = new FormData(formEl);
    const current = String(form.get("current") ?? "");
    const next = String(form.get("next") ?? "");
    const again = String(form.get("again") ?? "");
    if (!current || !next) return setMsg({ text: "현재 비밀번호와 새 비밀번호를 입력해 주세요.", error: true });
    if (next.length < 8) return setMsg({ text: "새 비밀번호는 8자 이상으로 입력해 주세요.", error: true });
    if (next !== again) return setMsg({ text: "새 비밀번호가 서로 다릅니다.", error: true });
    setBusy(true);
    setMsg(null);
    const res = await changePassword(current, next);
    setBusy(false);
    if (res.ok) {
      formEl.reset();
      setUser(res.data);
      setMsg({ text: "비밀번호를 바꿨습니다. 다른 기기에서는 로그아웃됩니다.", error: false });
    } else {
      setMsg({
        text:
          res.status === 429
            ? "시도가 너무 많습니다. 잠시 후 다시 시도해 주세요."
            : (res.messages[0] ?? "바꾸지 못했습니다. 잠시 후 다시 시도해 주세요."),
        error: true,
      });
    }
  }

  return (
    <section className="mt-10 border-t border-[#E9E5DD] pt-8">
      <h2 className="text-[17px] font-semibold text-[#292B2F]">비밀번호 바꾸기</h2>
      <form onSubmit={onSubmit} className="mt-4" noValidate>
        <label htmlFor="pw-current" className={label}>
          현재 비밀번호
        </label>
        <input id="pw-current" name="current" type="password" autoComplete="current-password" className={input} />
        <div className="mt-4 grid grid-cols-2 gap-5">
          <div>
            <label htmlFor="pw-next" className={label}>
              새 비밀번호 (8자 이상)
            </label>
            <input id="pw-next" name="next" type="password" autoComplete="new-password" className={input} />
          </div>
          <div>
            <label htmlFor="pw-again" className={label}>
              새 비밀번호 확인
            </label>
            <input id="pw-again" name="again" type="password" autoComplete="new-password" className={input} />
          </div>
        </div>
        <div className="mt-4 flex items-center gap-4">
          <button
            type="submit"
            disabled={busy}
            className="bg-[#292B2F] px-5 py-2 text-[15px] text-[#FAF9F6] disabled:opacity-50"
          >
            {busy ? "바꾸는 중…" : "비밀번호 바꾸기"}
          </button>
          {msg && (
            <span
              role={msg.error ? "alert" : "status"}
              className={`text-[14px] ${msg.error ? "text-[#A33B2F]" : "text-[#89857E]"}`}
            >
              {msg.text}
            </span>
          )}
        </div>
      </form>
    </section>
  );
}
