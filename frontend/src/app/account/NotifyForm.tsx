"use client";

import { useState } from "react";
import { setReplyNotify } from "@/lib/auth/api";
import { useAuth } from "@/lib/auth/AuthProvider";

/** 새 회신이 오면 하루 한 번 요약 메일을 받을지 정한다. 메일에는 건수만 담기고 하객 이름은 담기지 않는다. */
export default function NotifyForm() {
  const { user, setUser } = useAuth();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(false);

  if (!user) return null;

  async function toggle(on: boolean) {
    if (busy) return;
    setBusy(true);
    setError(false);
    const res = await setReplyNotify(on);
    if (res.ok) setUser(res.data);
    else setError(true);
    setBusy(false);
  }

  return (
    <section className="mt-10 border-t border-[#E9E5DD] pt-8">
      <h2 className="text-[16px] font-semibold text-[#292B2F]">메일 알림</h2>
      <label className="mt-3 flex items-start gap-3 text-[14px] text-[#292B2F]">
        <input
          type="checkbox"
          className="mt-1"
          checked={user.replyNotify}
          disabled={busy}
          onChange={(e) => toggle(e.target.checked)}
        />
        <span>
          새 회신 메일 알림
          <span className="block text-[13px] leading-6 text-[#89857E]">
            새 회신이 오면 하루에 한 번, 건수만 요약해서 보냅니다. 하객 이름과 전달 사항은 메일에 담기지 않습니다.
          </span>
        </span>
      </label>
      {error && (
        <p role="alert" className="mt-2 text-[13px] text-[#A33B2F]">
          설정을 바꾸지 못했습니다. 잠시 뒤 다시 시도해 주세요.
        </p>
      )}
    </section>
  );
}
