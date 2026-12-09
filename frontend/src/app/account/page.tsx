import type { Metadata } from "next";
import SiteHeader from "@/components/home/SiteHeader";
import AccountView from "./AccountView";

export const metadata: Metadata = { title: "계정 | EORZEA WEDDING", robots: { index: false, follow: false } };

export default function AccountPage() {
  return (
    <>
      <SiteHeader />
      <AccountView />
    </>
  );
}
