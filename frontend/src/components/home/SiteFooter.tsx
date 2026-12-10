import { BRAND } from "@/lib/brand";
import Link from "next/link";
import LogoMark from "@/components/home/LogoMark";
import { LEGAL } from "@/lib/legal";

export default function SiteFooter() {
  return (
    <footer className="bg-[#292B2F] text-[#D9D5CD]">
      <div className="mx-auto grid max-w-[1200px] gap-10 px-6 py-16 text-[14px] leading-[1.9] md:grid-cols-[1fr_auto]">
        <div>
          <Link href="/" className="flex items-center gap-3 font-display text-[20px] tracking-[0.18em] text-[#FAF9F6]">
            <LogoMark className="h-7 w-auto" />
            <span>{BRAND.name}</span>
          </Link>
          <p className="mt-4 max-w-[560px] text-[#A8A39B]">
            이곳은 개인이 만든 팬 서비스이며, 스퀘어 에닉스와 관계가 없습니다.
            <br />
            FINAL FANTASY is a registered trademark of Square Enix Holdings Co., Ltd.
            <br />
            FINAL FANTASY XIV © SQUARE ENIX CO., LTD. All Rights Reserved.
          </p>
        </div>
        <dl className="grid grid-cols-[72px_1fr] gap-x-4">
          <dt className="text-[#A8A39B]">운영</dt>
          <dd>{LEGAL.operator}</dd>
          <dt className="text-[#A8A39B]">문의</dt>
          <dd>
            <Link href="/contact" className="underline underline-offset-4">
              문의하기
            </Link>
            <span className="mx-2 text-[#A8A39B]">·</span>
            <a href={`mailto:${LEGAL.email}`} className="underline underline-offset-4">
              {LEGAL.email}
            </a>
          </dd>
          <dt className="text-[#A8A39B]">게임 안</dt>
          <dd>{LEGAL.game}</dd>
          <dt className="text-[#A8A39B]">소식</dt>
          <dd>
            <Link href="/notices" className="underline underline-offset-4">
              공지사항
            </Link>
          </dd>
          <dt className="text-[#A8A39B]">약관</dt>
          <dd>
            <Link href="/terms" className="underline underline-offset-4">
              이용약관
            </Link>
            <span className="mx-2 text-[#A8A39B]">·</span>
            <Link href="/privacy" className="underline underline-offset-4">
              개인정보 처리방침
            </Link>
          </dd>
        </dl>
      </div>
    </footer>
  );
}
