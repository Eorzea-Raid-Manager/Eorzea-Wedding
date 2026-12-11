"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useEffect, useState, type FormEvent } from "react";
import GoogleButton from "@/components/auth/GoogleButton";
import { fetchProviders, login, register } from "@/lib/auth/api";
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
    lead: "가입하면 입력한 이메일로 인증 링크를 보내 드려요. 인증하면 청첩장 공개와 멤버 초대를 쓸 수 있어요.",
    submit: "가입하고 시작하기",
    switchText: "이미 계정이 있나요?",
    switchLink: "/login",
    switchLabel: "로그인",
  },
} as const;

/** 소셜 로그인에서 돌아올 때 주소에 붙는 오류 코드. */
const SOCIAL_ERRORS: Record<string, string> = {
  google_disabled: "Google 로그인을 아직 사용할 수 없습니다.",
  google_failed: "Google 로그인에 실패했습니다. 잠시 후 다시 시도해 주세요.",
  google_cancelled: "Google 로그인을 취소했습니다.",
  no_account: "가입된 계정이 없습니다. 회원가입 화면에서 약관에 동의하고 시작해 주세요.",
  email_unverified: "Google 계정의 이메일이 확인되지 않아 사용할 수 없습니다.",
  agree_required: "이용약관과 개인정보 처리방침에 동의해 주세요.",
  account_suspended: "운영 정책에 따라 이용이 정지된 계정입니다. 문의 양식(/contact)이나 문의처로 연락해 주세요.",
  email_banned: "이 이메일로는 가입할 수 없습니다. 문의 양식(/contact)이나 문의처로 연락해 주세요.",
  too_many: "시도가 너무 많습니다. 잠시 후 다시 시도해 주세요.",
  social_login_failed: "로그인하지 못했습니다. 잠시 후 다시 시도해 주세요.",
};

const input =
  "block w-full border-0 border-b border-[#D8CFC0] bg-transparent py-3 text-[17px] text-[#292B2F] outline-none placeholder:text-[#B5B0A6] focus:border-[#292B2F]";
const label = "mb-1 block text-[14px] text-[#6F6B64]";

export default function AuthForm({ mode }: { mode: Mode }) {
  const router = useRouter();
  const params = useSearchParams();
  const next = safeNext(params.get("next"));
  const urlError = SOCIAL_ERRORS[params.get("error") ?? ""];
  const { setUser } = useAuth();
  const [errors, setErrors] = useState<string[]>([]);
  const [busy, setBusy] = useState(false);
  const [googleOn, setGoogleOn] = useState(false);
  const [agreed, setAgreed] = useState(false);
  const copy = COPY[mode];

  useEffect(() => {
    let alive = true;
    fetchProviders().then((res) => {
      if (alive && res.ok) setGoogleOn(res.data.google);
    });
    return () => {
      alive = false;
    };
  }, []);

  // 가입 직후에는 이메일 인증 안내가 있는 내 청첩장 화면으로 보낸다.
  const afterAuth = mode === "signup" && next === "/" ? "/my" : next;
  const googleHref =
    `/api/auth/google/start?mode=${mode}${mode === "signup" ? "&agree=1" : ""}` +
    (afterAuth === "/" ? "" : `&next=${encodeURIComponent(afterAuth)}`);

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
    router.push(afterAuth);
  }

  return (
    <main className="mx-auto w-full max-w-[420px] px-6 pb-24 pt-16 md:pt-24">
      <p className="font-display text-[18px] italic text-[#B99B68]">{copy.en}</p>
      <h1 className="font-serif-kr mt-2 text-[32px] font-medium leading-tight text-[#292B2F]">{copy.title}</h1>
      <p className="mt-3 text-[15px] leading-relaxed text-[#6F6B64]">{copy.lead}</p>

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
            <label className="flex items-start gap-3 text-[14px] leading-6 text-[#4A4741]">
              <input
                type="checkbox"
                name="agree"
                checked={agreed}
                onChange={(e) => setAgreed(e.target.checked)}
                className="mt-[5px] h-4 w-4 shrink-0 accent-[#8A6E43]"
              />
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
          {[...(urlError ? [urlError] : []), ...errors].map((m) => (
            <p key={m} className="text-[14px] text-[#A5483F]">
              {m}
            </p>
          ))}
        </div>

        <button
          type="submit"
          disabled={busy}
          className="mt-4 w-full bg-[#292B2F] py-4 text-[16px] text-[#FAF9F6] hover:bg-[#3A3C41] disabled:opacity-60"
        >
          {busy ? "처리 중…" : copy.submit}
        </button>
      </form>

      {googleOn && (
        <div className="mt-8 border-t border-[#E9E5DD] pt-8">
          {mode === "signup" && (
            <p className="mb-4 text-[14px] leading-6 text-[#5E5A54]">
              Google 계정으로 가입하면 이메일 인증 메일을 기다리지 않고 바로 시작할 수 있어요. 메일 주소를 잘못 적을 걱정도 없습니다.
            </p>
          )}
          {mode === "signup" && !agreed ? (
            <>
              <span
                aria-disabled="true"
                className="flex h-11 w-full items-center justify-center border border-[#D8CFC0] text-[15px] text-[#B5B0A6]"
              >
                Google 계정으로 가입하기
              </span>
              <p className="mt-2 text-[14px] text-[#6F6B64]">위의 약관 동의에 체크하면 쓸 수 있어요.</p>
            </>
          ) : (
            <GoogleButton
              href={googleHref}
              label={mode === "signup" ? "Google 계정으로 가입하기" : "Google 계정으로 로그인"}
            />
          )}
        </div>
      )}

      {mode === "login" && (
        <p className="mt-6 text-[14px] text-[#6F6B64]">
          <Link href="/forgot-password" className="underline underline-offset-4">
            비밀번호를 잊으셨나요?
          </Link>
        </p>
      )}

      <p className="mt-8 text-[14px] text-[#6F6B64]">
        {copy.switchText}{" "}
        <Link href={loginHref(next, copy.switchLink)} className="text-[#292B2F] underline underline-offset-4">
          {copy.switchLabel}
        </Link>
      </p>
    </main>
  );
}
