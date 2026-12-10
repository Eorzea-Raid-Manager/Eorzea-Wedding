"use client";

import { useEffect, useMemo, useState } from "react";
import {
  addChecklistItem,
  addDefaultChecklist,
  deleteChecklistItem,
  listChecklist,
  updateChecklistItem,
  type ChecklistItem,
} from "@/lib/wedding/api";
import { inputClass, linkButton, solidClass } from "./ui";

function today(): string {
  const d = new Date();
  const p = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`;
}

/** 해야 할 일을 기한 순으로, 끝낸 일은 아래로 보낸다. */
function ordered(items: ChecklistItem[]): ChecklistItem[] {
  return [...items].sort((a, b) => {
    if (a.done !== b.done) return a.done ? 1 : -1;
    if (a.dueDate && b.dueDate && a.dueDate !== b.dueDate) return a.dueDate < b.dueDate ? -1 : 1;
    if (!!a.dueDate !== !!b.dueDate) return a.dueDate ? -1 : 1;
    return a.id - b.id;
  });
}

export default function ChecklistTab({ weddingId, canEdit }: { weddingId: number; canEdit: boolean }) {
  const [items, setItems] = useState<ChecklistItem[] | null>(null);
  const [error, setError] = useState("");
  const [title, setTitle] = useState("");
  const [due, setDue] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    let alive = true;
    listChecklist(weddingId).then((res) => {
      if (!alive) return;
      if (res.ok) setItems(res.data);
      else setError(res.status === 404 ? "찾을 수 없는 청첩장입니다." : (res.messages[0] ?? "불러오지 못했습니다."));
    });
    return () => {
      alive = false;
    };
  }, [weddingId]);

  const sorted = useMemo(() => ordered(items ?? []), [items]);
  const doneCount = (items ?? []).filter((i) => i.done).length;
  const now = today();

  function replace(next: ChecklistItem) {
    setItems((list) => (list ?? []).map((x) => (x.id === next.id ? next : x)));
  }

  async function add(e: React.FormEvent) {
    e.preventDefault();
    if (!title.trim()) return;
    setBusy(true);
    setError("");
    const res = await addChecklistItem(weddingId, { title, dueDate: due || null });
    setBusy(false);
    if (!res.ok) return setError(res.messages[0] ?? "추가하지 못했습니다.");
    setItems((list) => [...(list ?? []), res.data]);
    setTitle("");
    setDue("");
  }

  async function loadDefaults() {
    setBusy(true);
    setError("");
    const res = await addDefaultChecklist(weddingId);
    setBusy(false);
    if (res.ok) setItems(res.data);
    else setError(res.messages[0] ?? "불러오지 못했습니다.");
  }

  async function toggle(item: ChecklistItem) {
    const res = await updateChecklistItem(weddingId, item.id, { done: !item.done });
    if (res.ok) replace(res.data);
    else setError(res.messages[0] ?? "바꾸지 못했습니다.");
  }

  async function changeDue(item: ChecklistItem, value: string) {
    const res = await updateChecklistItem(
      weddingId,
      item.id,
      value ? { dueDate: value } : { clearDueDate: true },
    );
    if (res.ok) replace(res.data);
    else setError(res.messages[0] ?? "바꾸지 못했습니다.");
  }

  async function remove(item: ChecklistItem) {
    const res = await deleteChecklistItem(weddingId, item.id);
    if (res.ok) setItems((list) => (list ?? []).filter((x) => x.id !== item.id));
    else setError(res.messages[0] ?? "삭제하지 못했습니다.");
  }

  return (
    <section className="mt-8">
      {error && (
        <p role="alert" className="mb-4 text-[14px] text-[#A33B2F]">
          {error}
        </p>
      )}

      <div className="flex items-baseline justify-between">
        <p className="text-[14px] text-[#292B2F]">
          {items ? `${doneCount} / ${items.length} 완료` : ""}
        </p>
        {canEdit && (
          <button type="button" onClick={loadDefaults} disabled={busy} className={linkButton}>
            기본 항목 불러오기
          </button>
        )}
      </div>

      {!canEdit && (
        <p className="mt-3 text-[13px] text-[#89857E]">읽기 권한이라 할 일을 바꿀 수 없습니다.</p>
      )}

      {canEdit && (
      <form onSubmit={add} className="mt-4 flex flex-wrap gap-2">
        <input
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          maxLength={100}
          placeholder="할 일"
          aria-label="할 일"
          className={`${inputClass} min-w-0 flex-1 basis-48`}
        />
        <input
          type="date"
          value={due}
          onChange={(e) => setDue(e.target.value)}
          aria-label="기한"
          className={inputClass}
        />
        <button type="submit" disabled={busy || !title.trim()} className={solidClass}>
          추가
        </button>
      </form>
      )}

      {items && items.length === 0 && (
        <p className="mt-8 text-[14px] leading-7 text-[#89857E]">
          {canEdit
            ? "아직 적은 할 일이 없습니다. ‘기본 항목 불러오기’로 예식 준비 순서를 한 번에 채울 수 있습니다."
            : "아직 적은 할 일이 없습니다."}
        </p>
      )}

      {sorted.length > 0 && (
        <ul className="mt-6 border-t border-[#E9E5DD]">
          {sorted.map((i) => {
            const late = !i.done && i.dueDate !== null && i.dueDate < now;
            return (
              <li key={i.id} className="flex items-center gap-3 border-b border-[#E9E5DD] py-3">
                <input
                  type="checkbox"
                  checked={i.done}
                  onChange={() => toggle(i)}
                  disabled={!canEdit}
                  aria-label={`${i.title} 완료`}
                  className="h-4 w-4 shrink-0 accent-[#292B2F]"
                />
                <span
                  className={`min-w-0 flex-1 break-words text-[15px] ${
                    i.done ? "text-[#89857E] line-through" : "text-[#292B2F]"
                  }`}
                >
                  {i.title}
                </span>
                <input
                  type="date"
                  value={i.dueDate ?? ""}
                  onChange={(e) => changeDue(i, e.target.value)}
                  disabled={!canEdit}
                  aria-label={`${i.title} 기한`}
                  className={`h-8 border-0 bg-transparent text-[12px] ${late ? "text-[#A33B2F]" : "text-[#89857E]"}`}
                />
                {canEdit && (
                  <button type="button" onClick={() => remove(i)} className={linkButton}>
                    삭제
                  </button>
                )}
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}
