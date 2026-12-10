import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import { Suspense } from "react";
import AuthForm from "@/components/auth/AuthForm";
import SiteHeader from "@/components/home/SiteHeader";

export const metadata: Metadata = { title: `로그인 | ${BRAND.name}` };

export default function LoginPage() {
  return (
    <>
      <SiteHeader />
      <Suspense fallback={null}>
        <AuthForm mode="login" />
      </Suspense>
    </>
  );
}
