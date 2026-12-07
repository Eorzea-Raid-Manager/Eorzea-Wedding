import type { Metadata } from "next";
import { Suspense } from "react";
import SiteHeader from "@/components/home/SiteHeader";
import ResponsesView from "./ResponsesView";

export const metadata: Metadata = { title: "회신 확인 | EORZEA WEDDING" };

export default function ResponsesPage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <ResponsesView />
      </Suspense>
    </>
  );
}
