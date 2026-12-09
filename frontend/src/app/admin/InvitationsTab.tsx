"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import {
  blockInvitationByAdmin,
  searchAdminInvitations,
  unblockInvitationByAdmin,
  type AdminInvitation,
  type PageOf,
} from "@/lib/wedding/api";
import { btn, field, formatTime } from "./ui";

const VISIBILITY: Record<string, string> = { private: "비공개", link: "링크 공개", public: "전체 공개" };

export default function InvitationsTab({ onChanged }: { onChanged: () => void }) {
  const [input, setInput] = useState("");
  const [q, setQ] = useState("");
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PageOf<AdminInvitation> | null>(null);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
  const [openId, setOpenId] = useState<number | null>(null);
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    let alive = true;
    searchAdminInvitations(q, page).then((res) => {
      if (!alive) return;
      if (res.ok) {
        setData(res.data);
        setError("");
      } else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, [q, page, reloadKey]);

  const refresh = useCallback(() => {
    setReloadKey((k) => k + 1);
    onChanged();
  }, [onChanged]);

  async function toggle(i: AdminInvitation) {
    if (busy) return;
    setBusy(true);
    setError("");
    const res = i.blocked
      ? await unblockInvitationByAdmin(i.weddingId)
      : await blockInvitationByAdmin(i.weddingId, reason.trim());
    setBusy(false);
    if (res.ok) {
      setOpenId(null);
      setReason("");
      refresh();
    } else setError(res.messages[0] ?? "처리하지 못했습니다.");
  }

  return (
    <section>
      <form
        onSubmit={(e) => {
          e.preventDefault();
          setPage(0);
          setQ(input.trim());
        }}
        className="flex items-end gap-4"
      >
        <label className="flex-1">
          <span className="text-[12px] text-[#89857E]">주소(slug) 또는 제목</span>
          <input value={input} onChange={(e) => setInput(e.target.value)} maxLength={50} className={field} />
        </label>
        <button type="submit" className={`${btn} pb-2 text-[14px]`}>
          검색
        </button>
      </form>

      {error && (
        <p role="alert" className="mt-4 text-[14px] text-[#A33B2F]">
          {error}
        </p>
      )}
      {data && data.items.length === 0 && <p className="mt-8 text-[14px] text-[#89857E]">해당하는 청첩장이 없습니다.</p>}

      {data && data.items.length > 0 && (
        <ul className="mt-6 border-t border-[#E9E5DD]">
          {data.items.map((i) => (
            <li key={i.weddingId} className="border-b border-[#E9E5DD] py-4">
              <div className="flex flex-wrap items-baseline gap-x-3 gap-y-1">
                <span className="text-[15px] text-[#292B2F]">{i.title || "(제목 없음)"}</span>
                <span className="text-[12px] text-[#89857E]">{VISIBILITY[i.visibility] ?? i.visibility}</span>
                {i.blocked && <span className="text-[12px] text-[#A33B2F]">차단됨</span>}
                <Link href={`/i/${i.slug}`} target="_blank" className="text-[12px] text-[#89857E] underline underline-offset-4">
                  열기
                </Link>
              </div>
              <p className="mt-1 text-[12px] text-[#89857E]">
                웨딩 #{i.weddingId} · /{i.slug} · 주인 {i.ownerNickname ?? "-"}
                {i.ownerId !== null ? ` (#${i.ownerId})` : ""} · 방명록 {i.guestbookCount}개
                {i.publishedAt ? ` · 공개 ${formatTime(i.publishedAt)}` : ""}
              </p>
              <div className="mt-2 text-[13px]">
                {openId === i.weddingId ? (
                  <div className="max-w-[420px]">
                    {!i.blocked && (
                      <label className="block">
                        <span className="text-[12px] text-[#89857E]">차단 사유 (운영 기록에 남습니다)</span>
                        <input value={reason} onChange={(e) => setReason(e.target.value)} maxLength={200} className={field} />
                      </label>
                    )}
                    <div className="mt-3 flex gap-x-5">
                      <button type="button" disabled={busy || (!i.blocked && !reason.trim())} onClick={() => toggle(i)} className={btn}>
                        {i.blocked ? "차단 해제" : "청첩장 차단"}
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          setOpenId(null);
                          setReason("");
                        }}
                        className={`${btn} text-[#89857E]`}
                      >
                        닫기
                      </button>
                    </div>
                  </div>
                ) : (
                  <button
                    type="button"
                    onClick={() => {
                      setOpenId(i.weddingId);
                      setReason("");
                      setError("");
                    }}
                    className={btn}
                  >
                    조치
                  </button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}

      {data && (page > 0 || data.hasNext) && (
        <div className="mt-6 flex gap-6 text-[13px]">
          <button type="button" disabled={page === 0} onClick={() => setPage((p) => p - 1)} className={btn}>
            이전
          </button>
          <span className="text-[#89857E]">{page + 1}쪽</span>
          <button type="button" disabled={!data.hasNext} onClick={() => setPage((p) => p + 1)} className={btn}>
            다음
          </button>
        </div>
      )}
    </section>
  );
}
