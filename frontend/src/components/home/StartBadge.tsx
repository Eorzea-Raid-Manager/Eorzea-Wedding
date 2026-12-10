import { BRAND } from "@/lib/brand";
import Link from "next/link";

/** 오른쪽 아래에 떠 있는 둥근 시작 배지 */
export default function StartBadge() {
  return (
    <Link
      href="/preview"
      aria-label="청첩장 만들기 시작"
      className="fixed bottom-8 right-8 z-30 hidden h-[104px] w-[104px] place-items-center rounded-full border border-[#B99B68] bg-[#FAF9F6] text-[#8A6E43] md:grid"
    >
      <svg viewBox="0 0 100 100" className="badge-spin absolute inset-0 h-full w-full" aria-hidden>
        <defs>
          <path id="badge-circle" d="M50,50 m-38,0 a38,38 0 1,1 76,0 a38,38 0 1,1 -76,0" />
        </defs>
        <text fontSize="9.5" letterSpacing="2.6" fill="currentColor" className="font-display">
          <textPath href="#badge-circle">{`START · ${BRAND.name} · START ·`}</textPath>
        </text>
      </svg>
      <span className="font-serif-kr text-[14px]">시작</span>
    </Link>
  );
}
