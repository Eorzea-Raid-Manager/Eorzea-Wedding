import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import MySheets from "./MySheets";
import { Suspense } from "react";

export const metadata: Metadata = { title: `내 언약시트 | ${BRAND.name}`, robots: { index: false, follow: false } };

export default function MySheetsPage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <MySheets />
      </Suspense>
      <SiteFooter />
    </>
  );
}
