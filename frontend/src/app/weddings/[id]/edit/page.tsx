import type { Metadata } from "next";
import { Suspense } from "react";
import EditorLoader from "./EditorLoader";

export const metadata: Metadata = { title: "청첩장 편집 | EORZEA WEDDING" };

export default function EditWeddingPage() {
  return (
    <Suspense fallback={null}>
      <EditorLoader />
    </Suspense>
  );
}
