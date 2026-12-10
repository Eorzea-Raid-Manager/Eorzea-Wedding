import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import { Suspense } from "react";
import MineView from "./MineView";

export const metadata: Metadata = { title: `내 문의 | ${BRAND.name}`, robots: { index: false, follow: false } };

export default function MyInquiriesPage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <MineView />
      </Suspense>
      <SiteFooter />
    </>
  );
}
