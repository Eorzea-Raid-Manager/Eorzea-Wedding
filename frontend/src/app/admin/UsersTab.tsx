"use client";

import { useCallback, useEffect, useState } from "react";
import {
  forceDeleteUser,
  searchAdminUsers,
  suspendUser,
  unsuspendUser,
  type AdminUser,
  type PageOf,
} from "@/lib/wedding/api";
import BanRelease from "./BanRelease";
import { btn, field, formatTime } from "./ui";

export default function UsersTab({ onChanged }: { onChanged: () => void }) {
  const [input, setInput] = useState("");
  const [q, setQ] = useState("");
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PageOf<AdminUser> | null>(null);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
  // 조치 패널이 열린 회원과 사유
  const [openId, setOpenId] = useState<number | null>(null);
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    let alive = true;
    searchAdminUsers(q, page).then((res) => {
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

  async function run(call: () => ReturnType<typeof suspendUser>) {
    if (busy) return;
    setBusy(true);
    setError("");
    const res = await call();
    setBusy(false);
    if (res.ok) {
      setOpenId(null);
      setReason("");
      refresh();
    } else {
      setError(
        res.code === "shared_wedding"
          ? "함께 편집 중인 웨딩이 있어 강제 탈퇴할 수 없습니다. 이용 정지를 사용해 주세요."
          : (res.messages[0] ?? "처리하지 못했습니다."),
      );
    }
  }

  function onDelete(u: AdminUser) {
    if (!reason.trim()) {
      setError("사유를 적어 주세요.");
      return;
    }
    if (!window.confirm(`회원 #${u.id}(${u.email})와 그 청첩장·사진·방명록을 모두 삭제합니다. 되돌릴 수 없습니다. 진행할까요?`)) return;
    void run(() => forceDeleteUser(u.id, reason.trim()));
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
          <span className="text-[12px] text-[#89857E]">이메일 또는 닉네임</span>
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
      {data && data.items.length === 0 && <p className="mt-8 text-[14px] text-[#89857E]">해당하는 회원이 없습니다.</p>}

      {data && data.items.length > 0 && (
        <ul className="mt-6 border-t border-[#E9E5DD]">
          {data.items.map((u) => (
            <li key={u.id} className="border-b border-[#E9E5DD] py-4">
              <div className="flex flex-wrap items-baseline gap-x-3 gap-y-1">
                <span className="text-[15px] text-[#292B2F]">{u.world ? `${u.nickname}@${u.world}` : u.nickname}</span>
                <span className="text-[13px] text-[#4A4741]">{u.email}</span>
                {u.admin && <span className="text-[12px] text-[#B99B68]">운영자</span>}
                {u.suspended && <span className="text-[12px] text-[#A33B2F]">정지됨</span>}
              </div>
              <p className="mt-1 text-[12px] text-[#89857E]">
                #{u.id} · 가입 {formatTime(u.createdAt)} · {u.emailVerified ? "이메일 인증됨" : "이메일 인증 전"} ·{" "}
                {u.google ? (u.hasPassword ? "이메일+Google" : "Google") : "이메일"} · 웨딩 {u.weddingCount}개
              </p>
              {u.suspended && (
                <p className="mt-1 text-[12px] text-[#A33B2F]">
                  정지 {formatTime(u.suspendedAt)} · {u.suspendReason}
                </p>
              )}

              {!u.admin && (
                <div className="mt-2 text-[13px]">
                  {openId === u.id ? (
                    <div className="max-w-[420px]">
                      {!u.suspended && (
                        <label className="block">
                          <span className="text-[12px] text-[#89857E]">사유 (운영 기록에 남습니다)</span>
                          <input
                            value={reason}
                            onChange={(e) => setReason(e.target.value)}
                            maxLength={200}
                            className={field}
                          />
                        </label>
                      )}
                      <div className="mt-3 flex flex-wrap gap-x-5 gap-y-1">
                        {u.suspended ? (
                          <button type="button" disabled={busy} onClick={() => run(() => unsuspendUser(u.id))} className={btn}>
                            정지 해제
                          </button>
                        ) : (
                          <>
                            <button
                              type="button"
                              disabled={busy || !reason.trim()}
                              onClick={() => run(() => suspendUser(u.id, reason.trim()))}
                              className={btn}
                            >
                              이용 정지
                            </button>
                            <button
                              type="button"
                              disabled={busy || !reason.trim()}
                              onClick={() => onDelete(u)}
                              className={`${btn} text-[#A33B2F]`}
                            >
                              강제 탈퇴
                            </button>
                          </>
                        )}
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
                        setOpenId(u.id);
                        setReason("");
                        setError("");
                      }}
                      className={btn}
                    >
                      조치
                    </button>
                  )}
                </div>
              )}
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

      <BanRelease />
    </section>
  );
}
