"use client";

import { useState, useSyncExternalStore } from "react";

const noop = () => () => {};

/** 하객이 청첩장 주소를 다른 사람에게 전하는 버튼. 카카오톡 같은 앱은 기기의 공유 창에서 고른다. */
export default function ShareInvitation({
  slug,
  title,
  groomName,
  brideName,
}: {
  slug: string;
  title: string;
  groomName: string;
  brideName: string;
}) {
  const canShare = useSyncExternalStore(
    noop,
    () => typeof navigator.share === "function",
    () => false,
  );
  const [notice, setNotice] = useState("");

  const url = () => `${window.location.origin}/i/${encodeURIComponent(slug)}`;

  async function copy() {
    const link = url();
    try {
      await navigator.clipboard.writeText(link);
      setNotice("링크를 복사했습니다.");
    } catch {
      // 클립보드 권한이 없는 앱 안의 브라우저에서는 임시 입력칸으로 복사한다.
      const el = document.createElement("textarea");
      el.value = link;
      el.setAttribute("readonly", "");
      el.style.position = "fixed";
      el.style.opacity = "0";
      document.body.appendChild(el);
      el.select();
      const ok = document.execCommand("copy");
      document.body.removeChild(el);
      setNotice(ok ? "링크를 복사했습니다." : "복사하지 못했습니다. 주소창의 주소를 직접 복사해 주세요.");
    }
  }

  async function share() {
    try {
      await navigator.share({
        title: title || "청첩장",
        text: groomName && brideName ? `${groomName} & ${brideName}의 언약식에 초대합니다.` : "언약식에 초대합니다.",
        url: url(),
      });
      setNotice("");
    } catch (e) {
      // 공유 창을 닫은 것은 오류가 아니다.
      if (!(e instanceof DOMException && e.name === "AbortError")) setNotice("공유하지 못했습니다. 링크를 복사해 주세요.");
    }
  }

  return (
    <div className="px-6 pt-10 text-center text-[14px] text-[#4A4741]">
      <p className="text-[14px] tracking-[0.2em] text-[#6F6B64]">SHARE</p>
      <div className="mt-3 flex justify-center gap-6">
        <button type="button" onClick={copy} className="underline underline-offset-4">
          링크 복사
        </button>
        {canShare && (
          <button type="button" onClick={share} className="underline underline-offset-4">
            공유하기
          </button>
        )}
      </div>
      <p aria-live="polite" className="mt-2 min-h-[1.25rem] text-[14px] text-[#6F6B64]">
        {notice}
      </p>
    </div>
  );
}
