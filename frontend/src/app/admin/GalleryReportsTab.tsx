"use client";

import { useEffect, useState } from "react";
import {
  adminGalleryAction,
  adminHiddenPhotos,
  adminPhotoHidden,
  adminGalleryReports,
  GALLERY_REPORT_REASONS,
  imageUrl,
  type AdminGalleryReport,
  type AdminHiddenPhoto,
} from "@/lib/gallery/api";
import { btn, formatTime } from "./ui";

export default function GalleryReportsTab() {
  const [reports, setReports] = useState<AdminGalleryReport[] | null>(null);
  const [error, setError] = useState("");
  const [busyId, setBusyId] = useState<number | null>(null);
  const [hidden, setHidden] = useState<AdminHiddenPhoto[] | null>(null);

  useEffect(() => {
    let alive = true;
    adminGalleryReports().then((res) => {
      if (!alive) return;
      if (res.ok) setReports(res.data);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    adminHiddenPhotos().then((res) => {
      if (alive && res.ok) setHidden(res.data);
    });
    return () => {
      alive = false;
    };
  }, []);

  async function restore(p: AdminHiddenPhoto) {
    if (busyId !== null) return;
    if (!window.confirm("이 사진을 다시 갤러리에 보이게 할까요?")) return;
    setBusyId(p.postId);
    setError("");
    const res = await adminPhotoHidden(p.postId, false);
    setBusyId(null);
    if (res.ok) setHidden((list) => (list ?? []).filter((x) => x.postId !== p.postId));
    else setError(res.messages[0] ?? "되돌리지 못했습니다.");
  }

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
      <p className="text-[14px] text-[#6F6B64]">처리하지 않은 갤러리 신고만 보입니다.</p>
      {error && (
        <p role="alert" className="mt-4 text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}
      {reports && reports.length === 0 && <p className="mt-8 text-[15px] text-[#6F6B64]">처리할 신고가 없습니다.</p>}
      {reports && reports.length > 0 && (
        <ul className="mt-6 border-t border-[#E9E5DD]">
          {reports.map((r) => (
            <li key={r.id} className="flex flex-col gap-4 border-b border-[#E9E5DD] py-5 sm:flex-row">
              <a href={imageUrl(r.postId)} target="_blank" rel="noreferrer" className="self-start">
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img src={imageUrl(r.postId)} alt="신고된 사진 (누르면 원본)" className="w-full max-w-[220px]" />
              </a>
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-baseline gap-x-3 gap-y-1 text-[14px] text-[#6F6B64]">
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
                  <button type="button" disabled={busyId === r.id} onClick={() => act(r, "dismiss")} className={`${btn} text-[#6F6B64]`}>
                    문제없음(처리 완료)
                  </button>
                </div>
              </div>
            </li>
          ))}
        </ul>
      )}

      <h2 className="mt-14 text-[18px] font-semibold text-[#292B2F]">숨긴 사진</h2>
      <p className="mt-1 text-[14px] text-[#6F6B64]">
        올린 사람이 이의를 제기하면 다시 확인하고, 문제가 없으면 되돌립니다.
      </p>
      {hidden && hidden.length === 0 && <p className="mt-4 text-[15px] text-[#6F6B64]">숨긴 사진이 없습니다.</p>}
      {hidden && hidden.length > 0 && (
        <ul className="mt-4 border-t border-[#E9E5DD]">
          {hidden.map((p) => (
            <li key={p.postId} className="flex flex-col gap-4 border-b border-[#E9E5DD] py-5 sm:flex-row">
              <a href={imageUrl(p.postId)} target="_blank" rel="noreferrer" className="self-start">
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img src={imageUrl(p.postId)} alt="숨긴 사진 (누르면 원본)" className="w-full max-w-[160px]" />
              </a>
              <div className="min-w-0 flex-1 text-[15px] text-[#292B2F]">
                <p className="text-[14px] text-[#6F6B64]">올린 사람 {p.nickname}</p>
                {p.caption && <p className="mt-1">설명: {p.caption}</p>}
                <button type="button" disabled={busyId === p.postId} onClick={() => restore(p)} className={`${btn} mt-3`}>
                  다시 보이게 하기
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
