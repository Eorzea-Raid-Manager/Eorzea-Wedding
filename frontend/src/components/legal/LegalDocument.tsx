import type { ReactNode } from "react";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import { LEGAL } from "@/lib/legal";

/** 문단은 문자열, 목록은 문자열 배열. */
export type LegalBlock = string | string[];
export type LegalSection = { title: string; body: LegalBlock[] };

export default function LegalDocument({
  title,
  lead,
  sections,
  children,
}: {
  title: string;
  lead: string;
  sections: LegalSection[];
  children?: ReactNode;
}) {
  return (
    <>
      <SiteHeader />
      <main className="mx-auto w-full max-w-[720px] px-6 pb-24 pt-14 md:pt-20">
        <h1 className="font-serif-kr text-[30px] font-medium leading-tight text-[#292B2F] md:text-[36px]">{title}</h1>
        <p className="mt-4 text-[15px] text-[#89857E]">시행일 {LEGAL.effective}</p>
        <p className="mt-8 text-[16px] leading-[1.9] text-[#4A4741]">{lead}</p>

        <nav aria-label="목차" className="mt-10 border-y border-[#E9E5DD] py-5">
          <ol className="grid gap-x-8 gap-y-1 text-[14px] text-[#5E5A54] md:grid-cols-2">
            {sections.map((s, i) => (
              <li key={s.title}>
                <a href={`#s${i + 1}`} className="hover:text-[#8A6E43]">
                  {i + 1}. {s.title}
                </a>
              </li>
            ))}
          </ol>
        </nav>

        {sections.map((s, i) => (
          <section key={s.title} id={`s${i + 1}`} className="scroll-mt-24 pt-12">
            <h2 className="text-[18px] font-semibold text-[#292B2F]">
              {i + 1}. {s.title}
            </h2>
            <div className="mt-4 space-y-4 text-[16px] leading-[1.9] text-[#4A4741]">
              {s.body.map((block, j) =>
                typeof block === "string" ? (
                  <p key={j}>{block}</p>
                ) : (
                  <ul key={j} className="list-disc space-y-1.5 pl-5 marker:text-[#B99B68]">
                    {block.map((item) => (
                      <li key={item}>{item}</li>
                    ))}
                  </ul>
                ),
              )}
            </div>
          </section>
        ))}
        {children}
      </main>
      <SiteFooter />
    </>
  );
}
