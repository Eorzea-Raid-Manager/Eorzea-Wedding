import { request, type ApiResult } from "@/lib/auth/api";
import type {
  GuestbookEntryView,
  GuestbookInput,
  InvitationContent,
  RsvpInput,
} from "@/lib/invitation/types";

export type Wedding = {
  id: number;
  title: string;
  groomCharacter: string | null;
  brideCharacter: string | null;
  world: string | null;
  ceremonyDate: string | null;
  ceremonyLocation: string | null;
  status: string;
  /** 예식 완료 처리한 시각 */
  completedAt: string | null;
  /** 이 시각에 사진이 삭제된다(완료 처리 후 180일). 완료 전이거나 이미 지웠으면 null */
  photosExpireAt: string | null;
  /** 보관 기간이 지나 사진을 지운 시각 */
  photosPurgedAt: string | null;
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
> & {
  /** 업로드 API가 돌려준 주소 (/api/images/{key}) */
  coverImage?: string | null;
  photos?: string[] | null;
  /** 사진 주소 → 보여 줄 중심점(%) */
  focus?: Record<string, { x: number; y: number; zoom?: number }> | null;
};

export type SavedInvitation = {
  id: number;
  weddingId: number;
  slug: string;
  templateId: string;
  themePreset: string;
  fontChoice: string;
  decorationOn: boolean;
  introStyle?: string;
  motionStyle?: string;
  musicTrack?: string;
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
  introStyle: string;
  motionStyle: string;
  musicTrack: string;
  title: string;
  introduction: string;
  content: SavedContent;
};

/** 로그인이 필요한 요청. 액세스 토큰이 만료됐으면 한 번 갱신하고 다시 시도한다. */
export async function authed<T>(path: string, init?: RequestInit): Promise<ApiResult<T>> {
  let res = await request<T>(path, init);
  if (!res.ok && res.status === 401) {
    const refreshed = await request<unknown>("/api/auth/refresh", { method: "POST" });
    if (!refreshed.ok) return res;
    res = await request<T>(path, init);
  }
  return res;
}

export const json = (method: string, body?: unknown): RequestInit => ({
  method,
  body: body === undefined ? undefined : JSON.stringify(body),
});

export const listWeddings = () => authed<Wedding[]>("/api/weddings");
export const createWedding = (input: WeddingInput) => authed<Wedding>("/api/weddings", json("POST", input));
export const completeWedding = (id: number) => authed<Wedding>(`/api/weddings/${id}/complete`, json("POST"));
export const reopenWedding = (id: number) => authed<Wedding>(`/api/weddings/${id}/reopen`, json("POST"));
export const deleteWedding = (id: number) => authed<void>(`/api/weddings/${id}`, json("DELETE"));

export type RsvpItem = {
  id: number;
  guestName: string;
  world: string | null;
  attendanceStatus: "attending" | "declined" | "undecided";
  companionCount: number;
  message: string | null;
  createdAt: string | null;
};

export type RsvpList = {
  summary: { attending: number; attendingHeadcount: number; declined: number; undecided: number };
  items: RsvpItem[];
};

export const listResponses = (weddingId: number) => authed<RsvpList>(`/api/weddings/${weddingId}/responses`);
export const deleteResponse = (weddingId: number, id: number) =>
  authed<void>(`/api/weddings/${weddingId}/responses/${id}`, json("DELETE"));

export type ChecklistItem = { id: number; title: string; dueDate: string | null; done: boolean };

export const listChecklist = (weddingId: number) => authed<ChecklistItem[]>(`/api/weddings/${weddingId}/checklist`);
export const addChecklistItem = (weddingId: number, input: { title: string; dueDate: string | null }) =>
  authed<ChecklistItem>(`/api/weddings/${weddingId}/checklist`, json("POST", input));
export const addDefaultChecklist = (weddingId: number) =>
  authed<ChecklistItem[]>(`/api/weddings/${weddingId}/checklist/defaults`, json("POST"));
export const updateChecklistItem = (
  weddingId: number,
  id: number,
  patch: { title?: string; dueDate?: string; clearDueDate?: boolean; done?: boolean },
) => authed<ChecklistItem>(`/api/weddings/${weddingId}/checklist/${id}`, json("PATCH", patch));
export const deleteChecklistItem = (weddingId: number, id: number) =>
  authed<void>(`/api/weddings/${weddingId}/checklist/${id}`, json("DELETE"));

/** 하객용. 로그인이 필요 없다. */
export const submitResponse = (slug: string, input: RsvpInput) =>
  request<void>(`/api/invitations/${encodeURIComponent(slug)}/responses`, json("POST", input));

export type OwnerGuestbookEntry = {
  id: number;
  authorName: string;
  world: string | null;
  content: string;
  visibility: "visible" | "hidden";
  createdAt: string | null;
  /** 아직 처리되지 않은 신고 건수 */
  reportCount: number;
};

export const listGuestbookForOwner = (weddingId: number) =>
  authed<OwnerGuestbookEntry[]>(`/api/weddings/${weddingId}/guestbook`);
export const setGuestbookVisibility = (weddingId: number, id: number, visibility: "visible" | "hidden") =>
  authed<OwnerGuestbookEntry>(`/api/weddings/${weddingId}/guestbook/${id}`, json("PATCH", { visibility }));
export const deleteGuestbookEntry = (weddingId: number, id: number) =>
  authed<void>(`/api/weddings/${weddingId}/guestbook/${id}`, json("DELETE"));

/** 하객용. 로그인이 필요 없다. */
export const getGuestbook = (slug: string) =>
  request<GuestbookEntryView[]>(`/api/invitations/${encodeURIComponent(slug)}/guestbook`);
/** 하객의 신고. 로그인이 필요 없다. */
export const reportGuestbook = (slug: string, entryId: number, reason: string) =>
  request<void>(`/api/invitations/${encodeURIComponent(slug)}/guestbook/${entryId}/report`, json("POST", { reason }));
export const reportInvitation = (slug: string, reason: string, detail: string) =>
  request<void>(`/api/invitations/${encodeURIComponent(slug)}/report`, json("POST", { reason, detail: detail || undefined }));

export type AdminReport = {
  id: number;
  kind: "guestbook" | "invitation";
  reason: string;
  detail: string | null;
  createdAt: string | null;
  weddingId: number;
  slug: string | null;
  title: string | null;
  visibility: string | null;
  blocked: boolean;
  entry: { id: number; authorName: string; world: string | null; content: string; visibility: string } | null;
};

/** 운영자 전용. 운영자가 아니면 404. */
export const listAdminReports = () => authed<AdminReport[]>("/api/admin/reports");
export type AdminOverview = {
  users: number;
  usersLast7Days: number;
  suspendedUsers: number;
  invitations: number;
  publicInvitations: number;
  blockedInvitations: number;
  openReports: number;
  newReportsLast24h: number;
};
export type AdminUser = {
  id: number;
  email: string;
  nickname: string;
  world: string | null;
  createdAt: string | null;
  emailVerified: boolean;
  google: boolean;
  hasPassword: boolean;
  suspended: boolean;
  suspendedAt: string | null;
  suspendReason: string | null;
  weddingCount: number;
  admin: boolean;
};
export type AdminInvitation = {
  weddingId: number;
  slug: string;
  title: string | null;
  visibility: string;
  blocked: boolean;
  publishedAt: string | null;
  ownerId: number | null;
  ownerNickname: string | null;
  guestbookCount: number;
};
export type AdminLog = {
  id: number;
  adminId: number;
  action: string;
  targetType: string;
  targetId: number | null;
  detail: string | null;
  createdAt: string | null;
};
export type PageOf<T> = { items: T[]; page: number; hasNext: boolean };

export type WeddingDashboard = {
  ceremonyDate: string | null;
  status: string;
  replies: number;
  attending: number;
  declined: number;
  undecided: number;
  checklistTotal: number;
  checklistDone: number;
  guestbook: number;
};
export const getDashboard = (weddingId: number) => authed<WeddingDashboard>(`/api/weddings/${weddingId}/dashboard`);

export const getAdminOverview = () => authed<AdminOverview>("/api/admin/overview");
export const searchAdminUsers = (q: string, page: number) =>
  authed<PageOf<AdminUser>>(`/api/admin/users?q=${encodeURIComponent(q)}&page=${page}`);
export const suspendUser = (userId: number, reason: string) =>
  authed<void>(`/api/admin/users/${userId}/suspend`, json("POST", { reason }));
export const unsuspendUser = (userId: number) => authed<void>(`/api/admin/users/${userId}/unsuspend`, json("POST"));
export const releaseEmailBan = (email: string, reason: string) =>
  authed<void>("/api/admin/email-bans/release", json("POST", { email, reason }));
export const forceDeleteUser = (userId: number, reason: string) =>
  authed<void>(`/api/admin/users/${userId}/delete`, json("POST", { reason }));
export const searchAdminInvitations = (q: string, page: number) =>
  authed<PageOf<AdminInvitation>>(`/api/admin/invitations?q=${encodeURIComponent(q)}&page=${page}`);
export const blockInvitationByAdmin = (weddingId: number, reason: string) =>
  authed<void>(`/api/admin/invitations/${weddingId}/block`, json("POST", { reason }));
export const unblockInvitationByAdmin = (weddingId: number) =>
  authed<void>(`/api/admin/invitations/${weddingId}/unblock`, json("POST"));
export const listAdminActions = () => authed<AdminLog[]>("/api/admin/actions");

export const adminAct = (reportId: number, action: string) =>
  authed<void>(`/api/admin/reports/${reportId}/action`, json("POST", { action }));

export const submitGuestbook = (slug: string, input: GuestbookInput) =>
  request<void>(`/api/invitations/${encodeURIComponent(slug)}/guestbook`, json("POST", input));

export type MemberRole = "owner" | "partner" | "helper";
export type MemberPermission = "read" | "write" | "manage";

export type Member = {
  userId: number;
  nickname: string;
  role: MemberRole;
  permission: MemberPermission;
  me: boolean;
};

export type PendingInvite = {
  id: number;
  role: "partner" | "helper";
  permission: "read" | "write";
  createdAt: string | null;
  expiresAt: string;
};

/** token 은 만들 때 한 번만 받을 수 있다. */
export type InviteCreated = {
  id: number;
  token: string;
  role: "partner" | "helper";
  permission: "read" | "write";
  expiresAt: string;
};

export type InvitePreview = {
  weddingTitle: string;
  inviterNickname: string;
  role: "partner" | "helper";
  permission: "read" | "write";
  alreadyMember: boolean;
  weddingId: number | null;
};

export const listMembers = (weddingId: number) => authed<Member[]>(`/api/weddings/${weddingId}/members`);
export const changeMemberPermission = (weddingId: number, userId: number, permission: "read" | "write") =>
  authed<Member>(`/api/weddings/${weddingId}/members/${userId}`, json("PATCH", { permission }));
export const removeMember = (weddingId: number, userId: number) =>
  authed<void>(`/api/weddings/${weddingId}/members/${userId}`, json("DELETE"));

export const listInvites = (weddingId: number) => authed<PendingInvite[]>(`/api/weddings/${weddingId}/invites`);
export const createInvite = (weddingId: number, role: "partner" | "helper", permission: "read" | "write") =>
  authed<InviteCreated>(`/api/weddings/${weddingId}/invites`, json("POST", { role, permission }));
export const revokeInvite = (weddingId: number, inviteId: number) =>
  authed<void>(`/api/weddings/${weddingId}/invites/${inviteId}`, json("DELETE"));

export const getInvitePreview = (token: string) => authed<InvitePreview>(`/api/invites/${encodeURIComponent(token)}`);
export const acceptInvite = (token: string) =>
  authed<{ weddingId: number; alreadyMember: boolean }>(`/api/invites/${encodeURIComponent(token)}/accept`, json("POST"));

export type UploadedImage = { key: string; url: string };

/** 사진 한 장을 올린다. multipart 라서 Content-Type 은 브라우저가 정하도록 둔다. */
export async function uploadImage(weddingId: number, file: File): Promise<ApiResult<UploadedImage>> {
  const send = () => {
    const form = new FormData();
    form.append("file", file);
    return request<UploadedImage>(`/api/weddings/${weddingId}/images`, { method: "POST", body: form });
  };
  let res = await send();
  if (!res.ok && res.status === 401) {
    const refreshed = await request<unknown>("/api/auth/refresh", { method: "POST" });
    if (!refreshed.ok) return res;
    res = await send();
  }
  return res;
}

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
