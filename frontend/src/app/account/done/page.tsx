import { BRAND } from "@/lib/brand";
import type { Metadata } from "next";
import Link from "next/link";
import SiteHeader from "@/components/home/SiteHeader";

export const metadata: Metadata = { title: `탈퇴 완료 | ${BRAND.name}`, robots: { index: false, follow: false } };

export default function WithdrawnPage() {
  return (
    <>
      <SiteHeader />
      <main className="mx-auto w-full max-w-[560px] px-6 pb-24 pt-16 md:pt-24">
        <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">탈퇴가 끝났습니다</h1>
        <p className="mt-4 text-[16px] leading-7 text-[#5E5A54]">
          계정과 만든 청첩장, 사진을 모두 삭제했습니다. 그동안 이용해 주셔서 감사합니다.
        </p>
        <Link href="/" className="mt-8 inline-block text-[16px] underline underline-offset-4">
          처음 화면으로
        </Link>
      </main>
    </>
  );
}
