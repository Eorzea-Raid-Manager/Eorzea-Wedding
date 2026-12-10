"use client";

import Link from "next/link";
import { useParams, usePathname } from "next/navigation";
import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import { loginHref } from "@/lib/auth/redirect";
import {
  deleteGuestbookEntry,
  deleteResponse,
  listGuestbookForOwner,
  listResponses,
  setGuestbookVisibility,
  type OwnerGuestbookEntry,
  type RsvpItem,
  type RsvpList,
} from "@/lib/wedding/api";

const STATUS: Record<RsvpItem["attendanceStatus"], string> = {
  attending: "참석",
  declined: "불참",
  undecided: "미정",
};

function formatTime(iso: string | null): string {
  if (!iso) return "";
  const d = new Date(iso);
  const p = (n: number) => String(n).padStart(2, "0");
  return `${d.getMonth() + 1}/${d.getDate()} ${p(d.getHours())}:${p(d.getMinutes())}`;
}

export default function ResponsesView() {
  const { id } = useParams<{ id: string }>();
  const weddingId = Number(id);
  const pathname = usePathname();
  const { user } = useAuth();
  const [data, setData] = useState<RsvpList | null>(null);
  const [error, setError] = useState("");
  const [book, setBook] = useState<OwnerGuestbookEntry[] | null>(null);
  const [filter, setFilter] = useState<"all" | RsvpItem["attendanceStatus"]>("all");

  useEffect(() => {
    if (!user || !Number.isInteger(weddingId)) return;
    let alive = true;
    listResponses(weddingId).then((res) => {
      if (!alive) return;
      if (res.ok) setData(res.data);
      else setError(res.status === 404 ? "찾을 수 없는 청첩장입니다." : (res.messages[0] ?? "불러오지 못했습니다."));
    });
    listGuestbookForOwner(weddingId).then((res) => {
      if (alive && res.ok) setBook(res.data);
    });
    return () => {
      alive = false;
    };
  }, [user, weddingId]);

  async function toggleHidden(e: OwnerGuestbookEntry) {
    const res = await setGuestbookVisibility(weddingId, e.id, e.visibility === "visible" ? "hidden" : "visible");
    if (res.ok) setBook((list) => (list ?? []).map((x) => (x.id === e.id ? res.data : x)));
    else setError(res.messages[0] ?? "처리하지 못했습니다.");
  }

  async function removeEntry(e: OwnerGuestbookEntry) {
    if (!window.confirm(`${e.authorName}님의 방명록을 삭제할까요?`)) return;
    const res = await deleteGuestbookEntry(weddingId, e.id);
    if (res.ok) setBook((list) => (list ?? []).filter((x) => x.id !== e.id));
    else setError(res.messages[0] ?? "삭제하지 못했습니다.");
  }

  async function remove(item: RsvpItem) {
    if (!window.confirm(`${item.guestName}님의 회신을 삭제할까요?`)) return;
    const res = await deleteResponse(weddingId, item.id);
    if (!res.ok) {
      setError(res.messages[0] ?? "삭제하지 못했습니다.");
      return;
    }
    const refreshed = await listResponses(weddingId);
    if (refreshed.ok) setData(refreshed.data);
  }

  const wrap = "mx-auto w-full max-w-[720px] px-6 pb-24 pt-14 md:pt-20";

  if (user === undefined) return <main className={wrap} />;
  if (user === null) {
    return (
      <main className={wrap}>
        <p className="text-[16px] text-[#292B2F]">로그인이 필요합니다.</p>
        <Link href={loginHref(pathname)} className="mt-4 inline-block text-[16px] underline underline-offset-4">
          로그인
        </Link>
      </main>
    );
  }

  const s = data?.summary;
  const shown = data ? data.items.filter((r) => filter === "all" || r.attendanceStatus === filter) : [];
  const filters: { id: "all" | RsvpItem["attendanceStatus"]; label: string; count: number }[] = data
    ? [
        { id: "all", label: "전체", count: data.items.length },
        { id: "attending", label: "참석", count: s?.attending ?? 0 },
        { id: "declined", label: "불참", count: s?.declined ?? 0 },
        { id: "undecided", label: "미정", count: s?.undecided ?? 0 },
      ]
    : [];
  return (
    <main className={wrap}>
      <Link href="/my" className="text-[14px] text-[#6F6B64] underline underline-offset-4">
        내 청첩장
      </Link>
      <h1 className="mt-3 font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">참석 회신과 방명록</h1>

      {error && (
        <p role="alert" className="mt-6 text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}

      {s && (
        <dl className="mt-8 grid grid-cols-2 gap-x-6 gap-y-5 border-y border-[#E9E5DD] py-6 md:grid-cols-4">
          {[
            ["참석", `${s.attending}명`],
            ["예상 인원", `${s.attendingHeadcount}명`],
            ["불참", `${s.declined}명`],
            ["미정", `${s.undecided}명`],
          ].map(([label, value]) => (
            <div key={label}>
              <dt className="text-[14px] text-[#6F6B64]">{label}</dt>
              <dd className="mt-1 text-[22px] text-[#292B2F]">{value}</dd>
            </div>
          ))}
        </dl>
      )}
      {s && (
        <p className="mt-3 text-[14px] text-[#6F6B64]">
          예상 인원은 참석한 분과 함께 오는 인원을 더한 숫자입니다.
        </p>
      )}

      {data && data.items.length > 0 && (
        <>
          <p className="mt-8">
            <a href={`/api/weddings/${weddingId}/responses.csv`} className="text-[15px] underline underline-offset-4">
              CSV로 내려받기
            </a>
          </p>
          <div role="group" aria-label="회신 보기" className="mt-6 flex gap-5 text-[15px]">
            {filters.map((f) => (
              <button
                key={f.id}
                type="button"
                aria-pressed={filter === f.id}
                onClick={() => setFilter(f.id)}
                className={filter === f.id ? "text-[#292B2F] underline underline-offset-4" : "text-[#6F6B64]"}
              >
                {f.label} {f.count}
              </button>
            ))}
          </div>
          <ul className="mt-3 border-t border-[#E9E5DD]">
            {shown.map((r) => (
              <li key={r.id} className="border-b border-[#E9E5DD] py-4">
                <div className="flex items-baseline gap-3">
                  <span className="text-[17px] text-[#292B2F]">{r.guestName}</span>
                  {r.world && <span className="text-[14px] text-[#6F6B64]">{r.world}</span>}
                  <span className="ml-auto text-[14px] text-[#292B2F]">
                    {STATUS[r.attendanceStatus]}
                    {r.attendanceStatus === "attending" && r.companionCount > 0 ? ` +${r.companionCount}` : ""}
                  </span>
                </div>
                {r.message && <p className="mt-2 whitespace-pre-wrap text-[15px] leading-6 text-[#292B2F]">{r.message}</p>}
                <div className="mt-2 flex items-center gap-4 text-[14px] text-[#6F6B64]">
                  {formatTime(r.createdAt)}
                  <button type="button" onClick={() => remove(r)} className="underline underline-offset-4">
                    삭제
                  </button>
                </div>
              </li>
            ))}
          </ul>
        </>
      )}
      {data && data.items.length === 0 && (
        <p className="mt-8 text-[15px] text-[#6F6B64]">아직 받은 회신이 없습니다. 청첩장을 공개하고 주소를 보내 보세요.</p>
      )}

      <h2 className="mt-16 text-[18px] font-semibold text-[#292B2F]">방명록</h2>
      {book && book.length === 0 && (
        <p className="mt-4 text-[15px] text-[#6F6B64]">아직 남겨진 방명록이 없습니다.</p>
      )}
      {book && book.length > 0 && (
        <ul className="mt-4 border-t border-[#E9E5DD]">
          {book.map((e) => (
            <li key={e.id} className="border-b border-[#E9E5DD] py-4">
              <div className="flex items-baseline gap-3">
                <span className="text-[17px] text-[#292B2F]">{e.authorName}</span>
                {e.world && <span className="text-[14px] text-[#6F6B64]">{e.world}</span>}
                <span className="ml-auto flex gap-3 text-[14px] text-[#A33B2F]">
                  {e.reportCount > 0 && <span>신고 {e.reportCount}건</span>}
                  {e.visibility === "hidden" && <span>숨김</span>}
                </span>
              </div>
              <p className="mt-2 whitespace-pre-wrap text-[15px] leading-6 text-[#292B2F]">{e.content}</p>
              <div className="mt-2 flex items-center gap-4 text-[14px] text-[#6F6B64]">
                {formatTime(e.createdAt)}
                <button type="button" onClick={() => toggleHidden(e)} className="underline underline-offset-4">
                  {e.visibility === "visible" ? "숨기기" : "다시 보이기"}
                </button>
                <button type="button" onClick={() => removeEntry(e)} className="underline underline-offset-4">
                  삭제
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </main>
  );
}
