"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useState, type ReactNode } from "react";
import { useAuth } from "@/lib/auth/AuthProvider";
import { loginHref } from "@/lib/auth/redirect";
import { getSchema, labelOf, type Match, type Schema, type Sheet, type SheetContent } from "@/lib/sheet/api";

export const wrap = "mx-auto w-full max-w-[880px] px-6 pb-24 pt-14 md:pt-20";

/** 로그인한 사람에게만 보여 준다. */
export function RequireLogin({ children }: { children: ReactNode }) {
  const { user } = useAuth();
  const pathname = usePathname();
  if (user === undefined) return <main className={wrap} />;
  if (user === null) {
    return (
      <main className={wrap}>
        <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">언약시트</h1>
        <p className="mt-4 text-[16px] leading-7 text-[#5E5A54]">
          언약시트는 로그인한 사람만 볼 수 있습니다. 모집글은 익명이고, 캐릭터명과 오픈카톡 링크는 지원을 수락한 사람에게만
          보입니다.
        </p>
        <Link href={loginHref(pathname)} className="mt-6 inline-block text-[16px] underline underline-offset-4">
          로그인
        </Link>
      </main>
    );
  }
  return <>{children}</>;
}

/** 항목 정의를 한 번 받아 둔다. */
export function useSchema(): Schema | null {
  const [schema, setSchema] = useState<Schema | null>(null);
  useEffect(() => {
    let alive = true;
    getSchema().then((res) => {
      if (alive && res.ok) setSchema(res.data);
    });
    return () => {
      alive = false;
    };
  }, []);
  return schema;
}

export const SAFETY =
  "교류는 인게임과 음성 채팅 안에서만 합니다. 게임 밖 연락처나 개인정보, 금전, 현실 만남을 요구하는 글과 사람은 신고해 주세요.";

/** 목록에서 한눈에 보이는 요약: 서버 · 관계 성향 · 음성 채팅. */
export function headline(schema: Schema, content: SheetContent): string {
  const parts: string[] = [];
  for (const key of ["world", "relation", "voice"]) {
    const v = content[key];
    if (typeof v === "string") parts.push(labelOf(schema, key, v));
  }
  return parts.join(" · ") || "모집글";
}

export function listOf(schema: Schema, content: SheetContent, key: string): string {
  const v = content[key];
  if (Array.isArray(v)) return v.map((x) => labelOf(schema, key, x)).join(", ");
  return typeof v === "string" ? labelOf(schema, key, v) : "";
}

/** 모집글 내용을 항목 묶음별로 보여 준다. */
export function SheetFacts({ schema, sheet }: { schema: Schema; sheet: Sheet }) {
  return (
    <div>
      {schema.sections.map((section) => {
        const rows = schema.fields
          .filter((f) => f.section === section.no)
          .map((f) => {
            const v = sheet.content[f.key];
            if (v === undefined || (Array.isArray(v) && v.length === 0)) return null;
            const text =
              f.type === "TEXT" ? String(v) : Array.isArray(v) ? v.map((x) => labelOf(schema, f.key, x)).join(", ") : labelOf(schema, f.key, v);
            return (
              <div key={f.key} className="grid gap-1 border-b border-[#E9E5DD] py-3 md:grid-cols-[180px_1fr] md:gap-6">
                <dt className="text-[14px] text-[#6F6B64]">{f.label}</dt>
                <dd className="whitespace-pre-wrap break-words text-[16px] leading-7 text-[#292B2F]">{text}</dd>
              </div>
            );
          })
          .filter(Boolean);
        if (rows.length === 0) return null;
        return (
          <section key={section.no} className="mt-10">
            <h2 className="font-serif-kr text-[18px] text-[#292B2F]">
              <span className="mr-2 text-[14px] text-[#B99B68]">{String(section.no).padStart(2, "0")}</span>
              {section.title}
            </h2>
            <dl className="mt-3 border-t border-[#292B2F]">{rows}</dl>
          </section>
        );
      })}
    </div>
  );
}

export const btn = "h-11 bg-[#292B2F] px-5 text-[15px] text-[#E9E5DD] disabled:opacity-50";
export const btnLine = "h-11 border border-[#292B2F] px-5 text-[15px] text-[#292B2F] disabled:opacity-50";
export const textInput =
  "block w-full border-0 border-b border-[#D8CFC0] bg-transparent py-2.5 text-[16px] text-[#292B2F] outline-none placeholder:text-[#B5B0A6] focus:border-[#292B2F]";
export const areaInput =
  "block w-full border border-[#D8CFC0] bg-transparent p-3 text-[16px] leading-7 text-[#292B2F] outline-none placeholder:text-[#B5B0A6] focus:border-[#292B2F]";

/** 지원이 수락된 뒤 첫 만남 안내. 모집자와 지원자 양쪽에 보여 준다. */
export function AfterAcceptGuide({ role }: { role: "owner" | "applicant" }) {
  return (
    <div className="mt-3 border-l-2 border-[#B99B68] pl-3 text-[14px] leading-6 text-[#5E5A54]">
      <p className="font-semibold text-[#292B2F]">첫 만남 전에</p>
      <ol className="mt-1 list-decimal pl-4">
        <li>오픈카톡으로 먼저 인사하고, 서로의 캐릭터명이 맞는지 확인하세요.</li>
        <li>첫 만남은 인게임과 음성 채팅으로 하세요. 마음이 맞지 않으면 언제든 멈춰도 됩니다.</li>
        <li>게임 밖 연락처나 개인정보, 금전, 현실 만남을 요구하면 대화를 멈추세요.</li>
        <li>
          {role === "owner"
            ? "불편한 상대는 차단하면 서로의 모집글이 보이지 않습니다."
            : "불편한 모집자는 글에서 이 글쓴이를 차단하거나 신고해 주세요."}
        </li>
        {role === "owner" && <li>마음이 맞으면 아래 예식 만들기로 이 사람과 함께 준비를 시작할 수 있습니다.</li>}
      </ol>
    </div>
  );
}

/** 조건 일치율. 내 모집글과 견준 값이 있을 때만 그린다. */
export function MatchBadge({ match, detail = false }: { match: Match | null; detail?: boolean }) {
  if (!match) return null;
  return (
    <span className="text-[14px] text-[#5E5A54]">
      <span className="font-semibold text-[#8A6E43]">일치 {match.percent}%</span>
      <span className="ml-1 text-[#6F6B64]">
        ({match.matched}/{match.total})
      </span>
      {match.mustMissed.length > 0 && (
        <span className="ml-2 text-[#A33B2F]">꼭 맞아야 하는 조건이 다릅니다: {match.mustMissed.join(", ")}</span>
      )}
      {detail && match.missed.length > 0 && match.mustMissed.length === 0 && (
        <span className="ml-2 text-[#6F6B64]">맞지 않는 조건: {match.missed.join(", ")}</span>
      )}
    </span>
  );
}
