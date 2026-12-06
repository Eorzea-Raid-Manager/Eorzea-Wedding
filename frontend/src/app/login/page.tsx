import type { Metadata } from "next";
import AuthForm from "@/components/auth/AuthForm";
import SiteHeader from "@/components/home/SiteHeader";

export const metadata: Metadata = { title: "로그인 | EORZEA WEDDING" };

export default function LoginPage() {
  return (
    <>
      <SiteHeader />
      <AuthForm mode="login" />
    </>
  );
}
