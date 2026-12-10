import type { Metadata } from "next";
import { BRAND } from "@/lib/brand";

export const SITE_DESCRIPTION = "FFXIV 언약식 청첩장 제작 서비스 (팬메이드)";

/**
 * 링크 미리보기(카카오톡, 메신저 등)까지 함께 채운 페이지 정보.
 * 페이지에서 openGraph 를 직접 쓰면 layout 의 기본 사진이 사라지므로, 사진까지 여기서 넣는다.
 * 제목은 "<페이지 이름> | 서비스 이름" 형태로 만든다.
 */
export function shareMeta(page: string, description: string = SITE_DESCRIPTION): Metadata {
  const title = `${page} | ${BRAND.name}`;
  return {
    title,
    description,
    openGraph: {
      type: "website",
      siteName: BRAND.name,
      locale: "ko_KR",
      title,
      description,
      images: [{ url: BRAND.ogImage, width: 1200, height: 630, alt: BRAND.name }],
    },
    twitter: { card: "summary_large_image", title, description, images: [BRAND.ogImage] },
  };
}
