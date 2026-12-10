import { shareMeta } from "@/lib/share";
import SiteHeader from "@/components/home/SiteHeader";
import SamplesClient from "./SamplesClient";

export const metadata = shareMeta("청첩장 샘플", "10가지 템플릿으로 만든 청첩장 샘플을 구경해 보세요.");

export default function SamplesPage() {
  return (
    <>
      <SiteHeader />
      <SamplesClient />
    </>
  );
}
