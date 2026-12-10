import { request } from "@/lib/auth/api";
import { authed, json } from "@/lib/wedding/api";

export const NOTICE_KINDS: [string, string][] = [
  ["notice", "공지"],
  ["update", "업데이트"],
  ["maintenance", "점검"],
];

export const kindLabel = (kind: string) => NOTICE_KINDS.find(([k]) => k === kind)?.[1] ?? kind;

export type NoticeSummary = { id: number; kind: string; title: string; pinned: boolean; createdAt: string };
export type Notice = NoticeSummary & { body: string; updatedAt: string };
export type NoticeInput = { kind: string; title: string; body: string; pinned: boolean };

export const listNotices = () => request<NoticeSummary[]>("/api/notices");
export const getNotice = (id: number) => request<Notice>(`/api/notices/${id}`);

export const adminCreateNotice = (input: NoticeInput) => authed<Notice>("/api/admin/notices", json("POST", input));
export const adminUpdateNotice = (id: number, input: NoticeInput) =>
  authed<Notice>(`/api/admin/notices/${id}`, json("PUT", input));
export const adminDeleteNotice = (id: number) => authed<void>(`/api/admin/notices/${id}`, json("DELETE"));

export function noticeDate(iso: string): string {
  const d = new Date(iso);
  const p = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}.${p(d.getMonth() + 1)}.${p(d.getDate())}`;
}
