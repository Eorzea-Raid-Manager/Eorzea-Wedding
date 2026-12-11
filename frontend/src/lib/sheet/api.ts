import type { ApiResult } from "@/lib/auth/api";
import { authed, json } from "@/lib/wedding/api";

export type FieldType = "SINGLE" | "MULTI" | "TEXT";
export type SchemaOption = { value: string; label: string };
export type SchemaField = {
  key: string;
  section: number;
  label: string;
  type: FieldType;
  options: SchemaOption[];
  required: boolean;
  searchable: boolean;
  max: number;
  hint: string;
};
export type SchemaSection = { no: number; title: string; lead: string };
export type Schema = { sections: SchemaSection[]; fields: SchemaField[] };

export type SheetContent = Record<string, string | string[]>;
export type SheetStatus = "open" | "contacting" | "closed";

export type MyApplication = { id: number; status: string; message: string | null; createdAt: string };
export type Reveal = { characterName: string | null; kakaoUrl: string | null };

export type Match = { matched: number; total: number; percent: number; missed: string[]; mustMissed: string[] };

export type Sheet = {
  id: number;
  mine: boolean;
  status: SheetStatus;
  published: boolean;
  hidden: boolean;
  content: SheetContent;
  createdAt: string;
  updatedAt: string;
  /** 글쓴이 본인에게만 온다 */
  characterName: string | null;
  kakaoUrl: string | null;
  adultConfirmed: boolean | null;
  applicationCount: number | null;
  myApplication: MyApplication | null;
  reveal: Reveal | null;
  /** 내 모집글과 견준 조건 일치율. 견줄 것이 없으면 null */
  match: Match | null;
  /** 대표 사진 번호. 주소는 photoUrl() */
  photos: number[];
  /** 사진 번호별로 고른 보여 줄 위치. 없으면 가운데. */
  photoFocus?: Record<string, PhotoFocus>;
  /** 목록에서 순서를 정하는 시각(올린 때 또는 끌어올린 때) */
  listedAt: string;
  /** 글쓴이 본인에게만. 다음에 끌어올릴 수 있는 시각. 지금 올릴 수 있으면 null */
  nextBumpAt: string | null;
};

export type SheetPage = { items: Sheet[]; page: number; size: number; total: number };
export type SheetInput = {
  content: SheetContent;
  characterName: string;
  kakaoUrl: string;
  adultConfirmed: boolean;
};
export type ApplicationView = {
  id: number;
  status: "pending" | "accepted" | "declined";
  message: string | null;
  characterName: string | null;
  createdAt: string;
  /** 지원자의 모집글과 견준 일치율. 지원자가 모집글을 쓰지 않았으면 null */
  match: Match | null;
};
export type BlockView = { id: number; createdAt: string };
export type SavedSearch = { id: number; name: string; query: string; createdAt: string };
export type AppliedView = {
  applicationId: number;
  status: "pending" | "accepted" | "declined";
  message: string | null;
  createdAt: string;
  sheet: Sheet;
};
export type AdminSheetReport = {
  id: number;
  sheetId: number;
  reason: string;
  detail: string | null;
  createdAt: string;
  sheetHidden: boolean;
  content: SheetContent;
  photos: number[];
};

export const STATUS_LABEL: Record<string, string> = {
  open: "모집중",
  contacting: "컨택중",
  closed: "종료",
};

export const APPLICATION_LABEL: Record<string, string> = {
  pending: "답을 기다리는 중",
  accepted: "수락됨",
  declined: "정중히 거절됨",
};

export const REPORT_REASONS: [string, string][] = [
  ["contact", "게임 밖 연락처나 개인정보를 요구함"],
  ["money", "금전을 요구함"],
  ["offline", "현실 만남을 유도함"],
  ["minor", "미성년자로 보임"],
  ["abuse", "욕설, 비방, 부적절한 내용"],
  ["other", "그 밖의 이유"],
];

export const MAX_PHOTOS = 3;

/** 사진을 틀에 맞춰 보여 줄 때의 중심(x, y: 0~100)과 확대(zoom: 100~300) */
export type PhotoFocus = { x: number; y: number; zoom: number };
export type PhotoList = { photos: number[]; focus: Record<string, PhotoFocus> };
export const photoUrl = (sheetId: number, photoId: number) => `/api/sheets/${sheetId}/photos/${photoId}`;

/** 대표 사진 한 장을 올린다. noNameplate 는 "이름표가 보이지 않는 사진" 확인. */
export function uploadSheetPhoto(id: number, file: File, noNameplate: boolean) {
  const form = new FormData();
  form.append("file", file);
  form.append("noNameplate", String(noNameplate));
  return authed<PhotoList>(`/api/sheets/${id}/photos`, { method: "POST", body: form });
}
export const deleteSheetPhoto = (id: number, photoId: number) =>
  authed<PhotoList>(`/api/sheets/${id}/photos/${photoId}`, json("DELETE"));
export const setSheetPhotoFocus = (id: number, photoId: number, focus: PhotoFocus) =>
  authed<PhotoList>(`/api/sheets/${id}/photos/${photoId}/focus`, json("PUT", focus));

export const getSchema = () => authed<Schema>("/api/sheets/schema");
export const listSheets = (query: string) => authed<SheetPage>(`/api/sheets${query ? `?${query}` : ""}`);
export const mySheets = () => authed<Sheet[]>("/api/sheets/mine");
export const appliedSheets = () => authed<AppliedView[]>("/api/sheets/applied");
export const getSheet = (id: number) => authed<Sheet>(`/api/sheets/${id}`);
export const createSheet = (input: SheetInput) => authed<Sheet>("/api/sheets", json("POST", input));
export const updateSheet = (id: number, input: SheetInput) => authed<Sheet>(`/api/sheets/${id}`, json("PUT", input));
export const publishSheet = (id: number) => authed<Sheet>(`/api/sheets/${id}/publish`, json("POST"));
export const unpublishSheet = (id: number) => authed<Sheet>(`/api/sheets/${id}/unpublish`, json("POST"));
export const setSheetStatus = (id: number, status: SheetStatus) =>
  authed<Sheet>(`/api/sheets/${id}/status`, json("PUT", { status }));
export const deleteSheet = (id: number) => authed<void>(`/api/sheets/${id}`, json("DELETE"));
export const applySheet = (id: number, input: { characterName: string; message: string; adultConfirmed: boolean }) =>
  authed<Sheet>(`/api/sheets/${id}/apply`, json("POST", input));
export const withdrawApplication = (id: number) => authed<void>(`/api/sheets/${id}/apply`, json("DELETE"));
export const listApplications = (id: number, sort: "recent" | "match" = "recent") =>
  authed<ApplicationView[]>(`/api/sheets/${id}/applications?sort=${sort}`);
export const bumpSheet = (id: number) => authed<Sheet>(`/api/sheets/${id}/bump`, json("POST"));
export const blockSheetOwner = (id: number) => authed<void>(`/api/sheets/${id}/block`, json("POST"));
export const blockApplicant = (id: number, applicationId: number) =>
  authed<void>(`/api/sheets/${id}/applications/${applicationId}/block`, json("POST"));
export const listBlocks = () => authed<BlockView[]>("/api/sheets/blocks");
export const unblock = (blockId: number) => authed<void>(`/api/sheets/blocks/${blockId}`, json("DELETE"));
export const listSavedSearches = () => authed<SavedSearch[]>("/api/sheets/searches");
export const saveSearch = (name: string, query: string) =>
  authed<SavedSearch>("/api/sheets/searches", json("POST", { name, query }));
export const deleteSavedSearch = (id: number) => authed<void>(`/api/sheets/searches/${id}`, json("DELETE"));
export const acceptApplication = (id: number, applicationId: number) =>
  authed<ApplicationView>(`/api/sheets/${id}/applications/${applicationId}/accept`, json("POST"));
export const declineApplication = (id: number, applicationId: number) =>
  authed<ApplicationView>(`/api/sheets/${id}/applications/${applicationId}/decline`, json("POST"));
export const reportSheet = (id: number, reason: string, detail: string) =>
  authed<void>(`/api/sheets/${id}/report`, json("POST", { reason, detail }));

export type AdminHiddenSheet = { sheetId: number; content: SheetContent; photos: number[] };
export const adminHiddenSheets = () => authed<AdminHiddenSheet[]>("/api/admin/sheets/hidden");
export const adminSheetHidden = (id: number, hidden: boolean) =>
  authed<void>(`/api/admin/sheets/${id}/hidden`, json("PUT", { hidden }));
export const adminSheetReports = () => authed<AdminSheetReport[]>("/api/admin/sheet-reports");
export const adminSheetAction = (reportId: number, action: "hide" | "delete" | "dismiss") =>
  authed<void>(`/api/admin/sheet-reports/${reportId}/action`, json("POST", { action }));

/** 값 하나의 화면용 이름. */
export function labelOf(schema: Schema, key: string, value: string): string {
  const f = schema.fields.find((x) => x.key === key);
  return f?.options.find((o) => o.value === value)?.label ?? value;
}

export type { ApiResult };
