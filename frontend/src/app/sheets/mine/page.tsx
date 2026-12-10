import type { Metadata } from "next";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import MySheets from "./MySheets";

export const metadata: Metadata = { title: "내 언약시트 | EORZEA WEDDING", robots: { index: false, follow: false } };

export default function MySheetsPage() {
  return (
    <>
      <SiteHeader />
      <MySheets />
      <SiteFooter />
    </>
  );
}
