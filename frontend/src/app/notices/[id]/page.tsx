import { shareMeta } from "@/lib/share";
import type { Metadata } from "next";
import { Suspense } from "react";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import NoticeDetail from "./NoticeDetail";

export const metadata: Metadata = shareMeta("공지사항", "점검, 업데이트, 서비스 공지");

export default function NoticePage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <NoticeDetail />
      </Suspense>
      <SiteFooter />
    </>
  );
}
