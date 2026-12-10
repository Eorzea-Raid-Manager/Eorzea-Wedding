import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import { Suspense } from "react";
import SiteHeader from "@/components/home/SiteHeader";
import InviteView from "./InviteView";

// 초대 링크가 검색이나 미리보기로 퍼지지 않게 한다.
export const metadata: Metadata = { title: `초대 | ${BRAND.name}`, robots: { index: false, follow: false } };

export default function InvitePage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <InviteView />
      </Suspense>
    </>
  );
}
