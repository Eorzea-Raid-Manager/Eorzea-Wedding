import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";

const BACKEND_URL = process.env.BACKEND_URL ?? "http://localhost:8080";

/** 링크 미리보기용 최소 정보. 비공개이거나 없는 청첩장이면 null. */
export type ShareInfo = {
  title: string;
  introduction: string | null;
  groomName: string;
  brideName: string;
  ceremonyAt: string | null;
  place: string;
  image: string | null;
};

type PublicBody = {
  title?: string;
  introduction?: string | null;
  content?: {
    groomName?: string;
    brideName?: string;
    ceremonyAt?: string;
    place?: string;
    coverImage?: string | null;
    photos?: string[] | null;
  } | null;
};

const UPLOADED = /^\/api\/images\/[A-Za-z0-9._-]+$/;

/** 업로드한 사진만 대표 이미지로 쓴다. 템플릿 기본 그림(data URI 등)은 미리보기에 적합하지 않다. */
export function pickShareImage(c: PublicBody["content"]): string | null {
  const candidates = [c?.coverImage, ...(c?.photos ?? [])];
  return candidates.find((u): u is string => typeof u === "string" && UPLOADED.test(u)) ?? null;
}

export async function fetchShareInfo(slug: string): Promise<ShareInfo | null> {
  try {
    const res = await fetch(`${BACKEND_URL}/api/invitations/${encodeURIComponent(slug)}`, { cache: "no-store" });
    if (!res.ok) return null;
    const body = (await res.json()) as PublicBody;
    const c = body.content ?? {};
    return {
      title: body.title?.trim() ?? "",
      introduction: body.introduction?.trim() || null,
      groomName: c.groomName?.trim() ?? "",
      brideName: c.brideName?.trim() ?? "",
      ceremonyAt: c.ceremonyAt ?? null,
      place: c.place?.trim() ?? "",
      image: pickShareImage(c),
    };
  } catch {
    return null;
  }
}

function formatWhen(iso: string | null): string {
  if (!iso) return "";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "";
  return new Intl.DateTimeFormat("ko-KR", {
    timeZone: "Asia/Seoul",
    year: "numeric",
    month: "long",
    day: "numeric",
    weekday: "long",
    hour: "numeric",
    minute: "2-digit",
  }).format(d);
}

const FALLBACK_TITLE = `청첩장 | ${BRAND.name}`;

export function buildMetadata(slug: string, info: ShareInfo | null): Metadata {
  // 개인 일정이 들어 있으므로 검색에는 노출하지 않는다. 링크 미리보기 수집기는 이 값을 따르지 않는다.
  const robots = { index: false, follow: false };
  if (!info) return { title: FALLBACK_TITLE, robots };

  const names = [info.groomName, info.brideName].filter(Boolean).join(" · ");
  const title = info.title || (names ? `${names}의 청첩장` : FALLBACK_TITLE);
  const when = formatWhen(info.ceremonyAt);
  const where = [when, info.place].filter(Boolean).join(" ");
  const description = (info.introduction ?? where) || "FFXIV 언약식 청첩장";
  const url = `/i/${encodeURIComponent(slug)}`;
  // 올린 사진이 없으면 서비스 기본 사진을 쓴다.
  const images = info.image ? [{ url: info.image }] : [{ url: BRAND.ogImage, width: 1200, height: 630 }];

  return {
    title,
    description,
    robots,
    openGraph: { type: "website", siteName: BRAND.name, locale: "ko_KR", title, description, url, images },
    twitter: { card: "summary_large_image", title, description, images: images.map((i) => i.url) },
  };
}
