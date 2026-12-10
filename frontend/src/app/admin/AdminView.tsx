"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import { loginHref } from "@/lib/auth/redirect";
import { getAdminOverview, type AdminOverview } from "@/lib/wedding/api";
import InquiriesTab from "./InquiriesTab";
import NoticesTab from "./NoticesTab";
import InvitationsTab from "./InvitationsTab";
import LogTab from "./LogTab";
import ReportsTab from "./ReportsTab";
import GalleryReportsTab from "./GalleryReportsTab";
import SheetReportsTab from "./SheetReportsTab";
import UsersTab from "./UsersTab";

type Tab = "overview" | "notices" | "inquiries" | "reports" | "sheets" | "gallery" | "users" | "invitations" | "log";

const wrap = "mx-auto w-full max-w-[720px] px-6 pb-24 pt-16 md:pt-24";

function Stat({ label, value, warn }: { label: string; value: number; warn?: boolean }) {
  return (
    <div className="border-t border-[#E9E5DD] py-4">
      <p className="text-[14px] text-[#6F6B64]">{label}</p>
      <p className={`mt-1 text-[28px] font-semibold tabular-nums ${warn && value > 0 ? "text-[#A33B2F]" : "text-[#292B2F]"}`}>
        {value}
      </p>
    </div>
  );
}

/** 운영자 전용. 운영자가 아니면 이 화면이 있는지도 알리지 않는다. */
export default function AdminView() {
  const { user } = useAuth();
  const [tab, setTab] = useState<Tab>("overview");
  const [overview, setOverview] = useState<AdminOverview | null>(null);
  const [denied, setDenied] = useState(false);
  const [error, setError] = useState("");

  const loadOverview = useCallback(() => {
    getAdminOverview().then((res) => {
      if (res.ok) setOverview(res.data);
      else if (res.status === 404 || res.status === 403) setDenied(true);
      else setError(res.messages[0] ?? "불러오지 못했습니다.");
    });
  }, []);

  useEffect(() => {
    if (user) loadOverview();
  }, [user, loadOverview]);

  if (user === undefined) return <main className={wrap} />;

  if (user === null) {
    return (
      <main className={wrap}>
        <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">운영</h1>
        <p className="mt-3 text-[16px] text-[#6F6B64]">로그인이 필요합니다.</p>
        <Link href={loginHref("/admin")} className="mt-6 inline-block text-[16px] underline underline-offset-4">
          로그인
        </Link>
      </main>
    );
  }

  if (denied) {
    return (
      <main className={wrap}>
        <p className="text-[16px] text-[#6F6B64]">찾을 수 없는 페이지입니다.</p>
      </main>
    );
  }

  const tabs: { id: Tab; label: string }[] = [
    { id: "overview", label: "현황" },
    { id: "notices", label: "공지" },
    { id: "inquiries", label: "문의" },
    { id: "reports", label: overview && overview.openReports > 0 ? `신고 ${overview.openReports}` : "신고" },
    { id: "sheets", label: "언약시트 신고" },
    { id: "gallery", label: "갤러리 신고" },
    { id: "users", label: "회원" },
    { id: "invitations", label: "청첩장" },
    { id: "log", label: "기록" },
  ];

  return (
    <main className={wrap}>
      <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">운영</h1>

      <nav aria-label="운영 메뉴" className="mt-6 flex flex-wrap gap-x-6 gap-y-2 border-b border-[#E9E5DD] pb-3 text-[15px]">
        {tabs.map((t) => (
          <button
            key={t.id}
            type="button"
            aria-current={tab === t.id ? "page" : undefined}
            onClick={() => setTab(t.id)}
            className={
              tab === t.id
                ? "font-semibold text-[#292B2F] underline decoration-[#B99B68] decoration-2 underline-offset-8"
                : "text-[#6F6B64]"
            }
          >
            {t.label}
          </button>
        ))}
      </nav>

      {error && (
        <p role="alert" className="mt-6 text-[15px] text-[#A33B2F]">
          {error}
        </p>
      )}

      <div className="mt-8">
        {tab === "overview" && overview && (
          <div className="grid grid-cols-2 gap-x-8 md:grid-cols-3">
            <Stat label="회원" value={overview.users} />
            <Stat label="최근 7일 가입" value={overview.usersLast7Days} />
            <Stat label="정지된 회원" value={overview.suspendedUsers} />
            <Stat label="청첩장" value={overview.invitations} />
            <Stat label="공개 중인 청첩장" value={overview.publicInvitations} />
            <Stat label="차단된 청첩장" value={overview.blockedInvitations} />
            <Stat label="처리 전 신고" value={overview.openReports} warn />
            <Stat label="최근 24시간 새 신고" value={overview.newReportsLast24h} />
          </div>
        )}
        {tab === "notices" && <NoticesTab />}
        {tab === "inquiries" && <InquiriesTab />}
        {tab === "reports" && <ReportsTab onChanged={loadOverview} />}
        {tab === "sheets" && <SheetReportsTab onChanged={loadOverview} />}
        {tab === "gallery" && <GalleryReportsTab />}
        {tab === "users" && <UsersTab onChanged={loadOverview} />}
        {tab === "invitations" && <InvitationsTab onChanged={loadOverview} />}
        {tab === "log" && <LogTab />}
      </div>
    </main>
  );
}
