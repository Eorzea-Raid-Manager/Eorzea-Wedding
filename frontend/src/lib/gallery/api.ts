import { authed, json } from "@/lib/wedding/api";

export type GalleryItem = { id: number; caption: string | null; nickname: string; createdAt: string; mine: boolean };
export type GalleryPage = { items: GalleryItem[]; page: number; size: number; total: number };
export type AdminGalleryReport = {
  id: number;
  postId: number;
  reason: string;
  detail: string | null;
  createdAt: string;
  caption: string | null;
  nickname: string;
  postHidden: boolean;
};

export type AdminHiddenPhoto = { postId: number; caption: string | null; nickname: string };

export const MAX_PER_USER = 30;
export const imageUrl = (id: number) => `/api/gallery/${id}/image`;

export const GALLERY_REPORT_REASONS: [string, string][] = [
  ["privacy", "다른 사람의 이름표나 개인정보가 보임"],
  ["abuse", "욕설, 비방, 부적절한 내용"],
  ["ad", "광고, 홍보"],
  ["other", "그 밖의 이유"],
];

export const listGallery = (page: number) => authed<GalleryPage>(`/api/gallery?page=${page}`);
export function uploadGallery(file: File, caption: string, noNameplate: boolean) {
  const form = new FormData();
  form.append("file", file);
  form.append("caption", caption);
  form.append("noNameplate", String(noNameplate));
  return authed<GalleryItem>("/api/gallery", { method: "POST", body: form });
}
export const deleteGallery = (id: number) => authed<void>(`/api/gallery/${id}`, json("DELETE"));
export const reportGallery = (id: number, reason: string, detail: string) =>
  authed<void>(`/api/gallery/${id}/report`, json("POST", { reason, detail }));

export const adminGalleryReports = () => authed<AdminGalleryReport[]>("/api/admin/gallery-reports");
export const adminHiddenPhotos = () => authed<AdminHiddenPhoto[]>("/api/admin/gallery/hidden");
export const adminPhotoHidden = (postId: number, hidden: boolean) =>
  authed<void>(`/api/admin/gallery/${postId}/hidden`, json("PUT", { hidden }));
export const adminGalleryAction = (reportId: number, action: "hide" | "delete" | "dismiss") =>
  authed<void>(`/api/admin/gallery-reports/${reportId}/action`, json("POST", { action }));
