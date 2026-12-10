"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import VerifyBanner from "@/components/auth/VerifyBanner";
import {
  deleteSavedSearch,
  listSavedSearches,
  listSheets,
  photoUrl,
  saveSearch,
  STATUS_LABEL,
  type SavedSearch,
  type Schema,
  type SheetPage,
} from "@/lib/sheet/api";
import { headline, listOf, MatchBadge, RequireLogin, SAFETY, useSchema, wrap, btn, btnLine } from "./shared";

type Filters = Record<string, string[]>;

/** 1·2번(글쓴이 자신의 정보)은 서버만 빼고 검색 조건에서 뺀다. */
const FIRST_FILTER_SECTION = 3;

export default function SheetsView() {
  return (
    <RequireLogin>
      <Inner />
    </RequireLogin>
  );
}

function Inner() {
  const schema = useSchema();
  const [filters, setFilters] = useState<Filters>({});
  const [onlyOpen, setOnlyOpen] = useState(true);
  const [page, setPage] = useState(0);
  const [data, setData] = useState<SheetPage | null>(null);
  const [error, setError] = useState("");
  const [saved, setSaved] = useState<SavedSearch[]>([]);
  const [savedTick, setSavedTick] = useState(0);
  const [searchName, setSearchName] = useState("");
  const [savedError, setSavedError] = useState("");

  useEffect(() => {
    let alive = true;
    listSavedSearches().then((res) => {
      if (alive && res.ok) setSaved(res.data);
    });
    return () => {
      alive = false;
    };
  }, [savedTick]);

  const query = useMemo(() => {
    const q = new URLSearchParams();
    for (const [k, v] of Object.entries(filters)) if (v.length) q.set(k, v.join(","));
    if (!onlyOpen) q.set("status", "all");
    if (page > 0) q.set("page", String(page));
    return q.toString();
  }, [filters, onlyOpen, page]);

  useEffect(() => {
    let alive = true;
    listSheets(query).then((res) => {
      if (!alive) return;
      if (res.ok) {
        setData(res.data);
        setError("");
      } else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, [query]);

  /** 현재 고른 조건(상태·쪽 제외)을 저장 형식으로 만든다. */
  function filterQuery() {
    const q: string[] = [];
    for (const [k, v] of Object.entries(filters)) if (v.length) q.push(`${k}=${v.join(",")}`);
    return q.join("&");
  }

  async function onSaveSearch() {
    setSavedError("");
    const res = await saveSearch(searchName, filterQuery());
    if (res.ok) {
      setSearchName("");
      setSavedTick((n) => n + 1);
    } else setSavedError(res.messages[0] ?? "저장하지 못했습니다.");
  }

  async function onDeleteSearch(id: number) {
    const res = await deleteSavedSearch(id);
    if (res.ok) setSavedTick((n) => n + 1);
    else setSavedError(res.messages[0] ?? "지우지 못했습니다.");
  }

  function applySaved(s: SavedSearch) {
    const next: Filters = {};
    for (const part of s.query.split("&")) {
      const eq = part.indexOf("=");
      if (eq > 0) next[part.slice(0, eq)] = part.slice(eq + 1).split(",").filter(Boolean);
    }
    setFilters(next);
    setPage(0);
  }

  function toggle(key: string, value: string) {
    setPage(0);
    setFilters((f) => {
      const cur = f[key] ?? [];
      return { ...f, [key]: cur.includes(value) ? cur.filter((x) => x !== value) : [...cur, value] };
    });
  }

  // 검색 조건: 서버 하나 + 3번 구역부터. 번호는 화면에 보이는 순서대로 다시 매긴다.
  const groups: { title: string; fields: Schema["fields"] }[] = [];
  if (schema) {
    const world = schema.fields.filter((f) => f.key === "world");
    if (world.length) groups.push({ title: "서버", fields: world });
    for (const section of schema.sections) {
      if (section.no < FIRST_FILTER_SECTION) continue;
      const fields = schema.fields.filter((f) => f.section === section.no && f.searchable);
      if (fields.length) groups.push({ title: section.title, fields });
    }
  }

  const picked = Object.values(filters).reduce((n, v) => n + v.length, 0);

  return (
    <main className={wrap}>
      <h1 className="font-serif-kr text-[30px] leading-tight text-[#292B2F] md:text-[36px]">언약시트</h1>
      <p className="mt-4 max-w-[640px] text-[16px] leading-[1.9] text-[#4A4741]">
        예식 파트너와 동료를 찾는 모집글입니다. 모든 글은 익명이고, 캐릭터명과 오픈카톡 링크는 모집자가 지원을 수락한 뒤에만
        서로에게 보입니다. 성인만 쓸 수 있습니다.
      </p>
      <p className="mt-3 max-w-[640px] border-l-2 border-[#B99B68] pl-3 text-[14px] leading-6 text-[#5E5A54]">{SAFETY}</p>
      <VerifyBanner />

      <div className="mt-8 flex flex-wrap gap-3">
        <Link href="/sheets/new" className={`${btn} inline-flex items-center`}>
          모집글 쓰기
        </Link>
        <Link href="/sheets/mine" className={`${btnLine} inline-flex items-center`}>
          내 언약시트
        </Link>
      </div>

      <section className="mt-10" aria-label="조건으로 찾기">
        <div className="flex items-baseline justify-between border-b border-[#292B2F] pb-2">
          <h2 className="text-[16px] font-semibold text-[#292B2F]">조건으로 찾기{picked ? ` (${picked})` : ""}</h2>
          {picked > 0 && (
            <button
              type="button"
              onClick={() => {
                setFilters({});
                setPage(0);
              }}
              className="text-[14px] text-[#89857E] underline underline-offset-4"
            >
              모두 지우기
            </button>
          )}
        </div>
        {saved.length > 0 && (
          <div className="mt-3 flex flex-wrap items-center gap-x-4 gap-y-1 text-[14px]">
            <span className="text-[#89857E]">저장한 검색</span>
            {saved.map((s) => (
              <span key={s.id} className="inline-flex items-center gap-1">
                <button type="button" onClick={() => applySaved(s)} className="text-[#292B2F] underline underline-offset-4">
                  {s.name}
                </button>
                <button type="button" onClick={() => onDeleteSearch(s.id)} aria-label={`${s.name} 지우기`} className="text-[#89857E]">
                  ×
                </button>
              </span>
            ))}
          </div>
        )}
        {picked > 0 && (
          <div className="mt-3 flex flex-wrap items-center gap-3">
            <input
              value={searchName}
              onChange={(e) => setSearchName(e.target.value)}
              maxLength={30}
              placeholder="이 조건의 이름"
              className="h-9 w-44 border-0 border-b border-[#D8CFC0] bg-transparent text-[15px] outline-none placeholder:text-[#B5B0A6] focus:border-[#292B2F]"
            />
            <button type="button" onClick={onSaveSearch} disabled={!searchName.trim()} className="text-[14px] underline underline-offset-4 disabled:opacity-40">
              이 조건 저장
            </button>
            <span className="text-[14px] text-[#89857E]">저장하면 새 글이 올라올 때 하루 요약 메일로 알려 드립니다.</span>
          </div>
        )}
        {savedError && (
          <p role="alert" className="mt-2 text-[14px] text-[#A33B2F]">
            {savedError}
          </p>
        )}
        <label className="mt-3 flex items-center gap-2 text-[15px] text-[#292B2F]">
          <input
            type="checkbox"
            checked={onlyOpen}
            onChange={(e) => {
              setOnlyOpen(e.target.checked);
              setPage(0);
            }}
            className="h-4 w-4 accent-[#292B2F]"
          />
          지원을 받는 글만 보기
        </label>
        {groups.map((group, index) => {
          const fields = group.fields;
          return (
            <details key={group.title} className="border-b border-[#E9E5DD] py-3">
              <summary className="cursor-pointer text-[15px] text-[#292B2F]">
                <span className="mr-2 text-[14px] text-[#B99B68]">{String(index + 1).padStart(2, "0")}</span>
                {group.title}
              </summary>
              <div className="mt-3 space-y-4">
                {fields.map((f) => (
                  <fieldset key={f.key}>
                    <legend className="text-[14px] text-[#89857E]">{f.label}</legend>
                    <div className="mt-1 flex flex-wrap gap-x-5 gap-y-1">
                      {f.options.map((o) => (
                        <label key={o.value} className="flex items-center gap-1.5 text-[15px] text-[#292B2F]">
                          <input
                            type="checkbox"
                            checked={(filters[f.key] ?? []).includes(o.value)}
                            onChange={() => toggle(f.key, o.value)}
                            className="h-4 w-4 accent-[#292B2F]"
                          />
                          {o.label}
                        </label>
                      ))}
                    </div>
                  </fieldset>
                ))}
              </div>
            </details>
          );
        })}
      </section>

      <section className="mt-10" aria-label="모집글 목록">
        {error && (
          <p role="alert" className="text-[15px] text-[#A33B2F]">
            {error}
          </p>
        )}
        {data && schema && (
          <>
            <p className="text-[14px] text-[#89857E]">
              {data.total}개의 모집글 · 내 모집글을 써 두면 조건 일치율이 함께 표시됩니다.
            </p>
            {data.items.length === 0 && (
              <p className="mt-6 text-[16px] leading-7 text-[#5E5A54]">조건에 맞는 모집글이 없습니다. 조건을 줄여 보세요.</p>
            )}
            <ul className="mt-2 border-t border-[#292B2F]">
              {data.items.map((s) => {
                const styles = listOf(schema, s.content, "styles");
                const keywords = typeof s.content.keywords === "string" ? s.content.keywords : "";
                return (
                  <li key={s.id} className="border-b border-[#E9E5DD]">
                    <Link href={`/sheets/${s.id}`} className="flex items-start gap-4 py-4 hover:bg-[#F5F1E8]/60">
                      {s.photos.length > 0 && (
                        // eslint-disable-next-line @next/next/no-img-element
                        <img src={photoUrl(s.id, s.photos[0])} alt="" className="h-[60px] w-[80px] shrink-0 object-cover" />
                      )}
                      <div className="min-w-0 flex-1">
                      <p className="flex flex-wrap items-baseline gap-x-3 text-[17px] text-[#292B2F]">
                        <span className="font-semibold">{headline(schema, s.content)}</span>
                        {s.status !== "open" && (
                          <span className="text-[14px] text-[#A33B2F]">{STATUS_LABEL[s.status]}</span>
                        )}
                        {s.mine && <span className="text-[14px] text-[#8A6E43]">내 글</span>}
                        <MatchBadge match={s.match} />
                      </p>
                      {(styles || keywords) && (
                        <p className="mt-1 text-[15px] leading-6 text-[#5E5A54]">{[styles, keywords].filter(Boolean).join(" / ")}</p>
                      )}
                      </div>
                    </Link>
                  </li>
                );
              })}
            </ul>
            {data.total > data.size && (
              <div className="mt-6 flex items-center gap-4 text-[15px]">
                <button
                  type="button"
                  disabled={page === 0}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  className="underline underline-offset-4 disabled:opacity-40"
                >
                  이전
                </button>
                <span className="text-[#89857E]">
                  {page + 1} / {Math.ceil(data.total / data.size)}
                </span>
                <button
                  type="button"
                  disabled={(page + 1) * data.size >= data.total}
                  onClick={() => setPage((p) => p + 1)}
                  className="underline underline-offset-4 disabled:opacity-40"
                >
                  다음
                </button>
              </div>
            )}
          </>
        )}
      </section>
    </main>
  );
}
