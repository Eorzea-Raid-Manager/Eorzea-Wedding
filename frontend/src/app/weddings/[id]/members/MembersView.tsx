"use client";

import Link from "next/link";
import { useParams, usePathname, useRouter } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import { loginHref } from "@/lib/auth/redirect";
import { formatDate, PERMISSION_LABEL, ROLE_LABEL } from "@/lib/wedding/labels";
import {
  changeMemberPermission,
  createInvite,
  listInvites,
  listMembers,
  removeMember,
  revokeInvite,
  type InviteCreated,
  type Member,
  type PendingInvite,
} from "@/lib/wedding/api";

const select =
  "border-0 border-b border-[#D8CFC0] bg-transparent py-2 text-[15px] text-[#292B2F] outline-none focus:border-[#292B2F]";

export default function MembersView() {
  const { id } = useParams<{ id: string }>();
  const weddingId = Number(id);
  const pathname = usePathname();
  const router = useRouter();
  const { user } = useAuth();

  const [members, setMembers] = useState<Member[] | null>(null);
  const [invites, setInvites] = useState<PendingInvite[]>([]);
  const [error, setError] = useState("");
  const [created, setCreated] = useState<InviteCreated | null>(null);
  const [copied, setCopied] = useState(false);
  const [role, setRole] = useState<"partner" | "helper">("partner");
  const [permission, setPermission] = useState<"read" | "write">("write");
  const [busy, setBusy] = useState(false);

  const me = members?.find((m) => m.me) ?? null;
  const isOwner = me?.role === "owner";

  const load = useCallback(async () => {
    const res = await listMembers(weddingId);
    if (!res.ok) {
      setError(res.status === 404 ? "찾을 수 없는 청첩장입니다." : (res.messages[0] ?? "불러오지 못했습니다."));
      return;
    }
    setMembers(res.data);
    if (res.data.some((m) => m.me && m.role === "owner")) {
      const inv = await listInvites(weddingId);
      if (inv.ok) setInvites(inv.data);
    }
  }, [weddingId]);

  useEffect(() => {
    if (!user || !Number.isInteger(weddingId)) return;
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void load();
  }, [user, weddingId, load]);

  if (user === undefined) return <main className="mx-auto max-w-[560px] px-6 py-24" />;

  if (user === null) {
    return (
      <main className="mx-auto w-full max-w-[560px] px-6 pb-24 pt-16 md:pt-24">
        <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">함께하는 사람</h1>
        <p className="mt-3 text-[16px] leading-7 text-[#6F6B64]">로그인이 필요합니다.</p>
        <Link href={loginHref(pathname)} className="mt-8 inline-block text-[16px] underline underline-offset-4">
          로그인
        </Link>
      </main>
    );
  }

  async function onCreate() {
    if (busy) return;
    setBusy(true);
    setError("");
    setCopied(false);
    const res = await createInvite(weddingId, role, permission);
    setBusy(false);
    if (!res.ok) {
      setError(res.messages[0] ?? "초대 링크를 만들지 못했습니다.");
      return;
    }
    setCreated(res.data);
    await load();
  }

  async function onCopy(link: string) {
    try {
      await navigator.clipboard.writeText(link);
      setCopied(true);
    } catch {
      setError("복사하지 못했습니다. 주소를 직접 선택해 복사해 주세요.");
    }
  }

  async function onRevoke(inviteId: number) {
    const res = await revokeInvite(weddingId, inviteId);
    if (!res.ok) {
      setError(res.messages[0] ?? "취소하지 못했습니다.");
      return;
    }
    await load();
  }

  async function onPermission(m: Member, next: "read" | "write") {
    const res = await changeMemberPermission(weddingId, m.userId, next);
    if (!res.ok) setError(res.messages[0] ?? "바꾸지 못했습니다.");
    await load();
  }

  async function onRemove(m: Member) {
    const text = m.me
      ? "이 웨딩에서 나갈까요? 다시 들어오려면 새 초대 링크가 필요합니다."
      : `${m.nickname}님을 내보낼까요?`;
    if (!window.confirm(text)) return;
    const res = await removeMember(weddingId, m.userId);
    if (!res.ok) {
      setError(res.messages[0] ?? "처리하지 못했습니다.");
      return;
    }
    if (m.me) router.push("/my");
    else await load();
  }

  const link = created && typeof window !== "undefined" ? `${window.location.origin}/invite/${created.token}` : "";

  return (
    <main className="mx-auto w-full max-w-[560px] px-6 pb-24 pt-16 md:pt-24">
      <Link href="/my" className="text-[14px] text-[#6F6B64] underline underline-offset-4">
        내 청첩장
      </Link>
      <h1 className="mt-3 font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">함께하는 사람</h1>
      <p className="mt-3 text-[15px] leading-7 text-[#6F6B64]">
        최대 5명까지 함께할 수 있습니다. 쓰지 않은 초대 링크도 자리를 차지합니다.
      </p>

      {error && (
        <p role="alert" className="mt-6 text-[15px] leading-6 text-[#A33B2F]">
          {error}
        </p>
      )}

      <section className="mt-10" aria-label="멤버">
        {members === null ? null : (
          <ul className="border-t border-[#E9E5DD]">
            {members.map((m) => (
              <li key={m.userId} className="flex flex-wrap items-center gap-x-4 gap-y-2 border-b border-[#E9E5DD] py-4">
                <div className="min-w-0 flex-1">
                  <p className="truncate text-[17px] text-[#292B2F]">
                    {m.nickname}
                    {m.me && <span className="ml-2 text-[14px] text-[#6F6B64]">나</span>}
                  </p>
                  <p className="mt-1 text-[14px] text-[#6F6B64]">
                    {ROLE_LABEL[m.role] ?? m.role}
                    {m.role === "owner" ? "" : ` · ${PERMISSION_LABEL[m.permission] ?? m.permission}`}
                  </p>
                </div>
                {isOwner && m.role !== "owner" && (
                  <>
                    <select
                      aria-label={`${m.nickname} 권한`}
                      className={select}
                      value={m.permission === "read" ? "read" : "write"}
                      onChange={(e) => onPermission(m, e.target.value as "read" | "write")}
                    >
                      <option value="write">편집 가능</option>
                      <option value="read">보기만</option>
                    </select>
                    <button
                      type="button"
                      onClick={() => onRemove(m)}
                      className="text-[14px] text-[#6F6B64] underline underline-offset-4"
                    >
                      내보내기
                    </button>
                  </>
                )}
                {m.me && m.role !== "owner" && (
                  <button
                    type="button"
                    onClick={() => onRemove(m)}
                    className="text-[14px] text-[#6F6B64] underline underline-offset-4"
                  >
                    나가기
                  </button>
                )}
              </li>
            ))}
          </ul>
        )}
      </section>

      {isOwner && (
        <section className="mt-14" aria-label="초대">
          <h2 className="text-[18px] font-semibold text-[#292B2F]">초대하기</h2>
          <p className="mt-3 text-[15px] leading-7 text-[#6F6B64]">
            링크를 만들어 카카오톡 등으로 보내세요. 링크는 한 사람만 쓸 수 있고 7일 뒤에 사라집니다. 받은 사람은
            로그인한 뒤 링크를 열면 합류합니다.
          </p>
          <div className="mt-5 flex flex-wrap items-end gap-6">
            <label className="text-[14px] text-[#6F6B64]">
              <span className="block pb-1">역할</span>
              <select className={select} value={role} onChange={(e) => setRole(e.target.value as "partner" | "helper")}>
                <option value="partner">배우자</option>
                <option value="helper">도우미</option>
              </select>
            </label>
            <label className="text-[14px] text-[#6F6B64]">
              <span className="block pb-1">권한</span>
              <select
                className={select}
                value={permission}
                onChange={(e) => setPermission(e.target.value as "read" | "write")}
              >
                <option value="write">편집 가능</option>
                <option value="read">보기만</option>
              </select>
            </label>
            <button
              type="button"
              onClick={onCreate}
              disabled={busy}
              className="bg-[#292B2F] px-5 py-3 text-[15px] text-[#FAF9F6] disabled:opacity-50"
            >
              {busy ? "만드는 중…" : "초대 링크 만들기"}
            </button>
          </div>

          {created && link && (
            <div className="mt-6 border border-[#E9E5DD] p-4">
              <p className="text-[14px] text-[#6F6B64]">
                이 화면을 벗어나면 이 링크는 다시 볼 수 없습니다. 지금 복사해 주세요.
              </p>
              <input
                readOnly
                value={link}
                onFocus={(e) => e.currentTarget.select()}
                aria-label="초대 링크"
                className="mt-3 block w-full border-0 border-b border-[#D8CFC0] bg-transparent py-2 text-[15px] text-[#292B2F] outline-none"
              />
              <button
                type="button"
                onClick={() => onCopy(link)}
                className="mt-3 text-[15px] underline underline-offset-4"
              >
                {copied ? "복사했습니다" : "링크 복사"}
              </button>
            </div>
          )}

          {invites.length > 0 && (
            <>
              <h3 className="mt-10 text-[15px] font-semibold text-[#292B2F]">아직 쓰지 않은 초대</h3>
              <ul className="mt-2 border-t border-[#E9E5DD]">
                {invites.map((i) => (
                  <li key={i.id} className="flex items-center gap-4 border-b border-[#E9E5DD] py-3">
                    <p className="flex-1 text-[15px] text-[#292B2F]">
                      {ROLE_LABEL[i.role]} · {PERMISSION_LABEL[i.permission]}
                      <span className="ml-2 text-[14px] text-[#6F6B64]">{formatDate(i.expiresAt)}까지</span>
                    </p>
                    <button
                      type="button"
                      onClick={() => onRevoke(i.id)}
                      className="text-[14px] text-[#6F6B64] underline underline-offset-4"
                    >
                      취소
                    </button>
                  </li>
                ))}
              </ul>
            </>
          )}
        </section>
      )}
    </main>
  );
}
