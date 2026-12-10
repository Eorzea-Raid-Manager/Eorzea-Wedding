"use client";

import { useState } from "react";
import {
  completeWedding,
  getInvitation,
  reopenWedding,
  type Wedding,
} from "@/lib/wedding/api";

import { RETENTION_DAYS } from "@/lib/wedding/retention";
const link = "underline underline-offset-4 disabled:opacity-50";

function ymd(iso: string | null): string {
  if (!iso) return "";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "";
  const p = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}.${p(d.getMonth() + 1)}.${p(d.getDate())}`;
}

/** 오늘부터 해당 시각까지 남은 날짜(올림). 이미 지났으면 0. */
function daysLeft(iso: string | null): number {
  if (!iso) return 0;
  const ms = new Date(iso).getTime() - Date.now();
  return Number.isNaN(ms) ? 0 : Math.max(0, Math.ceil(ms / 86_400_000));
}

/**
 * 예식 완료 처리와 사진 보관 안내. 완료 처리를 하면 180일 뒤에 올린 사진이 지워지므로,
 * 처리하기 전에 알리고, 처리한 뒤에는 삭제 예정일과 사진 내려받기를 보여 준다.
 */
export default function CompletionPanel({
  wedding,
  onChange,
}: {
  wedding: Wedding;
  onChange: (w: Wedding) => void;
}) {
  const canManage = wedding.myPermission === "manage";
  const [asking, setAsking] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [photos, setPhotos] = useState<string[] | null>(null);
  const [photoError, setPhotoError] = useState("");

  const completed = wedding.status === "completed";
  const purged = wedding.photosPurgedAt != null;

  async function run(call: () => ReturnType<typeof completeWedding>) {
    if (busy) return;
    setBusy(true);
    setError("");
    const res = await call();
    setBusy(false);
    if (res.ok) {
      setAsking(false);
      setPhotos(null);
      onChange(res.data);
    } else setError(res.messages[0] ?? "처리하지 못했습니다. 잠시 후 다시 시도해 주세요.");
  }

  async function loadPhotos() {
    setPhotoError("");
    const res = await getInvitation(wedding.id);
    if (!res.ok) {
      setPhotoError(res.status === 404 ? "청첩장에 넣은 사진이 없습니다." : (res.messages[0] ?? "불러오지 못했습니다."));
      return;
    }
    const c = res.data.content;
    const urls = [c?.coverImage, ...(c?.photos ?? [])].filter((u): u is string => typeof u === "string");
    setPhotos(Array.from(new Set(urls)));
  }

  if (!completed) {
    if (!canManage) return null;
    return (
      <div className="mt-3 text-[14px] text-[#4A4741]">
        {asking ? (
          <div className="max-w-[460px] border-l-2 border-[#B99B68] pl-4 leading-7">
            <p className="text-[#292B2F]">예식을 마쳤나요?</p>
            <p className="mt-1">
              완료 처리하면 <strong>{RETENTION_DAYS}일 뒤에 올린 사진과 받은 회신이 모두 삭제</strong>됩니다.
              청첩장 글, 체크리스트, 방명록은 남습니다. 사진은 삭제 전에 내려받아 둘 수 있고, 실수로 눌렀다면 되돌릴 수 있습니다.
            </p>
            {error && (
              <p role="alert" className="mt-2 text-[#A33B2F]">
                {error}
              </p>
            )}
            <div className="mt-3 flex gap-5">
              <button type="button" disabled={busy} onClick={() => run(() => completeWedding(wedding.id))} className={link}>
                {busy ? "처리 중…" : "예식 완료 처리"}
              </button>
              <button type="button" onClick={() => setAsking(false)} className={`${link} text-[#6F6B64]`}>
                취소
              </button>
            </div>
          </div>
        ) : (
          <button type="button" onClick={() => setAsking(true)} className={`${link} text-[#6F6B64]`}>
            예식 완료 처리
          </button>
        )}
      </div>
    );
  }

  const left = daysLeft(wedding.photosExpireAt);
  return (
    <div className="mt-3 max-w-[460px] border-l-2 border-[#B99B68] pl-4 text-[14px] leading-7 text-[#4A4741]">
      <p className="text-[#292B2F]">예식 완료 · {ymd(wedding.completedAt)}</p>
      {purged ? (
        <p>보관 기간({RETENTION_DAYS}일)이 지나 올린 사진과 받은 회신을 삭제했습니다. 청첩장 글, 체크리스트, 방명록은 그대로 있습니다.</p>
      ) : (
        <p>
          올린 사진과 받은 회신은 <strong>{ymd(wedding.photosExpireAt)}</strong>에 삭제됩니다
          {left > 0 ? ` (${left}일 남음).` : "."} 보관이 필요하면 그 전에 내려받아 두세요.
        </p>
      )}

      {!purged && (
        <div className="mt-1">
          {photos === null ? (
            <button type="button" onClick={loadPhotos} className={link}>
              사진 내려받기
            </button>
          ) : photos.length === 0 ? (
            <p className="text-[#6F6B64]">청첩장에 넣은 사진이 없습니다.</p>
          ) : (
            <ul className="flex flex-wrap gap-x-4 gap-y-1">
              {photos.map((url, i) => (
                <li key={url}>
                  <a href={url} download={`wedding-photo-${i + 1}`} className={link}>
                    사진 {i + 1}
                  </a>
                </li>
              ))}
            </ul>
          )}
          {photoError && (
            <p role="alert" className="text-[#A33B2F]">
              {photoError}
            </p>
          )}
        </div>
      )}

      {error && (
        <p role="alert" className="text-[#A33B2F]">
          {error}
        </p>
      )}
      {canManage && (
        <button
          type="button"
          disabled={busy}
          onClick={() => run(() => reopenWedding(wedding.id))}
          className={`${link} mt-1 text-[#6F6B64]`}
        >
          완료 되돌리기
        </button>
      )}
    </div>
  );
}
