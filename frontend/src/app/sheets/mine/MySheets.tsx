"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import {
  acceptApplication,
  APPLICATION_LABEL,
  appliedSheets,
  declineApplication,
  deleteSheet,
  listApplications,
  mySheets,
  setSheetStatus,
  STATUS_LABEL,
  withdrawApplication,
  type ApplicationView,
  type AppliedView,
  type Schema,
  type Sheet,
  type SheetStatus,
} from "@/lib/sheet/api";
import { btnLine, headline, RequireLogin, useSchema, wrap } from "../shared";

export default function MySheets() {
  return (
    <RequireLogin>
      <Inner />
    </RequireLogin>
  );
}

function Inner() {
  const schema = useSchema();
  const [tab, setTab] = useState<"mine" | "applied">("mine");
  return (
    <main className={wrap}>
      <h1 className="font-serif-kr text-[28px] text-[#292B2F]">내 언약시트</h1>
      <div className="mt-6 flex gap-6 border-b border-[#D8CFC0] text-[15px]">
        {(
          [
            ["mine", "내가 쓴 글"],
            ["applied", "내가 지원한 글"],
          ] as const
        ).map(([k, label]) => (
          <button
            key={k}
            type="button"
            onClick={() => setTab(k)}
            className={`pb-2 ${tab === k ? "border-b-2 border-[#292B2F] text-[#292B2F]" : "text-[#89857E]"}`}
          >
            {label}
          </button>
        ))}
      </div>
      {schema && (tab === "mine" ? <MineList schema={schema} /> : <AppliedList schema={schema} />)}
    </main>
  );
}

function MineList({ schema }: { schema: Schema }) {
  const [items, setItems] = useState<Sheet[] | null>(null);
  const [error, setError] = useState("");

  const reload = useCallback(async () => {
    const res = await mySheets();
    if (res.ok) setItems(res.data);
    else setError(res.messages[0] ?? "불러오지 못했습니다.");
  }, []);

  useEffect(() => {
    let alive = true;
    mySheets().then((res) => {
      if (!alive) return;
      if (res.ok) setItems(res.data);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, []);

  if (error) return <p className="mt-6 text-[14px] text-[#A33B2F]">{error}</p>;
  if (!items) return null;
  return (
    <div className="mt-6">
      <Link href="/sheets/new" className={`${btnLine} inline-flex items-center`}>
        모집글 쓰기
      </Link>
      {items.length === 0 && <p className="mt-6 text-[14px] text-[#89857E]">아직 쓴 글이 없습니다.</p>}
      <ul className="mt-6 divide-y divide-[#E4DCCE]">
        {items.map((s) => (
          <MineRow key={s.id} schema={schema} sheet={s} onChanged={reload} />
        ))}
      </ul>
    </div>
  );
}

function MineRow({ schema, sheet, onChanged }: { schema: Schema; sheet: Sheet; onChanged: () => void }) {
  const [open, setOpen] = useState(false);
  const [apps, setApps] = useState<ApplicationView[] | null>(null);
  const [error, setError] = useState("");

  async function loadApps() {
    const res = await listApplications(sheet.id);
    if (res.ok) setApps(res.data);
    else setError(res.messages[0] ?? "지원 목록을 불러오지 못했습니다.");
  }

  async function toggle() {
    const next = !open;
    setOpen(next);
    if (next) await loadApps();
  }

  async function changeStatus(status: SheetStatus) {
    const res = await setSheetStatus(sheet.id, status);
    if (res.ok) onChanged();
    else setError(res.messages[0] ?? "바꾸지 못했습니다.");
  }

  async function remove() {
    if (!window.confirm("이 글과 받은 지원이 모두 지워집니다. 되돌릴 수 없습니다. 지울까요?")) return;
    const res = await deleteSheet(sheet.id);
    if (res.ok) onChanged();
    else setError(res.messages[0] ?? "지우지 못했습니다.");
  }

  async function decide(a: ApplicationView, accept: boolean) {
    const res = accept ? await acceptApplication(sheet.id, a.id) : await declineApplication(sheet.id, a.id);
    if (res.ok) {
      await loadApps();
      onChanged();
    } else setError(res.messages[0] ?? "처리하지 못했습니다.");
  }

  return (
    <li className="py-5">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <Link href={`/sheets/${sheet.id}`} className="text-[15px] text-[#292B2F] underline-offset-4 hover:underline">
          {headline(schema, sheet.content) || "(내용 없음)"}
        </Link>
        <span className="text-[12px] text-[#89857E]">
          {sheet.hidden ? "운영자가 가림" : sheet.published ? "올라가 있음" : "임시저장"}
          {sheet.applicationCount ? ` · 지원 ${sheet.applicationCount}` : ""}
        </span>
      </div>
      <div className="mt-3 flex flex-wrap items-center gap-4 text-[13px]">
        <label className="flex items-center gap-2 text-[#5E5A54]">
          모집 상태
          <select
            value={sheet.status}
            onChange={(e) => changeStatus(e.target.value as SheetStatus)}
            className="border border-[#D8CFC0] bg-transparent px-2 py-1"
          >
            {(["open", "contacting", "closed"] as const).map((k) => (
              <option key={k} value={k}>
                {STATUS_LABEL[k]}
              </option>
            ))}
          </select>
        </label>
        <Link href={`/sheets/${sheet.id}/edit`} className="underline underline-offset-4">
          수정
        </Link>
        <button type="button" onClick={toggle} className="underline underline-offset-4">
          {open ? "지원 닫기" : "받은 지원 보기"}
        </button>
        <button type="button" onClick={remove} className="text-[#A33B2F] underline underline-offset-4">
          삭제
        </button>
      </div>
      {error && <p className="mt-2 text-[13px] text-[#A33B2F]">{error}</p>}
      {open && apps && (
        <ul className="mt-4 space-y-3 border-l-2 border-[#E4DCCE] pl-4">
          {apps.length === 0 && <li className="text-[13px] text-[#89857E]">받은 지원이 없습니다.</li>}
          {apps.map((a) => (
            <li key={a.id} className="text-[14px] leading-6 text-[#292B2F]">
              <span className="text-[12px] text-[#89857E]">
                {APPLICATION_LABEL[a.status]}
                {a.characterName ? ` · ${a.characterName}` : ""}
              </span>
              <p className="whitespace-pre-wrap">{a.message || "(남긴 말 없음)"}</p>
              {a.status === "pending" && (
                <div className="mt-1 flex gap-4 text-[13px]">
                  <button type="button" onClick={() => decide(a, true)} className="underline underline-offset-4">
                    수락
                  </button>
                  <button type="button" onClick={() => decide(a, false)} className="text-[#89857E] underline underline-offset-4">
                    거절
                  </button>
                </div>
              )}
            </li>
          ))}
        </ul>
      )}
    </li>
  );
}

function AppliedList({ schema }: { schema: Schema }) {
  const [items, setItems] = useState<AppliedView[] | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let alive = true;
    appliedSheets().then((res) => {
      if (!alive) return;
      if (res.ok) setItems(res.data);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, []);

  async function withdraw(a: AppliedView) {
    const res = await withdrawApplication(a.sheet.id);
    if (!res.ok) {
      setError(res.messages[0] ?? "취소하지 못했습니다.");
      return;
    }
    setItems((cur) => (cur ? cur.filter((x) => x.applicationId !== a.applicationId) : cur));
  }

  if (error) return <p className="mt-6 text-[14px] text-[#A33B2F]">{error}</p>;
  if (!items) return null;
  if (items.length === 0) return <p className="mt-6 text-[14px] text-[#89857E]">지원한 글이 없습니다.</p>;
  return (
    <ul className="mt-6 divide-y divide-[#E4DCCE]">
      {items.map((a) => (
        <li key={a.applicationId} className="py-5">
          <div className="flex flex-wrap items-baseline justify-between gap-2">
            <Link href={`/sheets/${a.sheet.id}`} className="text-[15px] text-[#292B2F] underline-offset-4 hover:underline">
              {headline(schema, a.sheet.content) || "(내용 없음)"}
            </Link>
            <span className="text-[12px] text-[#89857E]">{APPLICATION_LABEL[a.status]}</span>
          </div>
          {a.status === "accepted" && a.sheet.reveal && (
            <p className="mt-2 text-[14px] leading-6 text-[#292B2F]">
              캐릭터명 {a.sheet.reveal.characterName}
              {a.sheet.reveal.kakaoUrl && (
                <>
                  {" · "}
                  <a href={a.sheet.reveal.kakaoUrl} target="_blank" rel="noopener noreferrer" className="underline underline-offset-4">
                    오픈카톡 열기
                  </a>
                </>
              )}
            </p>
          )}
          {a.status === "pending" && (
            <button type="button" onClick={() => withdraw(a)} className="mt-2 text-[13px] text-[#89857E] underline underline-offset-4">
              지원 취소
            </button>
          )}
        </li>
      ))}
    </ul>
  );
}
