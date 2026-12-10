import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import SiteHeader from "@/components/home/SiteHeader";
import AdminView from "./AdminView";

export const metadata: Metadata = { title: `운영 | ${BRAND.name}`, robots: { index: false, follow: false } };

export default function AdminPage() {
  return (
    <>
      <SiteHeader />
      <AdminView />
    </>
  );
}
