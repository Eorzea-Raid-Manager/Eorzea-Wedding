"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useRef, useState, type FormEvent } from "react";
import VerifyBanner from "@/components/auth/VerifyBanner";
import { useAuth } from "@/lib/auth/AuthProvider";
import { loginHref } from "@/lib/auth/redirect";
import {
  deleteGallery,
  GALLERY_REPORT_REASONS,
  imageUrl,
  listGallery,
  MAX_PER_USER,
  reportGallery,
  uploadGallery,
  type GalleryPage,
} from "@/lib/gallery/api";
import { areaInput, btn, btnLine, textInput, wrap } from "../sheets/shared";

export default function GalleryView() {
  const { user } = useAuth();
  const pathname = usePathname();
  if (user === undefined) return <main className={wrap} />;
  if (user === null) {
    return (
      <main className={wrap}>
        <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">갤러리</h1>
        <p className="mt-4 text-[16px] leading-7 text-[#5E5A54]">갤러리는 로그인한 사람만 볼 수 있습니다.</p>
        <Link href={loginHref(pathname)} className="mt-6 inline-block text-[16px] underline underline-offset-4">
          로그인
        </Link>
      </main>
    );
  }
  return <Inner />;
}

function Inner() {
  const [page, setPage] = useState(0);
  const [data, setData] = useState<GalleryPage | null>(null);
  const [error, setError] = useState("");
  const [tick, setTick] = useState(0);

  const [uploading, setUploading] = useState(false);
  const [caption, setCaption] = useState("");
  const [confirm, setConfirm] = useState(false);
  const [busy, setBusy] = useState(false);
  const fileRef = useRef<HTMLInputElement>(null);

  const [reportingId, setReportingId] = useState<number | null>(null);
  const [reason, setReason] = useState("privacy");
  const [detail, setDetail] = useState("");
  const [reported, setReported] = useState<number[]>([]);

  useEffect(() => {
    let alive = true;
    listGallery(page).then((res) => {
      if (!alive) return;
      if (res.ok) {
        setData(res.data);
        setError("");
      } else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, [page, tick]);

  async function onUpload(e: FormEvent) {
    e.preventDefault();
    const file = fileRef.current?.files?.[0];
    if (busy || !file) return;
    setBusy(true);
    setError("");
    const res = await uploadGallery(file, caption, confirm);
    setBusy(false);
    if (!res.ok) {
      setError(res.messages[0] ?? "올리지 못했습니다.");
      return;
    }
    setCaption("");
    setConfirm(false);
    if (fileRef.current) fileRef.current.value = "";
    setUploading(false);
    setPage(0);
    setTick((n) => n + 1);
  }

  async function onDelete(id: number) {
    if (!window.confirm("이 사진을 갤러리에서 지울까요?")) return;
    const res = await deleteGallery(id);
    if (res.ok) setTick((n) => n + 1);
    else setError(res.messages[0] ?? "지우지 못했습니다.");
  }

  async function onReport(e: FormEvent) {
    e.preventDefault();
    if (busy || reportingId === null) return;
    setBusy(true);
    const res = await reportGallery(reportingId, reason, detail);
    setBusy(false);
    if (res.ok) {
      setReported((r) => [...r, reportingId]);
      setReportingId(null);
      setDetail("");
    } else setError(res.messages[0] ?? "신고하지 못했습니다.");
  }

  return (
    <main className={wrap}>
      <h1 className="font-serif-kr text-[30px] leading-tight text-[#292B2F] md:text-[36px]">갤러리</h1>
      <p className="mt-4 max-w-[640px] text-[16px] leading-[1.9] text-[#4A4741]">
        에오르제아의 언약식 스크린샷을 나누는 곳입니다. 올린 사람의 닉네임만 보이고, 로그인한 사람만 볼 수 있습니다.
        사진은 한 사람이 {MAX_PER_USER}장까지 올릴 수 있습니다.
      </p>
      <VerifyBanner />

      <div className="mt-8">
        {!uploading ? (
          <button type="button" onClick={() => setUploading(true)} className={btn}>
            사진 올리기
          </button>
        ) : (
          <form onSubmit={onUpload} className="max-w-[520px] space-y-5 border-y border-[#292B2F] py-6">
            <label className="block">
              <span className="text-[14px] text-[#6F6B64]">사진 (JPG, PNG, WebP · 5MB 이하)</span>
              <input ref={fileRef} type="file" accept="image/jpeg,image/png,image/webp" required className="mt-2 block text-[15px]" />
            </label>
            <label className="block">
              <span className="text-[14px] text-[#6F6B64]">설명 (선택, 100자 이내)</span>
              <input value={caption} onChange={(e) => setCaption(e.target.value)} maxLength={100} className={textInput} />
            </label>
            <label className="flex items-start gap-2 text-[15px] leading-6 text-[#292B2F]">
              <input type="checkbox" checked={confirm} onChange={(e) => setConfirm(e.target.checked)} className="mt-1 h-4 w-4 accent-[#292B2F]" />
              다른 사람이 알아볼 수 있는 이름표나 개인정보가 보이지 않으며, 사진 속 사람의 동의를 받았습니다.
            </label>
            <div className="flex gap-3">
              <button type="submit" disabled={busy || !confirm} className={btn}>
                올리기
              </button>
              <button type="button" onClick={() => setUploading(false)} className={btnLine}>
                닫기
              </button>
            </div>
          </form>
        )}
      </div>

      {error && (
        <p role="alert" className="mt-6 text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}

      {data && data.items.length === 0 && <p className="mt-10 text-[16px] text-[#5E5A54]">아직 올라온 사진이 없습니다.</p>}
      {data && data.items.length > 0 && (
        <>
          <p className="mt-10 text-[14px] text-[#6F6B64]">{data.total}장</p>
          <ul className="mt-2 columns-1 gap-6 sm:columns-2">
            {data.items.map((p) => (
              <li key={p.id} className="mb-8 break-inside-avoid">
                <a href={imageUrl(p.id)} target="_blank" rel="noopener noreferrer">
                  {/* eslint-disable-next-line @next/next/no-img-element */}
                  <img src={imageUrl(p.id)} alt={p.caption ?? "언약식 스크린샷"} loading="lazy" className="w-full" />
                </a>
                <p className="mt-2 text-[14px] leading-6 text-[#292B2F]">
                  {p.caption && <span className="block text-[15px]">{p.caption}</span>}
                  <span className="text-[#6F6B64]">{p.nickname}</span>
                </p>
                <div className="mt-1 text-[14px]">
                  {p.mine ? (
                    <button type="button" onClick={() => onDelete(p.id)} className="text-[#A33B2F] underline underline-offset-4">
                      삭제
                    </button>
                  ) : reported.includes(p.id) ? (
                    <span className="text-[#5E5A54]">신고를 받았습니다.</span>
                  ) : reportingId === p.id ? (
                    <form onSubmit={onReport} className="mt-2 space-y-2">
                      <select value={reason} onChange={(e) => setReason(e.target.value)} className="h-9 w-full border border-[#D8CFC0] bg-transparent px-2 text-[14px]">
                        {GALLERY_REPORT_REASONS.map(([v, l]) => (
                          <option key={v} value={v}>
                            {l}
                          </option>
                        ))}
                      </select>
                      <textarea value={detail} onChange={(e) => setDetail(e.target.value)} maxLength={300} rows={2} placeholder="자세한 내용 (선택)" className={areaInput} />
                      <div className="flex gap-3">
                        <button type="submit" disabled={busy} className={btn}>
                          신고하기
                        </button>
                        <button type="button" onClick={() => setReportingId(null)} className={btnLine}>
                          취소
                        </button>
                      </div>
                    </form>
                  ) : (
                    <button type="button" onClick={() => setReportingId(p.id)} className="text-[#6F6B64] underline underline-offset-4">
                      신고
                    </button>
                  )}
                </div>
              </li>
            ))}
          </ul>
          {data.total > data.size && (
            <div className="flex items-center gap-4 text-[15px]">
              <button type="button" disabled={page === 0} onClick={() => setPage((p) => Math.max(0, p - 1))} className="underline underline-offset-4 disabled:opacity-40">
                이전
              </button>
              <span className="text-[#6F6B64]">
                {page + 1} / {Math.ceil(data.total / data.size)}
              </span>
              <button type="button" disabled={(page + 1) * data.size >= data.total} onClick={() => setPage((p) => p + 1)} className="underline underline-offset-4 disabled:opacity-40">
                다음
              </button>
            </div>
          )}
        </>
      )}
    </main>
  );
}
