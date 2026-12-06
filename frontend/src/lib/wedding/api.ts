import { request, type ApiResult } from "@/lib/auth/api";
import type { InvitationContent } from "@/lib/invitation/types";

export type Wedding = {
  id: number;
  title: string;
  groomCharacter: string | null;
  brideCharacter: string | null;
  world: string | null;
  ceremonyDate: string | null;
  ceremonyLocation: string | null;
  status: string;
  myRole: string;
  myPermission: string;
};

export type WeddingInput = {
  title: string;
  groomCharacter?: string;
  brideCharacter?: string;
  world?: string;
};

/** 서버에 저장되는 청첩장 본문. 사진은 아직 저장하지 않는다. */
export type SavedContent = Partial<
  Pick<
    InvitationContent,
    "groomName" | "brideName" | "world" | "ceremonyAt" | "place" | "meetingPlace" | "directions" | "message"
  >
>;

export type SavedInvitation = {
  id: number;
  weddingId: number;
  slug: string;
  templateId: string;
  themePreset: string;
  fontChoice: string;
  decorationOn: boolean;
  title: string;
  introduction: string | null;
  content: SavedContent | null;
  visibility: "private" | "link" | "public";
  publishedAt: string | null;
};

export type PublicInvitation = Omit<SavedInvitation, "id" | "weddingId" | "visibility" | "publishedAt">;

export type InvitationInput = {
  templateId: string;
  themePreset: string;
  fontChoice: string;
  decorationOn: boolean;
  title: string;
  introduction: string;
  content: SavedContent;
};

/** 로그인이 필요한 요청. 액세스 토큰이 만료됐으면 한 번 갱신하고 다시 시도한다. */
async function authed<T>(path: string, init?: RequestInit): Promise<ApiResult<T>> {
  let res = await request<T>(path, init);
  if (!res.ok && res.status === 401) {
    const refreshed = await request<unknown>("/api/auth/refresh", { method: "POST" });
    if (!refreshed.ok) return res;
    res = await request<T>(path, init);
  }
  return res;
}

const json = (method: string, body?: unknown): RequestInit => ({
  method,
  body: body === undefined ? undefined : JSON.stringify(body),
});

export const listWeddings = () => authed<Wedding[]>("/api/weddings");
export const createWedding = (input: WeddingInput) => authed<Wedding>("/api/weddings", json("POST", input));
export const deleteWedding = (id: number) => authed<void>(`/api/weddings/${id}`, json("DELETE"));

export const getInvitation = (weddingId: number) => authed<SavedInvitation>(`/api/weddings/${weddingId}/invitation`);
export const saveInvitation = (weddingId: number, input: InvitationInput) =>
  authed<SavedInvitation>(`/api/weddings/${weddingId}/invitation`, json("PUT", input));
export const publishInvitation = (weddingId: number) =>
  authed<SavedInvitation>(`/api/weddings/${weddingId}/invitation/publish`, json("POST", { visibility: "link" }));
export const unpublishInvitation = (weddingId: number) =>
  authed<SavedInvitation>(`/api/weddings/${weddingId}/invitation/unpublish`, json("POST"));

/** 하객용. 로그인이 필요 없다. */
export const getPublicInvitation = (slug: string) =>
  request<PublicInvitation>(`/api/invitations/${encodeURIComponent(slug)}`);
