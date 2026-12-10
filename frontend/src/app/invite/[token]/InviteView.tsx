"use client";

import Link from "next/link";
import { useParams, usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import { loginHref } from "@/lib/auth/redirect";
import { PERMISSION_LABEL, ROLE_LABEL } from "@/lib/wedding/labels";
import { acceptInvite, getInvitePreview, type InvitePreview } from "@/lib/wedding/api";

type State = { kind: "loading" } | { kind: "invalid" } | { kind: "error" } | { kind: "ok"; data: InvitePreview };

export default function InviteView() {
  const { token } = useParams<{ token: string }>();
  const pathname = usePathname();
  const router = useRouter();
  const { user } = useAuth();
  const [state, setState] = useState<State>({ kind: "loading" });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!user) return;
    let alive = true;
    getInvitePreview(token).then((res) => {
      if (!alive) return;
      if (res.ok) setState({ kind: "ok", data: res.data });
      else setState({ kind: res.status === 404 ? "invalid" : "error" });
    });
    return () => {
      alive = false;
    };
  }, [user, token]);

  if (user === undefined) return <main className="mx-auto max-w-[480px] px-6 py-24" />;

  if (user === null) {
    return (
      <main className="mx-auto w-full max-w-[480px] px-6 pb-24 pt-16 md:pt-24">
        <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">초대를 받았습니다</h1>
        <p className="mt-3 text-[16px] leading-7 text-[#6F6B64]">
          로그인하면 이 화면으로 돌아와 합류할 수 있습니다. 계정이 없으면 회원가입 뒤에도 이 화면으로 돌아옵니다.
        </p>
        <div className="mt-8 flex gap-6 text-[16px]">
          <Link href={loginHref(pathname)} className="underline underline-offset-4">
            로그인
          </Link>
          <Link href={loginHref(pathname, "/signup")} className="underline underline-offset-4">
            회원가입
          </Link>
        </div>
      </main>
    );
  }

  async function onAccept() {
    if (busy) return;
    setBusy(true);
    setError("");
    const res = await acceptInvite(token);
    setBusy(false);
    if (!res.ok) {
      setError(res.messages[0] ?? "합류하지 못했습니다. 잠시 후 다시 시도해 주세요.");
      return;
    }
    router.push("/my");
  }

  return (
    <main className="mx-auto w-full max-w-[480px] px-6 pb-24 pt-16 md:pt-24">
      {state.kind === "loading" && <p className="text-[16px] text-[#6F6B64]">불러오는 중…</p>}
      {state.kind === "invalid" && (
        <>
          <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">쓸 수 없는 초대 링크입니다</h1>
          <p className="mt-3 text-[16px] leading-7 text-[#6F6B64]">
            이미 사용했거나, 기간이 지났거나, 취소된 링크입니다. 초대한 분께 새 링크를 요청해 주세요.
          </p>
        </>
      )}
      {state.kind === "error" && (
        <p className="text-[16px] text-[#6F6B64]">불러오지 못했습니다. 잠시 후 다시 시도해 주세요.</p>
      )}
      {state.kind === "ok" && (
        <>
          <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">{state.data.weddingTitle}</h1>
          <p className="mt-3 text-[16px] leading-7 text-[#6F6B64]">
            {state.data.inviterNickname ? `${state.data.inviterNickname}님이 ` : ""}
            {ROLE_LABEL[state.data.role]}로 초대했습니다. 권한은 &lsquo;{PERMISSION_LABEL[state.data.permission]}&rsquo;입니다.
          </p>
          {state.data.alreadyMember ? (
            <>
              <p className="mt-6 text-[15px] text-[#292B2F]">이미 함께하고 있는 웨딩입니다.</p>
              <Link href="/my" className="mt-6 inline-block text-[16px] underline underline-offset-4">
                내 청첩장으로
              </Link>
            </>
          ) : (
            <>
              {error && (
                <p role="alert" className="mt-6 text-[15px] text-[#A33B2F]">
                  {error}
                </p>
              )}
              <button
                type="button"
                onClick={onAccept}
                disabled={busy}
                className="mt-8 w-full bg-[#292B2F] py-3 text-[16px] text-[#FAF9F6] disabled:opacity-50"
              >
                {busy ? "합류하는 중…" : "함께하기"}
              </button>
            </>
          )}
        </>
      )}
    </main>
  );
}
