import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import SheetEditor from "../../SheetEditor";
import { Suspense } from "react";

export const metadata: Metadata = { title: `모집글 수정 | ${BRAND.name}`, robots: { index: false, follow: false } };

export default function EditSheetPage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <SheetEditor />
      </Suspense>
      <SiteFooter />
    </>
  );
}
