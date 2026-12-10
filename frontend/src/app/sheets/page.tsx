import { shareMeta } from "@/lib/share";
import type { Metadata } from "next";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import SheetsView from "./SheetsView";
import { Suspense } from "react";

export const metadata: Metadata = {
  ...shareMeta("언약시트", "인게임과 음성 채팅으로 예식 파트너와 동료를 찾는 익명 모집글"),
  robots: { index: false, follow: false },
};

export default function SheetsPage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <SheetsView />
      </Suspense>
      <SiteFooter />
    </>
  );
}
