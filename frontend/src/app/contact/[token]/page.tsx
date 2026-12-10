import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import { Suspense } from "react";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import TokenView from "./TokenView";

// 주소 자체가 비밀 값이므로 검색에 잡히지 않게 하고, 다른 사이트로 넘어갈 때 주소를 넘기지 않는다.
export const metadata: Metadata = {
  title: `내 문의 | ${BRAND.name}`,
  robots: { index: false, follow: false },
  referrer: "no-referrer",
};

export default function InquiryTokenPage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <TokenView />
      </Suspense>
      <SiteFooter />
    </>
  );
}
