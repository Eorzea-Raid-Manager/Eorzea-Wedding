import { shareMeta } from "@/lib/share";
import type { Metadata } from "next";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import NoticeList from "./NoticeList";

export const metadata: Metadata = shareMeta("공지사항", "점검, 업데이트, 서비스 공지");

export default function NoticesPage() {
  return (
    <>
      <SiteHeader />
      <NoticeList />
      <SiteFooter />
    </>
  );
}
