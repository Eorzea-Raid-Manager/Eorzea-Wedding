"use client";

import VerifyBanner from "@/components/auth/VerifyBanner";
import NotifyForm from "./NotifyForm";
import PasswordForm from "./PasswordForm";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { updateProfile, withdraw } from "@/lib/auth/api";
import { useAuth } from "@/lib/auth/AuthProvider";
import { displayName } from "@/lib/auth/name";
import { loginHref } from "@/lib/auth/redirect";

const input =
  "block w-full border-0 border-b border-[#D8CFC0] bg-transparent py-3 text-[17px] text-[#292B2F] outline-none placeholder:text-[#B5B0A6] focus:border-[#292B2F]";
const label = "mb-1 block text-[14px] text-[#6F6B64]";

export default function AccountView() {
  const router = useRouter();
  const { user, setUser } = useAuth();
  const [errors, setErrors] = useState<string[]>([]);
  const [shared, setShared] = useState(false);
  const [busy, setBusy] = useState(false);
  const [profileBusy, setProfileBusy] = useState(false);
  const [profileMsg, setProfileMsg] = useState<{ text: string; error: boolean } | null>(null);

  async function onProfile(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (profileBusy) return;
    const form = new FormData(e.currentTarget);
    setProfileBusy(true);
    setProfileMsg(null);
    const res = await updateProfile(String(form.get("nickname") ?? "").trim(), String(form.get("world") ?? "").trim());
    setProfileBusy(false);
    if (res.ok) {
      setUser(res.data);
      setProfileMsg({ text: "저장했습니다.", error: false });
    } else {
      setProfileMsg({ text: res.messages[0] ?? "저장하지 못했습니다. 잠시 후 다시 시도해 주세요.", error: true });
    }
  }

  async function onWithdraw(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (busy) return;
    const formEl = e.currentTarget;
    const form = new FormData(formEl);
    const password = String(form.get("password") ?? "");
    if (form.get("confirm") !== "on") {
      setErrors(["삭제 내용을 확인했다는 항목에 체크해 주세요."]);
      return;
    }
    if (!password) {
      setErrors([user && !user.hasPassword ? "가입한 이메일 주소를 입력해 주세요." : "비밀번호를 입력해 주세요."]);
      return;
    }
    setBusy(true);
    setErrors([]);
    setShared(false);
    const res = await withdraw(password);
    setBusy(false);
    const field = formEl.elements.namedItem("password");
    if (field instanceof HTMLInputElement) field.value = "";
    if (!res.ok) {
      setShared(res.code === "shared_wedding");
      setErrors(
        res.status === 429
          ? ["시도가 너무 많습니다. 잠시 후 다시 시도해 주세요."]
          : res.messages.length
            ? res.messages
            : ["탈퇴하지 못했습니다. 잠시 후 다시 시도해 주세요."],
      );
      return;
    }
    router.replace("/account/done");
    setUser(null);
  }

  if (user === undefined) return <main className="mx-auto max-w-[560px] px-6 py-24" />;

  if (user === null) {
    return (
      <main className="mx-auto w-full max-w-[560px] px-6 pb-24 pt-16 md:pt-24">
        <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">계정</h1>
        <p className="mt-3 text-[16px] leading-7 text-[#6F6B64]">로그인한 뒤에 볼 수 있습니다.</p>
        <Link href={loginHref("/account")} className="mt-8 inline-block text-[16px] underline underline-offset-4">
          로그인
        </Link>
      </main>
    );
  }

  return (
    <main className="mx-auto w-full max-w-[560px] px-6 pb-24 pt-16 md:pt-24">
      <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">계정</h1>
      <VerifyBanner />
      <dl className="mt-8 grid grid-cols-[72px_1fr] gap-y-3 border-t border-[#E9E5DD] pt-6 text-[16px]">
        <dt className="text-[#6F6B64]">이메일</dt>
        <dd className="break-all text-[#292B2F]">{user.email}</dd>
        <dt className="text-[#6F6B64]">표시 이름</dt>
        <dd className="break-all text-[#292B2F]">{displayName(user)}</dd>
      </dl>

      <form onSubmit={onProfile} className="mt-8" noValidate>
        <div className="grid grid-cols-2 gap-5">
          <div>
            <label htmlFor="nickname" className={label}>
              닉네임 (2~20자)
            </label>
            <input
              id="nickname"
              name="nickname"
              defaultValue={user.nickname}
              maxLength={20}
              required
              className={input}
            />
          </div>
          <div>
            <label htmlFor="world" className={label}>
              서버 (선택)
            </label>
            <input id="world" name="world" defaultValue={user.world ?? ""} maxLength={30} className={input} />
          </div>
        </div>
        <div className="mt-4 flex items-center gap-4">
          <button
            type="submit"
            disabled={profileBusy}
            className="bg-[#292B2F] px-5 py-2 text-[15px] text-[#FAF9F6] disabled:opacity-50"
          >
            {profileBusy ? "저장 중…" : "저장"}
          </button>
          {profileMsg && (
            <span
              role={profileMsg.error ? "alert" : "status"}
              className={`text-[14px] ${profileMsg.error ? "text-[#A33B2F]" : "text-[#6F6B64]"}`}
            >
              {profileMsg.text}
            </span>
          )}
        </div>
      </form>
      <NotifyForm />
      <PasswordForm />
      <p className="mt-6 text-[14px] text-[#6F6B64]">
        <Link href="/my" className="underline underline-offset-4">
          내 청첩장
        </Link>
        <span className="mx-2">·</span>
        <Link href="/terms" className="underline underline-offset-4">
          이용약관
        </Link>
        <span className="mx-2">·</span>
        <Link href="/privacy" className="underline underline-offset-4">
          개인정보 처리방침
        </Link>
      </p>

      <section className="mt-16 border-t border-[#E9E5DD] pt-10" aria-labelledby="withdraw-title">
        <h2 id="withdraw-title" className="text-[18px] font-semibold text-[#292B2F]">
          회원 탈퇴
        </h2>
        <p className="mt-3 text-[15px] leading-7 text-[#5E5A54]">탈퇴하면 아래 내용이 바로 삭제되고, 되돌릴 수 없습니다.</p>
        <ul className="mt-3 list-disc space-y-1 pl-5 text-[15px] leading-7 text-[#5E5A54] marker:text-[#B99B68]">
          <li>내가 만든 웨딩과 청첩장, 올린 사진</li>
          <li>그 청첩장에 하객이 남긴 참석 회신과 방명록</li>
          <li>계정 정보(이메일, 닉네임)와 로그인 기록</li>
        </ul>
        <p className="mt-3 text-[15px] leading-7 text-[#5E5A54]">
          다른 사람이 만든 웨딩에 참여만 한 경우에는 내 참여 기록만 지워지고, 그 웨딩은 그대로 남습니다. 함께 편집 중인
          멤버가 있는 웨딩을 만들었다면 멤버를 먼저 내보내거나 웨딩을 삭제해야 합니다.
        </p>

        <form onSubmit={onWithdraw} className="mt-8" noValidate>
          <label htmlFor="password" className={label}>
            {user && !user.hasPassword ? "가입한 이메일 주소 입력 (Google로 가입한 계정은 비밀번호가 없습니다)" : "비밀번호 확인"}
          </label>
          <input
            id="password"
            name="password"
            type={user && !user.hasPassword ? "email" : "password"}
            autoComplete={user && !user.hasPassword ? "off" : "current-password"}
            required
            className={input}
          />
          <label className="mt-6 flex items-start gap-3 text-[15px] leading-6 text-[#4A4741]">
            <input type="checkbox" name="confirm" className="mt-[5px] h-4 w-4 shrink-0 accent-[#A33B2F]" />
            <span>위 내용을 확인했고, 탈퇴하면 되돌릴 수 없다는 것을 이해했습니다.</span>
          </label>

          <div aria-live="polite" className="mt-5 min-h-[1.5rem]">
            {errors.map((m) => (
              <p key={m} className="text-[14px] text-[#A33B2F]">
                {m}
              </p>
            ))}
            {shared && (
              <Link href="/my" className="mt-1 inline-block text-[14px] underline underline-offset-4">
                내 청첩장에서 멤버 정리하기
              </Link>
            )}
          </div>

          <button
            type="submit"
            disabled={busy}
            className="mt-4 w-full border border-[#A33B2F] py-3 text-[16px] text-[#A33B2F] hover:bg-[#A33B2F] hover:text-[#FAF9F6] disabled:opacity-50"
          >
            {busy ? "처리 중…" : "탈퇴하기"}
          </button>
        </form>
      </section>
    </main>
  );
}
