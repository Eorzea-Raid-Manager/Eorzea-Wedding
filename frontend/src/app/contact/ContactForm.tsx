"use client";

import Link from "next/link";
import { useState, type FormEvent } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import { createInquiry, INQUIRY_CATEGORIES, MAX_BODY } from "@/lib/inquiry/api";
import { areaInput, btn, textInput, wrap } from "../sheets/shared";

export default function ContactForm() {
  const { user } = useAuth();
  const [category, setCategory] = useState("use");
  const [email, setEmail] = useState("");
  const [subject, setSubject] = useState("");
  const [body, setBody] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [done, setDone] = useState<{ token: string } | null>(null);

  if (user === undefined) return <main className={wrap} />;
  const member = user !== null;

  async function submit(e: FormEvent) {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    setError("");
    const res = await createInquiry({
      category,
      email: member ? "" : email.trim(),
      subject: subject.trim(),
      body: body.trim(),
    });
    setBusy(false);
    if (res.ok) setDone({ token: res.data.accessToken });
    else setError(res.messages[0] ?? "보내지 못했습니다.");
  }

  if (done) {
    return (
      <main className={wrap}>
        <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">문의를 받았습니다</h1>
        <p className="mt-4 text-[16px] leading-7 text-[#5E5A54]">
          답변이 등록되면 {member ? "가입한 이메일" : "적어 주신 이메일"}로 알려 드립니다. 답변 내용은 사이트에서 확인합니다.
        </p>
        <p className="mt-4 text-[16px] leading-7 text-[#5E5A54]">
          아래 주소에서 문의와 답변을 볼 수 있습니다. 이 주소를 아는 사람은 문의를 볼 수 있으니 다른 사람에게 알리지 마세요.
        </p>
        <Link href={`/contact/${done.token}`} className="mt-6 inline-block text-[16px] underline underline-offset-4">
          내 문의 보기
        </Link>
      </main>
    );
  }

  return (
    <main className={wrap}>
      <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">문의</h1>
      <p className="mt-3 max-w-[560px] text-[16px] leading-7 text-[#5E5A54]">
        이용 중 궁금한 점이나 불편한 점, 권리침해·개인정보 요청을 남겨 주세요. 로그인하지 않아도 보낼 수 있습니다.
      </p>
      {member && (
        <p className="mt-2 text-[15px] text-[#6F6B64]">
          <Link href="/contact/mine" className={btn}>
            내 문의 보기
          </Link>
        </p>
      )}

      <form onSubmit={submit} className="mt-10 max-w-[560px]">
        <fieldset>
          <legend className="text-[14px] font-semibold text-[#292B2F]">문의 종류</legend>
          <div className="mt-2 flex flex-wrap gap-x-5 gap-y-2 text-[15px]">
            {INQUIRY_CATEGORIES.map(([k, label]) => (
              <label key={k} className="flex items-center gap-2">
                <input type="radio" name="category" value={k} checked={category === k} onChange={() => setCategory(k)} />
                {label}
              </label>
            ))}
          </div>
        </fieldset>

        {!member && (
          <div className="mt-6">
            <label htmlFor="email" className="text-[14px] font-semibold text-[#292B2F]">
              답변을 받을 이메일
            </label>
            <input
              id="email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              maxLength={254}
              required
              autoComplete="email"
              className={textInput}
            />
          </div>
        )}
        {member && (
          <p className="mt-6 text-[14px] text-[#6F6B64]">답변은 가입한 이메일({user.email})로 알려 드립니다.</p>
        )}

        <div className="mt-6">
          <label htmlFor="subject" className="text-[14px] font-semibold text-[#292B2F]">
            제목
          </label>
          <input
            id="subject"
            value={subject}
            onChange={(e) => setSubject(e.target.value)}
            maxLength={100}
            required
            className={textInput}
          />
        </div>

        <div className="mt-6">
          <label htmlFor="body" className="text-[14px] font-semibold text-[#292B2F]">
            내용
          </label>
          <textarea
            id="body"
            value={body}
            onChange={(e) => setBody(e.target.value)}
            maxLength={MAX_BODY}
            rows={7}
            required
            className={`${areaInput} mt-2`}
          />
          <p className="mt-1 text-right text-[13px] text-[#6F6B64] tabular-nums">
            {body.length}/{MAX_BODY}
          </p>
        </div>

        <p className="mt-4 border-l-2 border-[#B99B68] pl-3 text-[14px] leading-6 text-[#5E5A54]">
          답변을 드리기 위해 이메일과 문의 내용을 받고, 처리가 끝나면 1년 뒤에 지웁니다. 비밀번호나 주민등록번호 같은 정보는 적지 마세요. 자세한 내용은{" "}
          <Link href="/privacy" className="underline underline-offset-4">
            개인정보 처리방침
          </Link>
          에 있습니다.
        </p>

        {error && (
          <p role="alert" className="mt-4 text-[15px] text-[#A33B2F]">
            {error}
          </p>
        )}
        <button
          type="submit"
          disabled={busy || !subject.trim() || !body.trim()}
          className="mt-6 h-11 bg-[#292B2F] px-6 text-[15px] text-[#E9E5DD] disabled:opacity-50"
        >
          {busy ? "보내는 중" : "문의 보내기"}
        </button>
      </form>
    </main>
  );
}
