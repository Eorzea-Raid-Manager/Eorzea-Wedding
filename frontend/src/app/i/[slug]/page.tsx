import type { Metadata } from "next";
import { Suspense } from "react";
import { buildMetadata, fetchShareInfo } from "@/lib/invitation/meta";
import PublicInvitationView from "./PublicInvitationView";

// 사진 주소를 절대 주소로 만들 기준. 배포할 때 SITE_URL 에 실제 도메인을 넣는다.
const SITE_URL = process.env.SITE_URL ?? "http://localhost:3000";

export async function generateMetadata({ params }: { params: Promise<{ slug: string }> }): Promise<Metadata> {
  const { slug } = await params;
  const info = await fetchShareInfo(slug);
  return { metadataBase: new URL(SITE_URL), ...buildMetadata(slug, info) };
}

export default function PublicInvitationPage() {
  return (
    <Suspense fallback={null}>
      <PublicInvitationView />
    </Suspense>
  );
}
