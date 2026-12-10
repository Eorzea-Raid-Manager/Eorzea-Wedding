import Image from "next/image";
import Link from "next/link";
import CoverThumb from "@/components/home/CoverThumb";
import HeroSlider from "@/components/home/HeroSlider";
import SiteFooter from "@/components/home/SiteFooter";
import SiteHeader from "@/components/home/SiteHeader";
import StartBadge from "@/components/home/StartBadge";
import { TEMPLATES, getTemplate } from "@/lib/invitation/templates";

const SHOWCASE = ["classic", "photo", "typo-gold", "night"].map(getTemplate);
const PHONE_TEMPLATE = getTemplate("minimal");

const STEPS: [string, string, string][] = [
  ["01", "샘플 고르기", `${TEMPLATES.length}가지 샘플 가운데 두 사람에게 맞는 분위기를 고릅니다.`],
  ["02", "내용과 사진 채우기", "캐릭터명, 서버, 일시와 장소, 초대 문구와 사진만 넣으면 됩니다."],
  ["03", "링크로 초대하기", "완성한 청첩장을 링크와 QR 코드로 하객에게 보냅니다."],
];

const FEATURES: [string, string, boolean][] = [
  ["Invitation", "디지털 청첩장", true],
  ["Preview", "기기별 미리보기", true],
  ["Share", "링크와 QR 코드", true],
  ["RSVP", "참석 회신", true],
  ["Checklist", "예식 준비 체크리스트", true],
  ["Photo spots", "스크린샷 촬영 장소", true],
  ["Gallery", "사진 갤러리", false],
  ["Guestbook", "방명록", true],
];

const btnSolid =
  "inline-block bg-[#8A6E43] px-6 py-3 text-[14px] text-[#FAF9F6] hover:bg-[#735A35]";
const btnLine =
  "inline-block border border-[#8A6E43] px-6 py-3 text-[14px] text-[#8A6E43] hover:bg-[#8A6E43] hover:text-[#FAF9F6]";

export default function Home() {
  return (
    <div className="bg-[#FAF9F6] text-[#292B2F]">
      <SiteHeader />
      <main>
        <HeroSlider />

        {/* Invitation: 큰 이니셜 위에 단어를 겹친 소개 */}
        <section className="mx-auto grid max-w-[1200px] items-center gap-10 px-6 py-24 md:grid-cols-2 md:py-36">
          <div className="relative pb-12 md:pb-16">
            <div className="relative aspect-[5/4] w-[86%] overflow-hidden bg-[#D9D4CA] md:aspect-[4/3]">
              <Image
                src="/images/home/reach.webp"
                alt="신랑이 신부를 향해 손을 뻗는 모습"
                fill
                unoptimized
                sizes="(min-width: 768px) 520px, 80vw"
                className="object-cover object-[35%_40%]"
              />
            </div>
            <div className="absolute bottom-0 right-0 aspect-[4/5] w-[44%] overflow-hidden border-[8px] border-[#FAF9F6] bg-[#D9D4CA] md:w-[40%]">
              <Image
                src="/images/home/bride-look.webp"
                alt="웨딩 드레스를 입은 신부가 아래를 바라보는 모습"
                fill
                unoptimized
                sizes="(min-width: 768px) 220px, 40vw"
                className="object-cover object-[78%_35%]"
              />
            </div>
          </div>
          <div>
            <h2 className="font-display text-[56px] leading-none md:text-[88px]">Invitation</h2>
            <p className="mb-6 mt-8 text-[12px] tracking-[0.3em] text-[#8A6E43]">
              INVITATION OF EORZEA WEDDING
            </p>
            <p className="font-serif-kr text-[17px] leading-[2] md:text-[19px]">
              긴 여정을 함께 걸어온 두 사람이 언약을 맺는 날. EORZEA WEDDING은
              파이널판타지14 언약식을 준비하는 플레이어를 위해 청첩장 만들기부터 하객
              초대까지 한곳에서 돕는 팬메이드 웨딩 서비스입니다.
            </p>
            <div className="mt-10 flex flex-wrap gap-3">
              <Link href="/preview" className={btnLine}>
                청첩장 만들기
              </Link>
              <Link href="/samples" className={btnSolid}>
                샘플 둘러보기
              </Link>
            </div>
          </div>
        </section>

        {/* Samples: 썸네일 격자와 제목이 엇갈리는 배치 */}
        <section className="border-t border-[#E9E5DD] bg-[#F3F0EA]">
          <div className="mx-auto grid max-w-[1200px] gap-14 px-6 py-24 md:grid-cols-[1.2fr_1fr] md:items-center md:py-32">
            <ul className="grid grid-cols-2 gap-x-5 gap-y-10 md:gap-x-8">
              {SHOWCASE.map((t, i) => (
                <li key={t.id} className={i % 2 === 1 ? "md:mt-16" : ""}>
                  <Link href={`/preview/${t.id}`} className="group block">
                    <CoverThumb template={t} />
                    <p className="font-display mt-4 text-[14px] italic text-[#89857E]">
                      Sample {String(TEMPLATES.indexOf(t) + 1).padStart(2, "0")}
                    </p>
                    <p className="mt-1 text-[15px] group-hover:text-[#8A6E43]">
                      {t.name}
                      <span className="ml-2 text-[13px] text-[#89857E]">{t.tags[0]}</span>
                    </p>
                  </Link>
                </li>
              ))}
            </ul>
            <div className="order-first md:order-none">
              <h2 className="font-display text-[64px] leading-none md:text-[112px]">Samples</h2>
              <p className="font-serif-kr mt-8 text-[16px] leading-[2] md:text-[18px]">
                사진 중심, 사진 없는 타이포, 어두운 톤, 계절 분위기까지.
                <br />
                {TEMPLATES.length}가지 샘플에서 고르고, 색과 글꼴만 바꿔도 다른 청첩장이
                됩니다.
              </p>
              <Link href="/samples" className={`${btnLine} mt-10`}>
                샘플 {TEMPLATES.length}종 보기
              </Link>
            </div>
          </div>
        </section>

        {/* How it works: 연한 로즈 바탕, 단계 목록과 휴대폰 화면 */}
        <section id="how" className="scroll-mt-16 bg-[#EFE4E1]">
          <div className="mx-auto grid max-w-[1200px] gap-16 px-6 py-24 md:grid-cols-[1fr_auto] md:items-center md:py-32">
            <div>
              <p className="font-display text-[22px] italic text-[#8A6E43] md:text-[28px]">How it works</p>
              <h2 className="font-display mt-1 text-[52px] leading-[0.95] md:text-[96px]">
                Three Steps
              </h2>
              <ol className="mt-12 max-w-[520px]">
                {STEPS.map(([n, title, text]) => (
                  <li key={n} className="grid grid-cols-[56px_1fr] border-t border-[#292B2F]/15 py-6">
                    <span className="font-display text-[28px] leading-none text-[#8A6E43]">{n}</span>
                    <div>
                      <p className="text-[17px] font-semibold">{title}</p>
                      <p className="mt-2 text-[15px] leading-[1.8] text-[#5E5A54]">{text}</p>
                    </div>
                  </li>
                ))}
              </ol>
              <Link href="/preview" className={`${btnSolid} mt-8`}>
                지금 만들어 보기
              </Link>
            </div>

            <div className="mx-auto w-[260px] rounded-[30px] border border-[#292B2F] bg-[#292B2F] p-[10px] md:w-[300px]">
              <div className="overflow-hidden rounded-[22px] bg-[#FAF9F6]">
                <CoverThumb template={PHONE_TEMPLATE} ratio="9 / 19" />
              </div>
            </div>
          </div>
        </section>

        {/* Features: 큰 글자 목록, 준비 상태를 그대로 표시 */}
        <section id="features" className="scroll-mt-16">
          <div className="mx-auto grid max-w-[1200px] gap-12 px-6 py-24 md:grid-cols-[1fr_1.4fr] md:py-32">
            <div>
              <h2 className="font-display text-[64px] leading-none md:text-[112px]">Features</h2>
              <p className="font-serif-kr mt-8 text-[16px] leading-[2] md:text-[18px]">
                청첩장에서 시작해 하객 회신, 좌석, 사진과 방명록까지 언약식 준비를 한곳에
                모읍니다.
              </p>
            </div>
            <ul className="border-b border-[#E9E5DD]">
              {FEATURES.map(([en, ko, ready]) => (
                <li
                  key={en}
                  className="flex items-baseline gap-5 border-t border-[#E9E5DD] py-5 md:py-6"
                >
                  <span className="font-display w-[92px] shrink-0 text-[15px] italic text-[#89857E] md:w-[120px] md:text-[17px]">
                    {en}
                  </span>
                  <span className={`text-[18px] md:text-[24px] ${ready ? "" : "text-[#89857E]"}`}>
                    {ko}
                  </span>
                  <span
                    className={`ml-auto shrink-0 text-[12px] ${ready ? "text-[#8A6E43]" : "text-[#A8A39B]"}`}
                  >
                    {ready ? "사용 가능" : "준비 중"}
                  </span>
                </li>
              ))}
            </ul>
          </div>
        </section>

        {/* Moments: 반지 두 장과 축하 사진 */}
        <section className="bg-[#292B2F] text-[#FAF9F6]">
          <div className="mx-auto max-w-[1200px] px-6 py-24 md:py-32">
            <div className="grid gap-6 md:grid-cols-[1fr_1.3fr] md:items-end">
              <h2 className="font-display text-[64px] leading-none md:text-[112px]">Moments</h2>
              <p className="font-serif-kr text-[16px] leading-[2] text-[#E9E5DD] md:max-w-[26em] md:text-[18px]">
                서로에게 반지를 건네고, 친구들의 축하를 받는 순간까지. 두 사람이 남긴 스크린샷이
                청첩장의 첫 장면이 됩니다.
              </p>
            </div>
            <div className="mt-14 grid grid-cols-2 gap-x-4 gap-y-10 md:mt-20 md:grid-cols-[1fr_1.6fr_1fr] md:gap-x-8">
              <div className="relative aspect-[3/4] overflow-hidden bg-[#3A3C41]">
                <Image
                  src="/images/home/groom-ring.webp"
                  alt="반지를 낀 손을 내미는 신랑"
                  fill
                  unoptimized
                  sizes="(min-width: 768px) 25vw, 50vw"
                  className="object-cover object-[32%_30%]"
                />
              </div>
              <div className="relative order-last col-span-2 aspect-[16/10] overflow-hidden bg-[#3A3C41] md:order-none md:col-span-1 md:mt-16">
                <Image
                  src="/images/home/celebration.webp"
                  alt="꽃잎이 흩날리는 가운데 친구들과 함께 언약식을 마친 두 사람"
                  fill
                  unoptimized
                  sizes="(min-width: 768px) 50vw, 100vw"
                  className="object-cover"
                />
              </div>
              <div className="relative aspect-[3/4] overflow-hidden bg-[#3A3C41]">
                <Image
                  src="/images/home/bride-ring.webp"
                  alt="반지를 낀 손을 내미는 신부"
                  fill
                  unoptimized
                  sizes="(min-width: 768px) 25vw, 50vw"
                  className="object-cover object-[72%_35%]"
                />
              </div>
            </div>
          </div>
        </section>

        {/* 마무리 띠 */}
        <section className="relative overflow-hidden bg-[#292B2F]">
          <Image
            src="/images/home/altar.webp"
            alt=""
            fill
            unoptimized
            sizes="100vw"
            className="object-cover object-[50%_55%]"
          />
          <div
            aria-hidden
            className="absolute inset-0"
            style={{
              background:
                "linear-gradient(to bottom, rgba(24,25,28,0.3) 0%, rgba(24,25,28,0.55) 50%, rgba(24,25,28,0.85) 100%)",
            }}
          />
          <div className="relative mx-auto flex min-h-[520px] max-w-[1200px] flex-col items-center justify-end px-6 pb-20 text-center text-[#FAF9F6] md:min-h-[640px] md:pb-28">
            <p className="font-serif-kr text-[24px] leading-[1.6] md:text-[40px]">
              두 사람의 언약을,
              <br />한 장의 초대장으로.
            </p>
            <Link
              href="/preview"
              className="mt-10 inline-block bg-[#FAF9F6] px-7 py-3 text-[14px] text-[#292B2F] hover:bg-[#E9E5DD]"
            >
              청첩장 만들기
            </Link>
          </div>
        </section>
      </main>

      <SiteFooter />

      <StartBadge />
    </div>
  );
}
