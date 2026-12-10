"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { adminSheetAction, adminSheetReports, photoUrl, REPORT_REASONS, type AdminSheetReport } from "@/lib/sheet/api";
import { headline, useSchema } from "../sheets/shared";
import { btn, formatTime } from "./ui";

export default function SheetReportsTab({ onChanged }: { onChanged: () => void }) {
  const schema = useSchema();
  const [reports, setReports] = useState<AdminSheetReport[] | null>(null);
  const [error, setError] = useState("");
  const [busyId, setBusyId] = useState<number | null>(null);

  useEffect(() => {
    let alive = true;
    adminSheetReports().then((res) => {
      if (!alive) return;
      if (res.ok) setReports(res.data);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, []);

  async function act(r: AdminSheetReport, action: "hide" | "delete" | "dismiss", confirmText?: string) {
    if (busyId !== null) return;
    if (confirmText && !window.confirm(confirmText)) return;
    setBusyId(r.id);
    setError("");
    const res = await adminSheetAction(r.id, action);
    setBusyId(null);
    if (res.ok) {
      setReports((list) => (list ?? []).filter((x) => x.id !== r.id));
      onChanged();
    } else setError(res.messages[0] ?? "처리하지 못했습니다.");
  }

  const reasonLabel = (key: string) => REPORT_REASONS.find(([k]) => k === key)?.[1] ?? key;

  return (
    <section>
      <p className="text-[14px] text-[#89857E]">처리하지 않은 언약시트 신고만 보입니다.</p>
      {error && (
        <p role="alert" className="mt-4 text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}
      {reports && reports.length === 0 && <p className="mt-8 text-[15px] text-[#89857E]">처리할 신고가 없습니다.</p>}
      {reports && reports.length > 0 && (
        <ul className="mt-6 border-t border-[#E9E5DD]">
          {reports.map((r) => (
            <li key={r.id} className="border-b border-[#E9E5DD] py-5">
              <div className="flex flex-wrap items-baseline gap-x-3 gap-y-1 text-[14px] text-[#89857E]">
                <span className="text-[#292B2F]">{reasonLabel(r.reason)}</span>
                <span>{formatTime(r.createdAt)}</span>
                {r.sheetHidden && <span className="text-[#A33B2F]">숨김 상태</span>}
              </div>
              {r.detail && (
                <p className="mt-2 whitespace-pre-wrap text-[15px] leading-6 text-[#4A4741]">신고 내용: {r.detail}</p>
              )}
              <p className="mt-3 text-[15px] text-[#292B2F]">
                {schema ? headline(schema, r.content) || "(내용 없음)" : "…"}
                <Link
                  href={`/sheets/${r.sheetId}`}
                  target="_blank"
                  className="ml-3 text-[14px] text-[#89857E] underline underline-offset-4"
                >
                  모집글 열기
                </Link>
              </p>
              {r.photos.length > 0 && (
                <div className="mt-3 flex flex-wrap gap-2">
                  {r.photos.map((pid) => (
                    <a key={pid} href={photoUrl(r.sheetId, pid)} target="_blank" rel="noreferrer">
                      {/* eslint-disable-next-line @next/next/no-img-element */}
                      <img src={photoUrl(r.sheetId, pid)} alt="신고된 모집글 사진" className="h-[96px] w-[128px] object-cover" />
                    </a>
                  ))}
                </div>
              )}
              <div className="mt-3 flex flex-wrap gap-x-5 gap-y-1 text-[14px]">
                {!r.sheetHidden && (
                  <button
                    type="button"
                    disabled={busyId === r.id}
                    onClick={() => act(r, "hide", "이 모집글을 숨기고 글쓴이가 다시 올리지 못하게 할까요?")}
                    className={btn}
                  >
                    글 숨기기
                  </button>
                )}
                <button
                  type="button"
                  disabled={busyId === r.id}
                  onClick={() => act(r, "delete", "이 모집글과 받은 지원이 모두 삭제됩니다. 되돌릴 수 없습니다.")}
                  className={btn}
                >
                  글 삭제
                </button>
                <button type="button" disabled={busyId === r.id} onClick={() => act(r, "dismiss")} className={`${btn} text-[#89857E]`}>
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
