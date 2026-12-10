"use client";

import { useEffect, useState, type FormEvent } from "react";
import {
  adminCreateNotice,
  adminDeleteNotice,
  adminUpdateNotice,
  kindLabel,
  listNotices,
  getNotice,
  NOTICE_KINDS,
  noticeDate,
  type NoticeSummary,
} from "@/lib/notice/api";
import { btn, field } from "./ui";

const EMPTY = { kind: "notice", title: "", body: "", pinned: false };

export default function NoticesTab() {
  const [list, setList] = useState<NoticeSummary[] | null>(null);
  const [form, setForm] = useState(EMPTY);
  const [editId, setEditId] = useState<number | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [tick, setTick] = useState(0);

  useEffect(() => {
    let alive = true;
    listNotices().then((res) => {
      if (!alive) return;
      if (res.ok) setList(res.data);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, [tick]);

  async function edit(n: NoticeSummary) {
    setError("");
    const res = await getNotice(n.id);
    if (!res.ok) {
      setError(res.messages[0] ?? "불러오지 못했습니다.");
      return;
    }
    setEditId(n.id);
    setForm({ kind: res.data.kind, title: res.data.title, body: res.data.body, pinned: res.data.pinned });
  }

  function reset() {
    setEditId(null);
    setForm(EMPTY);
  }

  async function submit(e: FormEvent) {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    setError("");
    const input = { ...form, title: form.title.trim(), body: form.body.trim() };
    const res = editId === null ? await adminCreateNotice(input) : await adminUpdateNotice(editId, input);
    setBusy(false);
    if (res.ok) {
      reset();
      setTick((n) => n + 1);
    } else setError(res.messages[0] ?? "저장하지 못했습니다.");
  }

  async function remove(n: NoticeSummary) {
    if (busy || !window.confirm(`"${n.title}" 공지를 삭제합니다. 되돌릴 수 없습니다.`)) return;
    setBusy(true);
    setError("");
    const res = await adminDeleteNotice(n.id);
    setBusy(false);
    if (res.ok) {
      if (editId === n.id) reset();
      setTick((x) => x + 1);
    } else setError(res.messages[0] ?? "삭제하지 못했습니다.");
  }

  return (
    <section>
      <form onSubmit={submit}>
        <h2 className="text-[18px] font-semibold text-[#292B2F]">{editId === null ? "새 공지" : "공지 고치기"}</h2>
        <div className="mt-4 flex flex-wrap gap-x-5 gap-y-2 text-[15px]">
          {NOTICE_KINDS.map(([k, label]) => (
            <label key={k} className="flex items-center gap-2">
              <input type="radio" name="kind" checked={form.kind === k} onChange={() => setForm({ ...form, kind: k })} />
              {label}
            </label>
          ))}
        </div>
        <label htmlFor="notice-title" className="mt-4 block text-[14px] font-semibold text-[#292B2F]">
          제목
        </label>
        <input
          id="notice-title"
          value={form.title}
          onChange={(e) => setForm({ ...form, title: e.target.value })}
          maxLength={100}
          required
          className={field}
        />
        <label htmlFor="notice-body" className="mt-4 block text-[14px] font-semibold text-[#292B2F]">
          내용
        </label>
        <textarea
          id="notice-body"
          value={form.body}
          onChange={(e) => setForm({ ...form, body: e.target.value })}
          maxLength={5000}
          rows={8}
          required
          className="mt-2 block w-full border border-[#D8CFC0] bg-transparent p-3 text-[15px] leading-6 outline-none focus:border-[#292B2F]"
        />
        <label className="mt-3 flex items-center gap-2 text-[15px]">
          <input type="checkbox" checked={form.pinned} onChange={(e) => setForm({ ...form, pinned: e.target.checked })} />
          목록 맨 위에 고정
        </label>
        <div className="mt-4 flex gap-5 text-[15px]">
          <button type="submit" disabled={busy || !form.title.trim() || !form.body.trim()} className={btn}>
            {editId === null ? "등록" : "저장"}
          </button>
          {editId !== null && (
            <button type="button" onClick={reset} className={`${btn} text-[#6F6B64]`}>
              취소
            </button>
          )}
        </div>
      </form>
      {error && (
        <p role="alert" className="mt-4 text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}

      <h2 className="mt-12 text-[18px] font-semibold text-[#292B2F]">올린 공지</h2>
      {list && list.length === 0 && <p className="mt-4 text-[15px] text-[#6F6B64]">공지가 없습니다.</p>}
      {list && list.length > 0 && (
        <ul className="mt-4 border-t border-[#E9E5DD]">
          {list.map((n) => (
            <li key={n.id} className="flex flex-wrap items-baseline gap-x-4 gap-y-1 border-b border-[#E9E5DD] py-3 text-[15px]">
              <span className="w-[56px] text-[13px] text-[#8A6E43]">{kindLabel(n.kind)}</span>
              <span className="min-w-0 flex-1 text-[#292B2F]">
                {n.pinned && <span className="mr-2 text-[13px] font-semibold text-[#8A6E43]">고정</span>}
                {n.title}
              </span>
              <span className="text-[13px] tabular-nums text-[#6F6B64]">{noticeDate(n.createdAt)}</span>
              <button type="button" onClick={() => edit(n)} className={btn}>
                고치기
              </button>
              <button type="button" disabled={busy} onClick={() => remove(n)} className={`${btn} text-[#A33B2F]`}>
                삭제
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
