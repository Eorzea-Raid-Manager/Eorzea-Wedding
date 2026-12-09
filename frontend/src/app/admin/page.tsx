import type { Metadata } from "next";
import SiteHeader from "@/components/home/SiteHeader";
import AdminView from "./AdminView";

export const metadata: Metadata = { title: "운영 | EORZEA WEDDING", robots: { index: false, follow: false } };

export default function AdminPage() {
  return (
    <>
      <SiteHeader />
      <AdminView />
    </>
  );
}
