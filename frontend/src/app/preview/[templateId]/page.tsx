import { notFound } from "next/navigation";
import PreviewClient from "../PreviewClient";
import { TEMPLATES, hasTemplate } from "@/lib/invitation/templates";

export function generateStaticParams() {
  return TEMPLATES.map((t) => ({ templateId: t.id }));
}

export default async function TemplatePreviewPage({
  params,
}: PageProps<"/preview/[templateId]">) {
  const { templateId } = await params;
  if (!hasTemplate(templateId)) notFound();
  return <PreviewClient initialTemplateId={templateId} />;
}
