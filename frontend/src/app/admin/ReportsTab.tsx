"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { REPORT_REASONS } from "@/components/invitation/ReportInvitation";
import { adminAct, listAdminReports, type AdminReport } from "@/lib/wedding/api";
import { btn, formatTime } from "./ui";

export default function ReportsTab({ onChanged }: { onChanged: () => void }) {
  const [reports, setReports] = useState<AdminReport[] | null>(null);
  const [error, setError] = useState("");
  const [busyId, setBusyId] = useState<number | null>(null);

  useEffect(() => {
    let alive = true;
    listAdminReports().then((res) => {
      if (!alive) return;
      if (res.ok) setReports(res.data);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, []);

  async function act(r: AdminReport, action: string, confirmText?: string) {
    if (busyId !== null) return;
    if (confirmText && !window.confirm(confirmText)) return;
    setBusyId(r.id);
    setError("");
    const res = await adminAct(r.id, action);
    setBusyId(null);
    if (res.ok) {
      setReports((list) => (list ?? []).filter((x) => x.id !== r.id));
      onChanged();
    } else setError(res.messages[0] ?? "처리하지 못했습니다.");
  }

  return (
    <section>
      <p className="text-[14px] text-[#6F6B64]">처리하지 않은 신고만 보입니다. (최근 200건)</p>
      {error && (
        <p role="alert" className="mt-4 text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}
      {reports && reports.length === 0 && <p className="mt-8 text-[15px] text-[#6F6B64]">처리할 신고가 없습니다.</p>}
      {reports && reports.length > 0 && (
        <ul className="mt-6 border-t border-[#E9E5DD]">
          {reports.map((r) => (
            <li key={r.id} className="border-b border-[#E9E5DD] py-5">
              <div className="flex flex-wrap items-baseline gap-x-3 gap-y-1 text-[14px] text-[#6F6B64]">
                <span className="text-[#292B2F]">{r.kind === "guestbook" ? "방명록 신고" : "청첩장 신고"}</span>
                <span>{REPORT_REASONS[r.reason] ?? r.reason}</span>
                <span>{formatTime(r.createdAt)}</span>
                {r.blocked && <span className="text-[#A33B2F]">차단됨</span>}
              </div>
              {r.detail && (
                <p className="mt-2 whitespace-pre-wrap text-[15px] leading-6 text-[#4A4741]">신고 내용: {r.detail}</p>
              )}
              <p className="mt-3 text-[15px] text-[#292B2F]">
                {r.title ?? "(제목 없음)"}
                {r.slug && (
                  <Link
                    href={`/i/${r.slug}`}
                    target="_blank"
                    className="ml-3 text-[14px] text-[#6F6B64] underline underline-offset-4"
                  >
                    청첩장 열기
                  </Link>
                )}
              </p>
              {r.kind === "guestbook" &&
                (r.entry ? (
                  <div className="mt-2 border-l-2 border-[#D8CFC0] pl-3 text-[15px] leading-6 text-[#292B2F]">
                    <span>{r.entry.world ? `${r.entry.authorName} · ${r.entry.world}` : r.entry.authorName}</span>
                    {r.entry.visibility === "hidden" && <span className="ml-2 text-[14px] text-[#A33B2F]">숨김</span>}
                    <p className="whitespace-pre-wrap text-[#4A4741]">{r.entry.content}</p>
                  </div>
                ) : (
                  <p className="mt-2 text-[14px] text-[#6F6B64]">이미 삭제된 글입니다.</p>
                ))}
              <div className="mt-3 flex flex-wrap gap-x-5 gap-y-1 text-[14px]">
                {r.kind === "guestbook" && r.entry && (
                  <>
                    <button type="button" disabled={busyId === r.id} onClick={() => act(r, "hide_entry")} className={btn}>
                      글 숨기기
                    </button>
                    <button
                      type="button"
                      disabled={busyId === r.id}
                      onClick={() => act(r, "delete_entry", "이 방명록 글을 삭제할까요? 되돌릴 수 없습니다.")}
                      className={btn}
                    >
                      글 삭제
                    </button>
                  </>
                )}
                {r.kind === "invitation" &&
                  (r.blocked ? (
                    <button type="button" disabled={busyId === r.id} onClick={() => act(r, "unblock_invitation")} className={btn}>
                      차단 해제
                    </button>
                  ) : (
                    <button
                      type="button"
                      disabled={busyId === r.id}
                      onClick={() =>
                        act(r, "block_invitation", "이 청첩장을 비공개로 돌리고 주인이 다시 공개하지 못하게 할까요?")
                      }
                      className={btn}
                    >
                      청첩장 차단
                    </button>
                  ))}
                <button type="button" disabled={busyId === r.id} onClick={() => act(r, "dismiss")} className={`${btn} text-[#6F6B64]`}>
                  문제없음(처리 완료)
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
