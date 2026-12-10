"use client";

import { useMemo, useState } from "react";
import { SPOTS } from "@/lib/spots/data";

const EXPANSIONS = ["전체", "신생", "창천", "홍련", "칠흑", "효월", "황금"];
const KINDS = ["전체", ...Array.from(new Set(SPOTS.map((s) => s.kind)))];

const chip = (on: boolean) =>
  `border px-3 py-1.5 text-[14px] ${
    on ? "border-[#292B2F] bg-[#292B2F] text-[#E9E5DD]" : "border-[#E9E5DD] text-[#292B2F] hover:border-[#B99B68]"
  }`;

/** 스크린샷 촬영 장소 후보. 게임 안에서 직접 확인하기 전의 정보이므로 좌표와 이름을 한 번 더 확인하도록 안내한다. */
export default function SpotsView() {
  const [expansion, setExpansion] = useState("전체");
  const [kind, setKind] = useState("전체");
  const [q, setQ] = useState("");
  const [onlyCoords, setOnlyCoords] = useState(false);

  const list = useMemo(() => {
    const key = q.trim().toLowerCase();
    return SPOTS.filter(
      (s) =>
        (expansion === "전체" || s.expansion === expansion) &&
        (kind === "전체" || s.kind === kind) &&
        (!onlyCoords || s.coords.startsWith("(")) &&
        (key === "" || `${s.name} ${s.nameEn} ${s.region} ${s.mood}`.toLowerCase().includes(key)),
    );
  }, [expansion, kind, q, onlyCoords]);

  return (
    <main className="mx-auto w-full max-w-[880px] px-6 pb-24 pt-14 md:pt-20">
      <h1 className="font-serif-kr text-[28px] leading-tight text-[#292B2F] md:text-[32px]">촬영 장소</h1>
      <p className="mt-3 text-[15px] leading-7 text-[#6F6B64]">
        예식 스크린샷을 찍기 좋은 에오르제아의 장소 후보입니다. 공개 자료를 모아 한국 서비스 지명으로 맞췄지만 게임에서 직접
        확인한 정보가 아니므로, 좌표는 가서 한 번 더 확인해 주세요. 좌표 옆에 &lsquo;2014년 글 기준&rsquo;이라고 적힌 곳은
        오래된 자료입니다.
      </p>

      <div className="mt-8 space-y-4">
        <div className="flex flex-wrap gap-2" role="group" aria-label="확장팩">
          {EXPANSIONS.map((e) => (
            <button key={e} type="button" className={chip(expansion === e)} onClick={() => setExpansion(e)}>
              {e}
            </button>
          ))}
        </div>
        <div className="flex flex-wrap gap-2" role="group" aria-label="유형">
          {KINDS.map((k) => (
            <button key={k} type="button" className={chip(kind === k)} onClick={() => setKind(k)}>
              {k}
            </button>
          ))}
        </div>
        <div className="flex flex-wrap items-center gap-4">
          <input
            value={q}
            onChange={(e) => setQ(e.target.value)}
            placeholder="장소, 지역, 분위기 검색"
            aria-label="장소 검색"
            className="h-10 w-full max-w-[320px] border border-[#E9E5DD] bg-transparent px-3 text-[15px] text-[#292B2F] outline-none focus:border-[#B99B68]"
          />
          <label className="flex items-center gap-2 text-[14px] text-[#292B2F]">
            <input type="checkbox" checked={onlyCoords} onChange={(e) => setOnlyCoords(e.target.checked)} />
            좌표가 있는 곳만
          </label>
          <span className="text-[14px] text-[#6F6B64]">{list.length}곳</span>
        </div>
      </div>

      <ul className="mt-8 border-t border-[#E9E5DD]">
        {list.map((s) => (
          <li key={s.id} className="border-b border-[#E9E5DD] py-6">
            <p className="text-[14px] text-[#6F6B64]">
              {s.expansion} · {s.region} · {s.kind}
            </p>
            <h2 className="mt-1 text-[18px] font-semibold text-[#292B2F]">
              {s.name}
              <span className="ml-2 text-[14px] font-normal text-[#6F6B64]">{s.nameEn}</span>
            </h2>
            <p className="mt-2 text-[15px] leading-7 text-[#292B2F]">{s.mood}</p>
            <p className="mt-1 text-[15px] leading-7 text-[#292B2F]">
              <span className="text-[#8A6E43]">촬영 팁</span> {s.tip}
            </p>
            <p className="mt-2 text-[14px] leading-6 text-[#6F6B64]">
              좌표 {s.coords} · {s.status} · 근거: {s.source}
            </p>
          </li>
        ))}
        {list.length === 0 && <li className="py-10 text-[15px] text-[#6F6B64]">조건에 맞는 장소가 없습니다.</li>}
      </ul>
    </main>
  );
}
