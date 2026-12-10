import { shareMeta } from "@/lib/share";
import type { Metadata } from "next";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import ContactForm from "./ContactForm";

export const metadata: Metadata = shareMeta("문의", "이용 문의와 권리침해·개인정보 요청을 남기는 곳");

export default function ContactPage() {
  return (
    <>
      <SiteHeader />
      <ContactForm />
      <SiteFooter />
    </>
  );
}
