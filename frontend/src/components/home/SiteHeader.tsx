"use client";

import { BRAND } from "@/lib/brand";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { Suspense, useEffect, useRef, useState, type KeyboardEvent } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import { displayName } from "@/lib/auth/name";
import LogoMark from "@/components/home/LogoMark";

/** 둘러보기 묶음. 이용 방법·기능은 홈 화면 안의 위치라서 홈에서만 보인다. */
const BROWSE: [string, string][] = [
  ["/samples", "샘플"],
  ["/spots", "촬영 장소"],
  ["/gallery", "갤러리"],
  ["/notices", "공지사항"],
];
const HOME_ANCHORS: [string, string][] = [
  ["/#how", "이용 방법"],
  ["/#features", "기능"],
];

const linkCls = "text-[15px] text-[#292B2F] hover:text-[#8A6E43]";
const mobileCls = "block border-b border-[#E9E5DD] py-4 text-[17px] text-[#292B2F]";
const itemCls = "block w-full px-4 py-2.5 text-left text-[14px] text-[#292B2F] hover:bg-[#F1EEE7] focus:bg-[#F1EEE7] focus:outline-none";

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

type Entry = { href?: string; label: string; onSelect?: () => void; subtle?: boolean };

/** 눌러서 여는 목록. 바깥을 누르거나 Esc 를 누르면 닫히고, 방향키로 항목을 옮긴다. */
function Dropdown({
  id,
  label,
  active,
  open,
  setOpen,
  entries,
  align = "left",
  truncate,
}: {
  id: string;
  label: string;
  active?: boolean;
  open: boolean;
  setOpen: (next: boolean) => void;
  entries: Entry[];
  align?: "left" | "right";
  truncate?: boolean;
}) {
  const box = useRef<HTMLDivElement>(null);
  const button = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    if (!open) return;
    function outside(e: MouseEvent) {
      if (box.current && !box.current.contains(e.target as Node)) setOpen(false);
    }
    document.addEventListener("mousedown", outside);
    return () => document.removeEventListener("mousedown", outside);
  }, [open, setOpen]);

  function items(): HTMLElement[] {
    return Array.from(box.current?.querySelectorAll<HTMLElement>('[role="menuitem"]') ?? []);
  }

  function onKey(e: KeyboardEvent) {
    if (e.key === "Escape" && open) {
      e.preventDefault();
      setOpen(false);
      button.current?.focus();
      return;
    }
    if (e.key !== "ArrowDown" && e.key !== "ArrowUp") return;
    e.preventDefault();
    if (!open) {
      setOpen(true);
      // 목록이 그려진 다음 첫 항목으로 옮긴다.
      requestAnimationFrame(() => items()[0]?.focus());
      return;
    }
    const list = items();
    const at = list.indexOf(document.activeElement as HTMLElement);
    const next = e.key === "ArrowDown" ? (at + 1) % list.length : (at - 1 + list.length) % list.length;
    list[next]?.focus();
  }

  return (
    <div
      ref={box}
      className="relative"
      onKeyDown={onKey}
      onBlur={(e) => {
        if (open && !e.currentTarget.contains(e.relatedTarget as Node | null)) setOpen(false);
      }}
    >
      <button
        ref={button}
        type="button"
        aria-haspopup="menu"
        aria-expanded={open}
        aria-controls={`${id}-menu`}
        onClick={() => setOpen(!open)}
        className={`flex items-center gap-1.5 text-[15px] ${
          active || open
            ? "text-[#8A6E43] underline decoration-[#B99B68] decoration-2 underline-offset-8"
            : "text-[#292B2F] hover:text-[#8A6E43]"
        }`}
      >
        <span className={truncate ? "max-w-[110px] truncate" : undefined}>{label}</span>
        <span aria-hidden="true" className="text-[9px] leading-none">
          {open ? "▴" : "▾"}
        </span>
      </button>
      {open && (
        <div
          id={`${id}-menu`}
          role="menu"
          aria-label={label}
          className={`absolute top-[calc(100%+18px)] z-50 min-w-[168px] border border-[#D8CFC0] bg-[#FAF9F6] ${
            align === "right" ? "right-0" : "left-0"
          }`}
        >
          {entries.map((e, i) =>
            e.href ? (
              <Link
                key={e.label}
                href={e.href}
                role="menuitem"
                onClick={() => setOpen(false)}
                className={`${itemCls} ${i > 0 && e.subtle ? "border-t border-[#E9E5DD] text-[#6F6B64]" : ""}`}
              >
                {e.label}
              </Link>
            ) : (
              <button
                key={e.label}
                type="button"
                role="menuitem"
                onClick={() => {
                  setOpen(false);
                  e.onSelect?.();
                }}
                className={`${itemCls} ${e.subtle ? "border-t border-[#E9E5DD] text-[#6F6B64]" : ""}`}
              >
                {e.label}
              </button>
            ),
          )}
        </div>
      )}
    </div>
  );
}

function HeaderBody({ pathname }: { pathname: string | null }) {
  const [mobileOpen, setMobileOpen] = useState(false);
  const [menu, setMenu] = useState<"browse" | "account" | null>(null);
  const { user, logout } = useAuth();
  const isHome = pathname === "/";
  const browse: Entry[] = [
    ...BROWSE.map(([href, label]) => ({ href, label })),
    ...(isHome ? HOME_ANCHORS.map(([href, label]) => ({ href, label, subtle: true })) : []),
  ];
  const browseActive = pathname !== null && BROWSE.some(([href]) => pathname === href || pathname.startsWith(`${href}/`));
  const account: Entry[] = [
    { href: "/my", label: "내 청첩장" },
    { href: "/contact/mine", label: "내 문의" },
    { href: "/account", label: "계정 설정" },
    { label: "로그아웃", onSelect: logout, subtle: true },
  ];
  const closeMobile = () => setMobileOpen(false);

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
        <nav className="ml-auto hidden items-center gap-8 whitespace-nowrap lg:flex" aria-label="주 메뉴">
          <Dropdown
            id="browse"
            label="둘러보기"
            active={browseActive}
            open={menu === "browse"}
            setOpen={(o) => setMenu(o ? "browse" : null)}
            entries={browse}
          />
          <Link href="/sheets" className={linkCls}>
            언약시트
          </Link>
          <span aria-hidden="true" className="h-5 w-px bg-[#D8CFC0]" />
          {user === null && (
            <Link href="/login" className={linkCls}>
              로그인
            </Link>
          )}
          {user && (
            <Dropdown
              id="account"
              label={displayName(user)}
              open={menu === "account"}
              setOpen={(o) => setMenu(o ? "account" : null)}
              entries={account}
              align="right"
              truncate
            />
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
          aria-expanded={mobileOpen}
          aria-controls="mobile-menu"
          aria-label={mobileOpen ? "메뉴 닫기" : "메뉴 열기"}
          onClick={() => setMobileOpen((o) => !o)}
        >
          <span className={`block h-px bg-[#292B2F] transition-all ${mobileOpen ? "w-6 translate-y-[3.5px] rotate-45" : "w-6"}`} />
          <span className={`block h-px bg-[#292B2F] transition-all ${mobileOpen ? "w-6 -translate-y-[3.5px] -rotate-45" : "w-4"}`} />
        </button>
      </div>
      {mobileOpen && (
        <nav id="mobile-menu" className="border-t border-[#E9E5DD] px-6 pb-6 lg:hidden" aria-label="모바일 메뉴">
          <p className="pt-4 text-[12px] text-[#6F6B64]">둘러보기</p>
          {browse.map(({ href, label }) => (
            <Link key={href} href={href!} onClick={closeMobile} className={mobileCls}>
              {label}
            </Link>
          ))}
          <p className="pt-5 text-[12px] text-[#6F6B64]">서비스</p>
          <Link href="/sheets" onClick={closeMobile} className={mobileCls}>
            언약시트
          </Link>
          {user === null && (
            <Link href="/login" onClick={closeMobile} className={`${mobileCls} mt-5`}>
              로그인
            </Link>
          )}
          {user && (
            <>
              <p className="pt-5 text-[12px] text-[#6F6B64]">{displayName(user)}</p>
              <Link href="/my" onClick={closeMobile} className={mobileCls}>
                내 청첩장
              </Link>
              <Link href="/contact/mine" onClick={closeMobile} className={mobileCls}>
                내 문의
              </Link>
              <Link href="/account" onClick={closeMobile} className={mobileCls}>
                계정 설정
              </Link>
              <button
                type="button"
                onClick={() => {
                  closeMobile();
                  logout();
                }}
                className={`${mobileCls} w-full text-left text-[#6F6B64]`}
              >
                로그아웃
              </button>
            </>
          )}
          <Link href="/preview" onClick={closeMobile} className="mt-5 block bg-[#292B2F] py-3 text-center text-[16px] text-[#FAF9F6]">
            청첩장 만들기
          </Link>
        </nav>
      )}
    </header>
  );
}
