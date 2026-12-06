import type { Metadata } from "next";
import { Suspense } from "react";
import PublicInvitationView from "./PublicInvitationView";

export const metadata: Metadata = { title: "청첩장 | EORZEA WEDDING" };

export default function PublicInvitationPage() {
  return (
    <Suspense fallback={null}>
      <PublicInvitationView />
    </Suspense>
  );
}
