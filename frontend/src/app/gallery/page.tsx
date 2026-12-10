import { shareMeta } from "@/lib/share";
import type { Metadata } from "next";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import GalleryView from "./GalleryView";

export const metadata: Metadata = {
  ...shareMeta("갤러리", "에오르제아 언약식 스크린샷을 함께 나누는 갤러리"),
  robots: { index: false, follow: false },
};

export default function GalleryPage() {
  return (
    <>
      <SiteHeader />
      <GalleryView />
      <SiteFooter />
    </>
  );
}
