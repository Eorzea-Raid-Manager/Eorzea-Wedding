import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import { Suspense } from "react";
import SiteHeader from "@/components/home/SiteHeader";
import MyWeddings from "./MyWeddings";

export const metadata: Metadata = { title: `내 청첩장 | ${BRAND.name}` };

export default function MyPage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <MyWeddings />
      </Suspense>
    </>
  );
}
