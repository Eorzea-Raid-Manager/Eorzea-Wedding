import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import { Suspense } from "react";
import SiteHeader from "@/components/home/SiteHeader";
import MembersView from "./MembersView";

export const metadata: Metadata = { title: `함께하는 사람 | ${BRAND.name}` };

export default function MembersPage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <MembersView />
      </Suspense>
    </>
  );
}
