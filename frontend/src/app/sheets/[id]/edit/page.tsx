import type { Metadata } from "next";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import SheetEditor from "../../SheetEditor";

export const metadata: Metadata = { title: "모집글 수정 | EORZEA WEDDING", robots: { index: false, follow: false } };

export default function EditSheetPage() {
  return (
    <>
      <SiteHeader />
      <SheetEditor />
      <SiteFooter />
    </>
  );
}
