import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import { Suspense } from "react";
import SiteHeader from "@/components/home/SiteHeader";
import VerifyEmailView from "./VerifyEmailView";

export const metadata: Metadata = { title: `이메일 인증 | ${BRAND.name}`, robots: { index: false, follow: false } };

export default function VerifyEmailPage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <VerifyEmailView />
      </Suspense>
    </>
  );
}
