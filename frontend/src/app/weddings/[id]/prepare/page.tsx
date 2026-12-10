import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import { Suspense } from "react";
import SiteHeader from "@/components/home/SiteHeader";
import PrepareView from "./PrepareView";

export const metadata: Metadata = { title: `예식 준비 | ${BRAND.name}` };

export default function PreparePage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <PrepareView />
      </Suspense>
    </>
  );
}
