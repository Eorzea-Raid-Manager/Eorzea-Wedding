import type { Metadata } from "next";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import SheetDetail from "./SheetDetail";

export const metadata: Metadata = { title: "언약시트 | EORZEA WEDDING", robots: { index: false, follow: false } };

export default function SheetPage() {
  return (
    <>
      <SiteHeader />
      <SheetDetail />
      <SiteFooter />
    </>
  );
}
