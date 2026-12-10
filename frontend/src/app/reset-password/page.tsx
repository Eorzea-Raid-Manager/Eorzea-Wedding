import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import { Suspense } from "react";
import SiteHeader from "@/components/home/SiteHeader";
import ResetPasswordView from "./ResetPasswordView";

export const metadata: Metadata = { title: `비밀번호 재설정 | ${BRAND.name}`, robots: { index: false, follow: false } };

export default function ResetPasswordPage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <ResetPasswordView />
      </Suspense>
    </>
  );
}
