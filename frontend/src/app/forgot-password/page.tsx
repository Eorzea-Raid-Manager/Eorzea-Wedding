import type { Metadata } from "next";
import SiteHeader from "@/components/home/SiteHeader";
import ForgotPasswordView from "./ForgotPasswordView";

export const metadata: Metadata = { title: "비밀번호 찾기 | EORZEA WEDDING", robots: { index: false, follow: false } };

export default function ForgotPasswordPage() {
  return (
    <>
      <SiteHeader />
      <ForgotPasswordView />
    </>
  );
}
