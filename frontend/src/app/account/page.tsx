import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import SiteHeader from "@/components/home/SiteHeader";
import AccountView from "./AccountView";

export const metadata: Metadata = { title: `계정 | ${BRAND.name}`, robots: { index: false, follow: false } };

export default function AccountPage() {
  return (
    <>
      <SiteHeader />
      <AccountView />
    </>
  );
}
