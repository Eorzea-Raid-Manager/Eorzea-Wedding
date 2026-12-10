import { BRAND } from "@/lib/brand";
import PreviewClient from "./PreviewClient";
import { TEMPLATES } from "@/lib/invitation/templates";

export const metadata = { title: `청첩장 미리보기 | ${BRAND.name}` };

export default function PreviewPage() {
  return <PreviewClient initialTemplateId={TEMPLATES[0].id} />;
}
