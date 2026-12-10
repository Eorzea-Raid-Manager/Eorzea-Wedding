"use client";

import { BRAND } from "@/lib/brand";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { Suspense, useState } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import { displayName } from "@/lib/auth/name";
import LogoMark from "@/components/home/LogoMark";

const NAV: [string, string][] = [
  ["/samples", "샘플"],
  ["/spots", "촬영 장소"],
  ["/sheets", "언약시트"],
  ["/gallery", "갤러리"],
  ["/notices", "공지사항"],
  ["/#how", "이용 방법"],
  ["/#features", "기능"],
];

/** 현재 주소를 읽는 부분만 따로 떼어 Suspense 로 감싼다. (빌드 때 미리 그려 두는 데 필요) */
export default function SiteHeader() {
  return (
    <Suspense fallback={<HeaderBody pathname={null} />}>
      <HeaderWithPath />
    </Suspense>
  );
}

function HeaderWithPath() {
  return <HeaderBody pathname={usePathname()} />;
}

function HeaderBody({ pathname }: { pathname: string | null }) {
  const [open, setOpen] = useState(false);
  const { user, logout } = useAuth();
  // 이용 방법·기능은 홈 화면 안의 위치라서 홈에서만 보인다.
  const links = pathname === "/" ? NAV : NAV.filter(([href]) => !href.startsWith("/#"));
  return (
    <header className="sticky top-0 z-40 border-b border-[#E9E5DD] bg-[#FAF9F6]/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-[1200px] items-center px-6">
        <Link
          href="/"
          aria-label={`${BRAND.name} 처음 화면`}
          className="mr-8 flex shrink-0 items-center gap-3 font-display text-[18px] tracking-[0.14em] text-[#292B2F] sm:text-[19px]"
        >
          <LogoMark className="h-7 w-auto shrink-0 sm:h-8" />
          <span>{BRAND.name}</span>
        </Link>
        <nav className="ml-auto hidden items-center gap-7 lg:flex xl:gap-9" aria-label="주 메뉴">
          {links.map(([href, label]) => (
            <Link key={href} href={href} className="text-[15px] text-[#292B2F] hover:text-[#8A6E43]">
              {label}
            </Link>
          ))}
          {user === null && (
            <Link href="/login" className="text-[15px] text-[#292B2F] hover:text-[#8A6E43]">
              로그인
            </Link>
          )}
          {user && (
            <Link href="/my" className="text-[15px] text-[#292B2F] hover:text-[#8A6E43]">
              내 청첩장
            </Link>
          )}
          {user && (
            <span className="flex items-center gap-3 text-[15px] text-[#292B2F]">
              <Link href="/account" className="hover:text-[#8A6E43]">
                {displayName(user)}
              </Link>
              <button
                type="button"
                onClick={logout}
                className="text-[14px] text-[#6F6B64] underline underline-offset-4 hover:text-[#292B2F]"
              >
                로그아웃
              </button>
            </span>
          )}
          <Link
            href="/preview"
            className="border border-[#292B2F] px-4 py-2 text-[14px] text-[#292B2F] hover:bg-[#292B2F] hover:text-[#FAF9F6]"
          >
            청첩장 만들기
          </Link>
        </nav>
        <button
          type="button"
          className="ml-auto flex h-10 w-10 flex-col items-end justify-center gap-[6px] lg:hidden"
          aria-expanded={open}
          aria-controls="mobile-menu"
          aria-label={open ? "메뉴 닫기" : "메뉴 열기"}
          onClick={() => setOpen((o) => !o)}
        >
          <span className={`block h-px bg-[#292B2F] transition-all ${open ? "w-6 translate-y-[3.5px] rotate-45" : "w-6"}`} />
          <span className={`block h-px bg-[#292B2F] transition-all ${open ? "w-6 -translate-y-[3.5px] -rotate-45" : "w-4"}`} />
        </button>
      </div>
      {open && (
        <nav id="mobile-menu" className="border-t border-[#E9E5DD] px-6 pb-6 lg:hidden" aria-label="모바일 메뉴">
          {links.map(([href, label]) => (
            <Link
              key={href}
              href={href}
              onClick={() => setOpen(false)}
              className="block border-b border-[#E9E5DD] py-4 text-[17px] text-[#292B2F]"
            >
              {label}
            </Link>
          ))}
          {user === null && (
            <Link
              href="/login"
              onClick={() => setOpen(false)}
              className="block border-b border-[#E9E5DD] py-4 text-[17px] text-[#292B2F]"
            >
              로그인
            </Link>
          )}
          {user && (
            <Link
              href="/my"
              onClick={() => setOpen(false)}
              className="block border-b border-[#E9E5DD] py-4 text-[17px] text-[#292B2F]"
            >
              내 청첩장
            </Link>
          )}
          {user && (
            <div className="flex items-center justify-between border-b border-[#E9E5DD] py-4 text-[17px] text-[#292B2F]">
              <Link href="/account" onClick={() => setOpen(false)}>
                {displayName(user)}
              </Link>
              <button
                type="button"
                onClick={() => {
                  setOpen(false);
                  logout();
                }}
                className="text-[15px] text-[#6F6B64] underline underline-offset-4"
              >
                로그아웃
              </button>
            </div>
          )}
          <Link
            href="/preview"
            onClick={() => setOpen(false)}
            className="mt-5 block bg-[#292B2F] py-3 text-center text-[16px] text-[#FAF9F6]"
          >
            청첩장 만들기
          </Link>
        </nav>
      )}
    </header>
  );
}
