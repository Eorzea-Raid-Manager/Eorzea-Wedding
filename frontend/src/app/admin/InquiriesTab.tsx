"use client";

import { useEffect, useState } from "react";
import {
  adminInquiries,
  adminInquiryReply,
  adminInquiryUpdate,
  INQUIRY_CATEGORIES,
  INQUIRY_STATUS,
  type AdminInquiry,
} from "@/lib/inquiry/api";
import { btn, field, formatTime } from "./ui";

const FILTERS: [string, string][] = [
  ["open", "답변 대기"],
  ["answered", "답변 등록됨"],
  ["done", "처리 완료"],
  ["", "전체"],
];

export default function InquiriesTab() {
  const [filter, setFilter] = useState("open");
  const [rows, setRows] = useState<AdminInquiry[] | null>(null);
  const [error, setError] = useState("");
  const [openId, setOpenId] = useState<number | null>(null);
  const [busy, setBusy] = useState(false);
  const [reply, setReply] = useState("");
  const [note, setNote] = useState("");
  const [tick, setTick] = useState(0);

  useEffect(() => {
    let alive = true;
    adminInquiries(filter).then((res) => {
      if (!alive) return;
      if (res.ok) {
        setRows(res.data);
        setError("");
      } else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
    return () => {
      alive = false;
    };
  }, [filter, tick]);

  function select(i: AdminInquiry) {
    setOpenId(openId === i.id ? null : i.id);
    setReply("");
    setNote(i.adminNote ?? "");
  }

  async function send(i: AdminInquiry) {
    if (busy || !reply.trim()) return;
    if (!window.confirm(`${i.email} 로 답변 등록 알림 메일이 갑니다. 답변을 등록할까요?`)) return;
    setBusy(true);
    setError("");
    const res = await adminInquiryReply(i.id, reply.trim());
    setBusy(false);
    if (res.ok) {
      setReply("");
      setTick((n) => n + 1);
    } else setError(res.messages[0] ?? "등록하지 못했습니다.");
  }

  async function setStatus(i: AdminInquiry, status: string) {
    if (busy) return;
    setBusy(true);
    setError("");
    const res = await adminInquiryUpdate(i.id, status, note);
    setBusy(false);
    if (res.ok) setTick((n) => n + 1);
    else setError(res.messages[0] ?? "바꾸지 못했습니다.");
  }

  const category = (key: string) => INQUIRY_CATEGORIES.find(([k]) => k === key)?.[1] ?? key;

  return (
    <section>
      <div className="flex flex-wrap gap-x-5 gap-y-1 text-[14px]">
        {FILTERS.map(([k, label]) => (
          <button
            key={k}
            type="button"
            aria-pressed={filter === k}
            onClick={() => setFilter(k)}
            className={filter === k ? "font-semibold text-[#292B2F] underline underline-offset-4" : "text-[#6F6B64]"}
          >
            {label}
          </button>
        ))}
      </div>
      <p className="mt-3 text-[13px] text-[#6F6B64]">처리 완료 후 1년이 지나면 자동으로 지워집니다. 최근 200건까지 보입니다.</p>
      {error && (
        <p role="alert" className="mt-4 text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}
      {rows && rows.length === 0 && <p className="mt-8 text-[15px] text-[#6F6B64]">문의가 없습니다.</p>}
      {rows && rows.length > 0 && (
        <ul className="mt-6 border-t border-[#E9E5DD]">
          {rows.map((i) => (
            <li key={i.id} className="border-b border-[#E9E5DD] py-4">
              <button type="button" onClick={() => select(i)} className="block w-full text-left">
                <span className="block text-[13px] text-[#6F6B64]">
                  {category(i.category)} · {INQUIRY_STATUS[i.status] ?? i.status} · {formatTime(i.updatedAt)}
                  {i.userId ? " · 회원" : " · 비회원"}
                </span>
                <span className="mt-1 block text-[16px] text-[#292B2F]">{i.subject}</span>
              </button>
              {openId === i.id && (
                <div className="mt-4">
                  <p className="text-[14px] text-[#6F6B64]">
                    답변 받을 곳{" "}
                    <a href={`mailto:${i.email}`} className="underline underline-offset-4">
                      {i.email}
                    </a>
                  </p>
                  <ol className="mt-3 border-t border-[#E9E5DD]">
                    {i.messages.map((m, n) => (
                      <li key={n} className="border-b border-[#E9E5DD] py-3">
                        <p className="text-[13px] text-[#6F6B64]">
                          <span className={m.sender === "admin" ? "font-semibold text-[#8A6E43]" : "text-[#292B2F]"}>
                            {m.sender === "admin" ? "운영자" : "문의자"}
                          </span>
                          <span className="ml-3">{formatTime(m.createdAt)}</span>
                        </p>
                        <p className="mt-1 whitespace-pre-wrap text-[15px] leading-6 text-[#292B2F]">{m.body}</p>
                      </li>
                    ))}
                  </ol>

                  <label htmlFor={`reply-${i.id}`} className="mt-5 block text-[14px] font-semibold text-[#292B2F]">
                    답변
                  </label>
                  <textarea
                    id={`reply-${i.id}`}
                    value={reply}
                    onChange={(e) => setReply(e.target.value)}
                    maxLength={2000}
                    rows={4}
                    className="mt-2 block w-full border border-[#D8CFC0] bg-transparent p-3 text-[15px] leading-6 outline-none focus:border-[#292B2F]"
                  />
                  <button type="button" disabled={busy || !reply.trim()} onClick={() => send(i)} className={`${btn} mt-2 text-[14px]`}>
                    답변 등록
                  </button>

                  <label htmlFor={`note-${i.id}`} className="mt-5 block text-[14px] font-semibold text-[#292B2F]">
                    운영자 메모 (문의자에게 보이지 않음)
                  </label>
                  <input
                    id={`note-${i.id}`}
                    value={note}
                    onChange={(e) => setNote(e.target.value)}
                    maxLength={500}
                    className={field}
                  />
                  <div className="mt-3 flex flex-wrap gap-x-5 gap-y-1 text-[14px]">
                    {i.status !== "done" && (
                      <button type="button" disabled={busy} onClick={() => setStatus(i, "done")} className={btn}>
                        처리 완료로 바꾸기
                      </button>
                    )}
                    {i.status === "done" && (
                      <button type="button" disabled={busy} onClick={() => setStatus(i, "open")} className={btn}>
                        다시 열기
                      </button>
                    )}
                    <button type="button" disabled={busy} onClick={() => setStatus(i, i.status)} className={`${btn} text-[#6F6B64]`}>
                      메모만 저장
                    </button>
                  </div>
                </div>
              )}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
