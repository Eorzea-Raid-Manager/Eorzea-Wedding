import { shareMeta } from "@/lib/share";
import type { Metadata } from "next";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import SpotsView from "./SpotsView";

export const metadata: Metadata = {
  ...shareMeta("촬영 장소", "예식 스크린샷을 찍기 좋은 에오르제아의 장소 후보 목록"),
};

export default function SpotsPage() {
  return (
    <>
      <SiteHeader />
      <SpotsView />
      <SiteFooter />
    </>
  );
}
