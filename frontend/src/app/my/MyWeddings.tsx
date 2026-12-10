"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useEffect, useState, type FormEvent } from "react";
import VerifyBanner from "@/components/auth/VerifyBanner";
import { useAuth } from "@/lib/auth/AuthProvider";
import { loginHref } from "@/lib/auth/redirect";
import { hasTemplate } from "@/lib/invitation/templates";
import CompletionPanel from "./CompletionPanel";
import { ROLE_LABEL } from "@/lib/wedding/labels";
import { createWedding, deleteWedding, listWeddings, type Wedding } from "@/lib/wedding/api";

const input =
  "block w-full border-0 border-b border-[#D8CFC0] bg-transparent py-3 text-[17px] text-[#292B2F] outline-none placeholder:text-[#B5B0A6] focus:border-[#292B2F]";
const label = "mb-1 block text-[14px] text-[#6F6B64]";
const LIMIT = 5;

export default function MyWeddings() {
  const router = useRouter();
  const params = useSearchParams();
  const { user } = useAuth();
  const wanted = params.get("template") ?? "";
  const template = hasTemplate(wanted) ? wanted : "";
  const myPath = template ? `/my?template=${template}` : "/my";

  const [weddings, setWeddings] = useState<Wedding[] | null>(null);
  const [errors, setErrors] = useState<string[]>([]);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!user) return;
    let alive = true;
    listWeddings().then((res) => {
      if (!alive) return;
      if (res.ok) setWeddings(res.data);
      else setErrors(res.messages.length ? res.messages : ["목록을 불러오지 못했습니다."]);
    });
    return () => {
      alive = false;
    };
  }, [user]);

  function editHref(id: number) {
    return `/weddings/${id}/edit${template ? `?template=${template}` : ""}`;
  }

  async function onCreate(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (busy) return;
    const form = new FormData(e.currentTarget);
    const title = String(form.get("title") ?? "").trim();
    if (!title) {
      setErrors(["이름을 입력해 주세요."]);
      return;
    }
    setBusy(true);
    setErrors([]);
    const res = await createWedding({
      title,
      groomCharacter: String(form.get("groom") ?? "").trim() || undefined,
      brideCharacter: String(form.get("bride") ?? "").trim() || undefined,
      world: String(form.get("world") ?? "").trim() || undefined,
    });
    setBusy(false);
    if (!res.ok) {
      setErrors(res.messages.length ? res.messages : ["만들지 못했습니다. 잠시 후 다시 시도해 주세요."]);
      return;
    }
    router.push(editHref(res.data.id));
  }

  async function onDelete(w: Wedding) {
    if (!window.confirm(`"${w.title}"을(를) 삭제할까요? 청첩장도 함께 지워지고 되돌릴 수 없습니다.`)) return;
    const res = await deleteWedding(w.id);
    if (res.ok) setWeddings((list) => (list ?? []).filter((x) => x.id !== w.id));
    else setErrors(res.messages.length ? res.messages : ["삭제하지 못했습니다."]);
  }

  if (user === undefined) return <main className="mx-auto max-w-[560px] px-6 py-24" />;

  if (user === null) {
    return (
      <main className="mx-auto w-full max-w-[560px] px-6 pb-24 pt-16 md:pt-24">
        <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">내 청첩장</h1>
        <p className="mt-3 text-[16px] leading-7 text-[#6F6B64]">
          청첩장을 저장하려면 로그인이 필요합니다. 로그인하면 이 화면으로 돌아옵니다.
        </p>
        <div className="mt-8 flex gap-6 text-[16px]">
          <Link href={loginHref(myPath)} className="underline underline-offset-4">
            로그인
          </Link>
          <Link href={loginHref(myPath, "/signup")} className="underline underline-offset-4">
            회원가입
          </Link>
        </div>
      </main>
    );
  }

  const full = (weddings?.length ?? 0) >= LIMIT;

  return (
    <main className="mx-auto w-full max-w-[560px] px-6 pb-24 pt-16 md:pt-24">
      <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">내 청첩장</h1>
      <VerifyBanner />
      {template && (
        <p className="mt-3 text-[15px] leading-7 text-[#6F6B64]">
          선택한 샘플로 시작합니다. 아래에서 새로 만들거나, 만들어 둔 항목을 고르세요.
        </p>
      )}

      {errors.length > 0 && (
        <ul role="alert" className="mt-6 text-[15px] leading-6 text-[#A33B2F]">
          {errors.map((m) => (
            <li key={m}>{m}</li>
          ))}
        </ul>
      )}

      <section className="mt-10" aria-label="만든 청첩장">
        {weddings === null ? null : weddings.length === 0 ? (
          <p className="text-[15px] text-[#6F6B64]">아직 만든 청첩장이 없습니다.</p>
        ) : (
          <ul className="border-t border-[#E9E5DD]">
            {weddings.map((w) => (
              <li key={w.id} className="border-b border-[#E9E5DD] py-4">
              <div className="flex items-center gap-4">
                <div className="min-w-0 flex-1">
                  <p className="truncate text-[17px] text-[#292B2F]">{w.title}</p>
                  <p className="mt-1 truncate text-[14px] text-[#6F6B64]">
                    {[w.groomCharacter, w.brideCharacter].filter(Boolean).join(" · ") || "이름 미입력"}
                    {w.status === "completed" && " · 예식 완료"}
                    {w.myRole !== "owner" && ` · ${ROLE_LABEL[w.myRole] ?? w.myRole}로 참여 중`}
                  </p>
                </div>
                {w.myPermission !== "read" && (
                  <Link href={editHref(w.id)} className="text-[15px] underline underline-offset-4">
                    편집
                  </Link>
                )}
                <Link href={`/weddings/${w.id}/prepare`} className="text-[15px] underline underline-offset-4">
                  준비
                </Link>
                <Link href={`/weddings/${w.id}/responses`} className="text-[15px] underline underline-offset-4">
                  회신
                </Link>
                <Link href={`/weddings/${w.id}/members`} className="text-[15px] underline underline-offset-4">
                  멤버
                </Link>
                {w.myRole === "owner" && (
                  <button
                    type="button"
                    onClick={() => onDelete(w)}
                    className="text-[14px] text-[#6F6B64] underline underline-offset-4"
                  >
                    삭제
                  </button>
                )}
              </div>
              <CompletionPanel
                wedding={w}
                onChange={(next) => setWeddings((list) => (list ?? []).map((x) => (x.id === next.id ? next : x)))}
              />
              </li>
            ))}
          </ul>
        )}
      </section>

      <section className="mt-14" aria-label="새로 만들기">
        <h2 className="text-[18px] font-semibold text-[#292B2F]">새로 만들기</h2>
        {full ? (
          <p className="mt-3 text-[15px] text-[#6F6B64]">
            청첩장은 {LIMIT}개까지 만들 수 있습니다. 쓰지 않는 항목을 삭제한 뒤 만들어 주세요.
          </p>
        ) : (
          <form onSubmit={onCreate} className="mt-4">
            <label className={label} htmlFor="title">
              이름 (나만 보는 이름)
            </label>
            <input id="title" name="title" required maxLength={100} className={input} placeholder="예: 우리의 언약식" />
            <div className="mt-5 grid grid-cols-2 gap-5">
              <div>
                <label className={label} htmlFor="groom">
                  신랑 캐릭터
                </label>
                <input id="groom" name="groom" maxLength={50} className={input} />
              </div>
              <div>
                <label className={label} htmlFor="bride">
                  신부 캐릭터
                </label>
                <input id="bride" name="bride" maxLength={50} className={input} />
              </div>
            </div>
            <label className={`${label} mt-5`} htmlFor="world">
              서버
            </label>
            <input id="world" name="world" maxLength={30} className={input} />
            <button
              type="submit"
              disabled={busy}
              className="mt-8 w-full bg-[#292B2F] py-3 text-[16px] text-[#FAF9F6] disabled:opacity-50"
            >
              {busy ? "만드는 중…" : "만들고 편집하기"}
            </button>
          </form>
        )}
      </section>

      <p className="mt-16 border-t border-[#E9E5DD] pt-6 text-[14px] text-[#6F6B64]">
        <Link href="/account" className="underline underline-offset-4">
          계정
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
    </main>
  );
}
