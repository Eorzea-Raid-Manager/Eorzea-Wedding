"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { createWedding } from "@/lib/wedding/api";
import {
  acceptApplication,
  APPLICATION_LABEL,
  appliedSheets,
  blockApplicant,
  bumpSheet,
  declineApplication,
  deleteSheet,
  labelOf,
  listApplications,
  listBlocks,
  mySheets,
  setSheetStatus,
  STATUS_LABEL,
  unblock,
  type BlockView,
  withdrawApplication,
  type ApplicationView,
  type AppliedView,
  type Schema,
  type Sheet,
  type SheetStatus,
} from "@/lib/sheet/api";
import { AfterAcceptGuide, btnLine, headline, MatchBadge, RequireLogin, useSchema, wrap } from "../shared";

export default function MySheets() {
  return (
    <RequireLogin>
      <Inner />
    </RequireLogin>
  );
}

function Inner() {
  const schema = useSchema();
  const [tab, setTab] = useState<"mine" | "applied" | "blocked">("mine");
  return (
    <main className={wrap}>
      <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">내 언약시트</h1>
      <div className="mt-6 flex gap-6 border-b border-[#D8CFC0] text-[16px]">
        {(
          [
            ["mine", "내가 쓴 글"],
            ["applied", "내가 지원한 글"],
            ["blocked", "차단 목록"],
          ] as const
        ).map(([k, label]) => (
          <button
            key={k}
            type="button"
            onClick={() => setTab(k)}
            className={`pb-2 ${tab === k ? "border-b-2 border-[#292B2F] text-[#292B2F]" : "text-[#6F6B64]"}`}
          >
            {label}
          </button>
        ))}
      </div>
      {schema && tab === "mine" && <MineList schema={schema} />}
      {schema && tab === "applied" && <AppliedList schema={schema} />}
      {tab === "blocked" && <BlockedList />}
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

  if (error) return <p className="mt-6 text-[15px] text-[#A33B2F]">{error}</p>;
  if (!items) return null;
  return (
    <div className="mt-6">
      <Link href="/sheets/new" className={`${btnLine} inline-flex items-center`}>
        모집글 쓰기
      </Link>
      {items.length === 0 && <p className="mt-6 text-[15px] text-[#6F6B64]">아직 쓴 글이 없습니다.</p>}
      <ul className="mt-6 divide-y divide-[#E4DCCE]">
        {items.map((s) => (
          <MineRow key={s.id} schema={schema} sheet={s} onChanged={reload} />
        ))}
      </ul>
    </div>
  );
}

function MineRow({ schema, sheet, onChanged }: { schema: Schema; sheet: Sheet; onChanged: () => void }) {
  const router = useRouter();
  const [open, setOpen] = useState(false);
  const [apps, setApps] = useState<ApplicationView[] | null>(null);
  const [sort, setSort] = useState<"recent" | "match">("recent");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const canBump = sheet.published && !sheet.hidden && sheet.status === "open";

  async function loadApps(order: "recent" | "match" = sort) {
    const res = await listApplications(sheet.id, order);
    if (res.ok) setApps(res.data);
    else setError(res.messages[0] ?? "지원 목록을 불러오지 못했습니다.");
  }

  async function toggle() {
    const next = !open;
    setOpen(next);
    if (next) await loadApps();
  }

  async function changeSort(order: "recent" | "match") {
    setSort(order);
    await loadApps(order);
  }

  async function bump() {
    if (busy) return;
    setBusy(true);
    setError("");
    const res = await bumpSheet(sheet.id);
    setBusy(false);
    if (res.ok) onChanged();
    else setError(res.messages[0] ?? "끌어올리지 못했습니다.");
  }

  async function block(a: ApplicationView) {
    if (!window.confirm("이 지원자를 차단할까요? 서로의 모집글이 보이지 않게 되고, 처리하지 않은 지원은 거절됩니다.")) return;
    const res = await blockApplicant(sheet.id, a.id);
    if (res.ok) await loadApps();
    else setError(res.messages[0] ?? "차단하지 못했습니다.");
  }

  /** 수락한 지원자와 예식을 만든다. 이름은 신랑·신부 칸에 채워 두고, 바꾸거나 상대를 초대하는 것은 다음 화면에서 한다. */
  async function makeWedding(a: ApplicationView) {
    if (busy || !a.characterName) return;
    if (!window.confirm(`${a.characterName} 님과 함께할 예식을 새로 만듭니다. 계속할까요?`)) return;
    setBusy(true);
    setError("");
    const world = typeof sheet.content.world === "string" ? labelOf(schema, "world", sheet.content.world) : undefined;
    const mine = sheet.characterName ?? "";
    const res = await createWedding({
      title: `${mine} & ${a.characterName}`.slice(0, 100),
      groomCharacter: mine || undefined,
      brideCharacter: a.characterName,
      world,
    });
    setBusy(false);
    if (res.ok) router.push(`/weddings/${res.data.id}/members`);
    else setError(res.messages[0] ?? "예식을 만들지 못했습니다.");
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
        <Link href={`/sheets/${sheet.id}`} className="text-[16px] text-[#292B2F] underline-offset-4 hover:underline">
          {headline(schema, sheet.content) || "(내용 없음)"}
        </Link>
        <span className="text-[14px] text-[#6F6B64]">
          {sheet.hidden ? "운영자가 가림" : sheet.published ? "올라가 있음" : "임시저장"}
          {sheet.applicationCount ? ` · 지원 ${sheet.applicationCount}` : ""}
        </span>
      </div>
      <div className="mt-3 flex flex-wrap items-center gap-4 text-[14px]">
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
        {canBump && (
          <button type="button" onClick={bump} disabled={busy} className="underline underline-offset-4 disabled:opacity-50">
            끌어올리기
          </button>
        )}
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
      {canBump && sheet.nextBumpAt && (
        <p className="mt-2 text-[14px] text-[#6F6B64]">
          끌어올리기는 하루에 한 번입니다. 다음 가능 시각: {new Date(sheet.nextBumpAt).toLocaleString("ko-KR")}
        </p>
      )}
      {error && <p className="mt-2 text-[14px] text-[#A33B2F]">{error}</p>}
      {open && apps && apps.length > 1 && (
        <label className="mt-4 flex items-center gap-2 text-[14px] text-[#5E5A54]">
          정렬
          <select
            value={sort}
            onChange={(e) => changeSort(e.target.value as "recent" | "match")}
            className="border border-[#D8CFC0] bg-transparent px-2 py-1"
          >
            <option value="recent">최근 지원순</option>
            <option value="match">조건 일치율 높은 순</option>
          </select>
        </label>
      )}
      {open && apps && (
        <ul className="mt-4 space-y-3 border-l-2 border-[#E4DCCE] pl-4">
          {apps.length === 0 && <li className="text-[14px] text-[#6F6B64]">받은 지원이 없습니다.</li>}
          {apps.map((a) => (
            <li key={a.id} className="text-[15px] leading-6 text-[#292B2F]">
              <span className="text-[14px] text-[#6F6B64]">
                {APPLICATION_LABEL[a.status]}
                {a.characterName ? ` · ${a.characterName}` : ""}
              </span>
              {a.match && (
                <p className="mt-1">
                  <MatchBadge match={a.match} detail />
                </p>
              )}
              <p className="whitespace-pre-wrap">{a.message || "(남긴 말 없음)"}</p>
              <div className="mt-1 flex flex-wrap gap-4 text-[14px]">
                {a.status === "pending" && (
                  <>
                    <button type="button" onClick={() => decide(a, true)} className="underline underline-offset-4">
                      수락
                    </button>
                    <button type="button" onClick={() => decide(a, false)} className="text-[#6F6B64] underline underline-offset-4">
                      거절
                    </button>
                  </>
                )}
                {a.status === "accepted" && (
                  <button type="button" onClick={() => makeWedding(a)} disabled={busy} className="underline underline-offset-4 disabled:opacity-50">
                    예식 만들기
                  </button>
                )}
                <button type="button" onClick={() => block(a)} className="text-[#A33B2F] underline underline-offset-4">
                  차단
                </button>
              </div>
              {a.status === "accepted" && <AfterAcceptGuide role="owner" />}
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

  if (error) return <p className="mt-6 text-[15px] text-[#A33B2F]">{error}</p>;
  if (!items) return null;
  if (items.length === 0) return <p className="mt-6 text-[15px] text-[#6F6B64]">지원한 글이 없습니다.</p>;
  return (
    <ul className="mt-6 divide-y divide-[#E4DCCE]">
      {items.map((a) => (
        <li key={a.applicationId} className="py-5">
          <div className="flex flex-wrap items-baseline justify-between gap-2">
            <Link href={`/sheets/${a.sheet.id}`} className="text-[16px] text-[#292B2F] underline-offset-4 hover:underline">
              {headline(schema, a.sheet.content) || "(내용 없음)"}
            </Link>
            <span className="text-[14px] text-[#6F6B64]">{APPLICATION_LABEL[a.status]}</span>
          </div>
          {a.status === "accepted" && a.sheet.reveal && (
            <p className="mt-2 text-[15px] leading-6 text-[#292B2F]">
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
          {a.status === "accepted" && a.sheet.reveal && <AfterAcceptGuide role="applicant" />}
          {a.status === "pending" && (
            <button type="button" onClick={() => withdraw(a)} className="mt-2 text-[14px] text-[#6F6B64] underline underline-offset-4">
              지원 취소
            </button>
          )}
        </li>
      ))}
    </ul>
  );
}

function BlockedList() {
  const [items, setItems] = useState<BlockView[] | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let alive = true;
    listBlocks().then((res) => {
      if (!alive) return;
      if (res.ok) setItems(res.data);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, []);

  async function release(b: BlockView) {
    const res = await unblock(b.id);
    if (res.ok) setItems((cur) => (cur ? cur.filter((x) => x.id !== b.id) : cur));
    else setError(res.messages[0] ?? "해제하지 못했습니다.");
  }

  if (error) return <p className="mt-6 text-[15px] text-[#A33B2F]">{error}</p>;
  if (!items) return null;
  return (
    <div className="mt-6">
      <p className="text-[14px] leading-6 text-[#5E5A54]">
        차단한 사람과는 서로의 모집글이 보이지 않고 지원도 할 수 없습니다. 누구인지는 표시되지 않습니다.
      </p>
      {items.length === 0 && <p className="mt-4 text-[15px] text-[#6F6B64]">차단한 사람이 없습니다.</p>}
      <ul className="mt-4 divide-y divide-[#E4DCCE]">
        {items.map((b, i) => (
          <li key={b.id} className="flex items-baseline justify-between py-3 text-[15px] text-[#292B2F]">
            <span>
              차단한 사용자 {items.length - i}
              <span className="ml-3 text-[14px] text-[#6F6B64]">{new Date(b.createdAt).toLocaleDateString("ko-KR")}</span>
            </span>
            <button type="button" onClick={() => release(b)} className="text-[14px] underline underline-offset-4">
              차단 해제
            </button>
          </li>
        ))}
      </ul>
    </div>
  );
}
