"use client";

import Link from "next/link";
import { useState } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import { displayName } from "@/lib/auth/name";
import LogoMark from "@/components/home/LogoMark";

const NAV: [string, string][] = [
  ["/samples", "샘플"],
  ["/spots", "촬영 장소"],
  ["/sheets", "언약시트"],
  ["/gallery", "갤러리"],
  ["/#how", "이용 방법"],
  ["/#features", "기능"],
];

export default function SiteHeader() {
  const [open, setOpen] = useState(false);
  const { user, logout } = useAuth();
  return (
    <header className="sticky top-0 z-40 border-b border-[#E9E5DD] bg-[#FAF9F6]/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-[1200px] items-center px-6">
        <Link
          href="/"
          aria-label="EORZEA WEDDING 처음 화면"
          className="flex items-center gap-3 font-display text-[18px] tracking-[0.14em] text-[#292B2F] sm:text-[22px] sm:tracking-[0.18em]"
        >
          <LogoMark className="h-7 w-auto shrink-0 sm:h-8" />
          <span>EORZEA WEDDING</span>
        </Link>
        <nav className="ml-auto hidden items-center gap-9 md:flex" aria-label="주 메뉴">
          {NAV.map(([href, label]) => (
            <Link key={href} href={href} className="text-[14px] text-[#292B2F] hover:text-[#8A6E43]">
              {label}
            </Link>
          ))}
          {user === null && (
            <Link href="/login" className="text-[14px] text-[#292B2F] hover:text-[#8A6E43]">
              로그인
            </Link>
          )}
          {user && (
            <Link href="/my" className="text-[14px] text-[#292B2F] hover:text-[#8A6E43]">
              내 청첩장
            </Link>
          )}
          {user && (
            <span className="flex items-center gap-3 text-[14px] text-[#292B2F]">
              <Link href="/account" className="hover:text-[#8A6E43]">
                {displayName(user)}
              </Link>
              <button
                type="button"
                onClick={logout}
                className="text-[13px] text-[#89857E] underline underline-offset-4 hover:text-[#292B2F]"
              >
                로그아웃
              </button>
            </span>
          )}
          <Link
            href="/preview"
            className="border border-[#292B2F] px-4 py-2 text-[13px] text-[#292B2F] hover:bg-[#292B2F] hover:text-[#FAF9F6]"
          >
            청첩장 만들기
          </Link>
        </nav>
        <button
          type="button"
          className="ml-auto flex h-10 w-10 flex-col items-end justify-center gap-[6px] md:hidden"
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
        <nav id="mobile-menu" className="border-t border-[#E9E5DD] px-6 pb-6 md:hidden" aria-label="모바일 메뉴">
          {NAV.map(([href, label]) => (
            <Link
              key={href}
              href={href}
              onClick={() => setOpen(false)}
              className="block border-b border-[#E9E5DD] py-4 text-[16px] text-[#292B2F]"
            >
              {label}
            </Link>
          ))}
          {user === null && (
            <Link
              href="/login"
              onClick={() => setOpen(false)}
              className="block border-b border-[#E9E5DD] py-4 text-[16px] text-[#292B2F]"
            >
              로그인
            </Link>
          )}
          {user && (
            <Link
              href="/my"
              onClick={() => setOpen(false)}
              className="block border-b border-[#E9E5DD] py-4 text-[16px] text-[#292B2F]"
            >
              내 청첩장
            </Link>
          )}
          {user && (
            <div className="flex items-center justify-between border-b border-[#E9E5DD] py-4 text-[16px] text-[#292B2F]">
              <Link href="/account" onClick={() => setOpen(false)}>
                {displayName(user)}
              </Link>
              <button
                type="button"
                onClick={() => {
                  setOpen(false);
                  logout();
                }}
                className="text-[14px] text-[#89857E] underline underline-offset-4"
              >
                로그아웃
              </button>
            </div>
          )}
          <Link
            href="/preview"
            onClick={() => setOpen(false)}
            className="mt-5 block bg-[#292B2F] py-3 text-center text-[15px] text-[#FAF9F6]"
          >
            청첩장 만들기
          </Link>
        </nav>
      )}
    </header>
  );
}
