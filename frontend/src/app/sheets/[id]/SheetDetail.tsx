"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useEffect, useState, type FormEvent } from "react";
import VerifyBanner from "@/components/auth/VerifyBanner";
import {
  APPLICATION_LABEL,
  applySheet,
  blockSheetOwner,
  getSheet,
  reportSheet,
  REPORT_REASONS,
  photoUrl,
  STATUS_LABEL,
  withdrawApplication,
  type Sheet,
} from "@/lib/sheet/api";
import { AfterAcceptGuide, areaInput, headline, MatchBadge, RequireLogin, SAFETY, SheetFacts, textInput, useSchema, wrap, btn, btnLine } from "../shared";

export default function SheetDetail() {
  return (
    <RequireLogin>
      <Inner />
    </RequireLogin>
  );
}

function Inner() {
  const { id } = useParams<{ id: string }>();
  const sheetId = Number(id);
  const router = useRouter();
  const schema = useSchema();
  const [sheet, setSheet] = useState<Sheet | null>(null);
  const [missing, setMissing] = useState(false);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const [name, setName] = useState("");
  const [message, setMessage] = useState("");
  const [adult, setAdult] = useState(false);

  const [reporting, setReporting] = useState(false);
  const [reason, setReason] = useState("contact");
  const [detail, setDetail] = useState("");
  const [reported, setReported] = useState(false);

  useEffect(() => {
    if (!Number.isInteger(sheetId)) return;
    let alive = true;
    getSheet(sheetId).then((res) => {
      if (!alive) return;
      if (res.ok) setSheet(res.data);
      else if (res.status === 404) setMissing(true);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, [sheetId]);

  async function onApply(e: FormEvent) {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    setError("");
    const res = await applySheet(sheetId, { characterName: name, message, adultConfirmed: adult });
    setBusy(false);
    if (res.ok) setSheet(res.data);
    else setError(res.messages[0] ?? "지원하지 못했습니다.");
  }

  async function onWithdraw() {
    if (busy || !window.confirm("지원을 취소할까요?")) return;
    setBusy(true);
    const res = await withdrawApplication(sheetId);
    if (res.ok) {
      const again = await getSheet(sheetId);
      if (again.ok) setSheet(again.data);
    } else setError(res.messages[0] ?? "취소하지 못했습니다.");
    setBusy(false);
  }

  async function onBlock() {
    if (busy) return;
    if (!window.confirm("이 글쓴이를 차단할까요? 서로의 모집글이 보이지 않게 됩니다. 차단 목록에서 언제든 풀 수 있습니다.")) return;
    setBusy(true);
    const res = await blockSheetOwner(sheetId);
    setBusy(false);
    if (res.ok) router.push("/sheets");
    else setError(res.messages[0] ?? "차단하지 못했습니다.");
  }

  async function onReport(e: FormEvent) {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    const res = await reportSheet(sheetId, reason, detail);
    setBusy(false);
    if (res.ok) {
      setReported(true);
      setReporting(false);
    } else setError(res.messages[0] ?? "신고하지 못했습니다.");
  }

  if (!Number.isInteger(sheetId) || missing) {
    return (
      <main className={wrap}>
        <p className="text-[15px] text-[#292B2F]">찾을 수 없는 글입니다. 내려갔거나 삭제되었을 수 있습니다.</p>
        <Link href="/sheets" className="mt-4 inline-block text-[15px] underline underline-offset-4">
          언약시트 목록
        </Link>
      </main>
    );
  }
  if (!sheet || !schema) {
    return (
      <main className={wrap}>
        {error ? <p role="alert" className="text-[14px] text-[#A33B2F]">{error}</p> : null}
      </main>
    );
  }

  const app = sheet.myApplication;

  return (
    <main className={wrap}>
      <Link href="/sheets" className="text-[13px] text-[#89857E] underline underline-offset-4">
        언약시트 목록
      </Link>
      <h1 className="mt-3 font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[34px]">
        {headline(schema, sheet.content)}
      </h1>
      <p className="mt-2 text-[13px] text-[#89857E]">
        <span className={sheet.status === "open" ? "text-[#8A6E43]" : "text-[#A33B2F]"}>{STATUS_LABEL[sheet.status]}</span>
        {sheet.mine && " · 내 글"}
        {sheet.mine && !sheet.published && " · 아직 올리지 않음"}
        {sheet.hidden && " · 운영자가 숨김"}
      </p>
      {sheet.match && (
        <p className="mt-2">
          <MatchBadge match={sheet.match} detail />
        </p>
      )}
      <p className="mt-4 border-l-2 border-[#B99B68] pl-3 text-[13px] leading-6 text-[#5E5A54]">{SAFETY}</p>

      {error && (
        <p role="alert" className="mt-4 text-[14px] text-[#A33B2F]">
          {error}
        </p>
      )}

      {sheet.mine ? (
        <div className="mt-6 flex flex-wrap gap-3">
          <Link href={`/sheets/${sheet.id}/edit`} className={`${btnLine} inline-flex items-center`}>
            수정하기
          </Link>
          <Link href="/sheets/mine" className={`${btnLine} inline-flex items-center`}>
            지원서 보기
          </Link>
        </div>
      ) : (
        <section className="mt-8 border-y border-[#292B2F] py-6" aria-label="지원">
          {sheet.reveal ? (
            <div>
              <p className="text-[15px] font-semibold text-[#292B2F]">지원이 수락되었습니다.</p>
              <dl className="mt-3 grid gap-1 text-[15px] md:grid-cols-[120px_1fr]">
                <dt className="text-[#89857E]">모집자 캐릭터명</dt>
                <dd className="text-[#292B2F]">{sheet.reveal.characterName}</dd>
                <dt className="text-[#89857E]">오픈카톡</dt>
                <dd className="break-all">
                  {sheet.reveal.kakaoUrl && (
                    <a href={sheet.reveal.kakaoUrl} target="_blank" rel="noopener noreferrer" className="underline underline-offset-4">
                      {sheet.reveal.kakaoUrl}
                    </a>
                  )}
                </dd>
              </dl>
              <AfterAcceptGuide role="applicant" />
            </div>
          ) : app ? (
            <div>
              <p className="text-[15px] text-[#292B2F]">내 지원: {APPLICATION_LABEL[app.status] ?? app.status}</p>
              {app.status !== "accepted" && (
                <button type="button" onClick={onWithdraw} disabled={busy} className="mt-3 text-[13px] text-[#89857E] underline underline-offset-4">
                  지원 취소
                </button>
              )}
            </div>
          ) : sheet.status === "open" ? (
            <form onSubmit={onApply} className="space-y-5">
              <p className="text-[15px] font-semibold text-[#292B2F]">지원하기</p>
              <VerifyBanner />
              <label className="block">
                <span className="text-[12px] text-[#89857E]">내 캐릭터명 (수락되기 전에는 모집자에게 보이지 않습니다)</span>
                <input value={name} onChange={(e) => setName(e.target.value)} maxLength={40} required className={textInput} />
              </label>
              <label className="block">
                <span className="text-[12px] text-[#89857E]">모집자에게 전할 말 (선택)</span>
                <textarea value={message} onChange={(e) => setMessage(e.target.value)} maxLength={500} rows={4} className={areaInput} />
              </label>
              <label className="flex items-start gap-2 text-[14px] leading-6 text-[#292B2F]">
                <input type="checkbox" checked={adult} onChange={(e) => setAdult(e.target.checked)} className="mt-1 h-4 w-4 accent-[#292B2F]" />
                성인입니다. 인게임과 음성 채팅 안에서만 교류하겠습니다.
              </label>
              <button type="submit" disabled={busy || !name.trim() || !adult} className={btn}>
                지원하기
              </button>
            </form>
          ) : (
            <p className="text-[15px] text-[#5E5A54]">지금은 지원을 받지 않는 글입니다.</p>
          )}
        </section>
      )}

      {sheet.photos.length > 0 && (
        <ul className="mt-6 flex flex-wrap gap-3">
          {sheet.photos.map((pid) => (
            <li key={pid} className="w-full max-w-[280px] md:w-[calc(33.333%-0.5rem)]">
              {/* eslint-disable-next-line @next/next/no-img-element */}
              <img src={photoUrl(sheet.id, pid)} alt="모집글 대표 사진" className="aspect-[4/3] w-full object-cover" />
            </li>
          ))}
        </ul>
      )}

      <SheetFacts schema={schema} sheet={sheet} />

      {!sheet.mine && (
        <div className="mt-12 border-t border-[#E9E5DD] pt-6">
          {reported ? (
            <p className="text-[13px] text-[#5E5A54]">신고를 받았습니다. 운영자가 확인합니다.</p>
          ) : reporting ? (
            <form onSubmit={onReport} className="space-y-3">
              <p className="text-[14px] font-semibold text-[#292B2F]">이 글 신고하기</p>
              <select value={reason} onChange={(e) => setReason(e.target.value)} className="h-10 w-full border border-[#D8CFC0] bg-transparent px-2 text-[14px]">
                {REPORT_REASONS.map(([v, l]) => (
                  <option key={v} value={v}>
                    {l}
                  </option>
                ))}
              </select>
              <textarea value={detail} onChange={(e) => setDetail(e.target.value)} maxLength={300} rows={3} placeholder="자세한 내용 (선택)" className="w-full border border-[#D8CFC0] bg-transparent p-2 text-[14px]" />
              <div className="flex gap-3">
                <button type="submit" disabled={busy} className={btn}>
                  신고하기
                </button>
                <button type="button" onClick={() => setReporting(false)} className={btnLine}>
                  취소
                </button>
              </div>
            </form>
          ) : (
            <div className="flex gap-6 text-[13px] text-[#89857E]">
              <button type="button" onClick={() => setReporting(true)} className="underline underline-offset-4">
                이 글 신고하기
              </button>
              <button type="button" onClick={onBlock} disabled={busy} className="underline underline-offset-4">
                이 글쓴이 차단
              </button>
            </div>
          )}
        </div>
      )}
    </main>
  );
}
