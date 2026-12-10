import { request, type ApiResult } from "@/lib/auth/api";
import { authed, json } from "@/lib/wedding/api";

export const INQUIRY_CATEGORIES: [string, string][] = [
  ["use", "이용 방법"],
  ["bug", "오류·불편"],
  ["account", "계정"],
  ["rights", "권리침해·개인정보"],
  ["other", "기타"],
];

export const INQUIRY_STATUS: Record<string, string> = {
  open: "답변 대기",
  answered: "답변 등록됨",
  done: "처리 완료",
};

export const MAX_BODY = 2000;

export type InquiryMessage = { sender: "user" | "admin"; body: string; createdAt: string };

export type InquiryView = {
  id: number;
  category: string;
  subject: string;
  status: string;
  createdAt: string;
  updatedAt: string;
  canReply: boolean;
  messages: InquiryMessage[];
};

export type InquirySummary = Omit<InquiryView, "canReply" | "messages">;

export type AdminInquiry = {
  id: number;
  userId: number | null;
  email: string;
  category: string;
  subject: string;
  status: string;
  adminNote: string | null;
  createdAt: string;
  updatedAt: string;
  messages: InquiryMessage[];
};

export type InquiryInput = { category: string; email: string; subject: string; body: string };

/** 로그인하지 않아도 보낼 수 있다. 로그인 쿠키가 있으면 서버가 회원 문의로 기록한다. */
export const createInquiry = (input: InquiryInput): Promise<ApiResult<{ id: number; accessToken: string }>> =>
  request("/api/inquiries", json("POST", input));

export const getInquiryByToken = (token: string) =>
  request<InquiryView>(`/api/inquiries/t/${encodeURIComponent(token)}`);
export const replyByToken = (token: string, body: string) =>
  request<InquiryView>(`/api/inquiries/t/${encodeURIComponent(token)}/messages`, json("POST", { body }));

export const listMyInquiries = () => authed<InquirySummary[]>("/api/inquiries/mine");
export const getMyInquiry = (id: number) => authed<InquiryView>(`/api/inquiries/mine/${id}`);
export const replyMine = (id: number, body: string) =>
  authed<InquiryView>(`/api/inquiries/mine/${id}/messages`, json("POST", { body }));

export const adminInquiries = (status: string) =>
  authed<AdminInquiry[]>(`/api/admin/inquiries${status ? `?status=${status}` : ""}`);
export const adminInquiryReply = (id: number, body: string) =>
  authed<void>(`/api/admin/inquiries/${id}/reply`, json("POST", { body }));
export const adminInquiryUpdate = (id: number, status: string, note: string) =>
  authed<void>(`/api/admin/inquiries/${id}`, json("PUT", { status, note }));
