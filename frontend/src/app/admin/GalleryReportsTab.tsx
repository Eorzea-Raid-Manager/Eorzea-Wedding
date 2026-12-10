"use client";

import { useEffect, useState } from "react";
import {
  adminGalleryAction,
  adminGalleryReports,
  GALLERY_REPORT_REASONS,
  imageUrl,
  type AdminGalleryReport,
} from "@/lib/gallery/api";
import { btn, formatTime } from "./ui";

export default function GalleryReportsTab() {
  const [reports, setReports] = useState<AdminGalleryReport[] | null>(null);
  const [error, setError] = useState("");
  const [busyId, setBusyId] = useState<number | null>(null);

  useEffect(() => {
    let alive = true;
    adminGalleryReports().then((res) => {
      if (!alive) return;
      if (res.ok) setReports(res.data);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, []);

  async function act(r: AdminGalleryReport, action: "hide" | "delete" | "dismiss", confirmText?: string) {
    if (busyId !== null) return;
    if (confirmText && !window.confirm(confirmText)) return;
    setBusyId(r.id);
    setError("");
    const res = await adminGalleryAction(r.id, action);
    setBusyId(null);
    if (res.ok) setReports((list) => (list ?? []).filter((x) => x.id !== r.id));
    else setError(res.messages[0] ?? "처리하지 못했습니다.");
  }

  const reasonLabel = (key: string) => GALLERY_REPORT_REASONS.find(([k]) => k === key)?.[1] ?? key;

  return (
    <section>
      <p className="text-[14px] text-[#89857E]">처리하지 않은 갤러리 신고만 보입니다.</p>
      {error && (
        <p role="alert" className="mt-4 text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}
      {reports && reports.length === 0 && <p className="mt-8 text-[15px] text-[#89857E]">처리할 신고가 없습니다.</p>}
      {reports && reports.length > 0 && (
        <ul className="mt-6 border-t border-[#E9E5DD]">
          {reports.map((r) => (
            <li key={r.id} className="flex flex-col gap-4 border-b border-[#E9E5DD] py-5 sm:flex-row">
              {/* eslint-disable-next-line @next/next/no-img-element */}
              <img src={imageUrl(r.postId)} alt="신고된 사진" className="w-full max-w-[220px] self-start" />
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-baseline gap-x-3 gap-y-1 text-[14px] text-[#89857E]">
                  <span className="text-[#292B2F]">{reasonLabel(r.reason)}</span>
                  <span>{formatTime(r.createdAt)}</span>
                  <span>올린 사람 {r.nickname}</span>
                  {r.postHidden && <span className="text-[#A33B2F]">숨김 상태</span>}
                </div>
                {r.caption && <p className="mt-2 text-[15px] text-[#292B2F]">설명: {r.caption}</p>}
                {r.detail && <p className="mt-2 whitespace-pre-wrap text-[15px] leading-6 text-[#4A4741]">신고 내용: {r.detail}</p>}
                <div className="mt-3 flex flex-wrap gap-x-5 gap-y-1 text-[14px]">
                  {!r.postHidden && (
                    <button
                      type="button"
                      disabled={busyId === r.id}
                      onClick={() => act(r, "hide", "이 사진을 갤러리에서 숨길까요?")}
                      className={btn}
                    >
                      사진 숨기기
                    </button>
                  )}
                  <button
                    type="button"
                    disabled={busyId === r.id}
                    onClick={() => act(r, "delete", "이 사진을 삭제합니다. 되돌릴 수 없습니다.")}
                    className={btn}
                  >
                    사진 삭제
                  </button>
                  <button type="button" disabled={busyId === r.id} onClick={() => act(r, "dismiss")} className={`${btn} text-[#89857E]`}>
                    문제없음(처리 완료)
                  </button>
                </div>
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
