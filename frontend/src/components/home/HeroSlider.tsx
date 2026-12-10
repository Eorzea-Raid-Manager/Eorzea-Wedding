"use client";

import Image from "next/image";
import Link from "next/link";
import { useEffect, useState } from "react";

interface Slide {
  photo: string;
  /** 모바일처럼 좁게 잘릴 때 사진에서 남길 위치 */
  position: string;
  alt: string;
  title: string;
  text: string;
  href: string;
  sample: string;
}

const SLIDES: Slide[] = [
  {
    photo: "/images/home/aisle-front.webp",
    position: "50% 60%",
    alt: "하얀 예복을 입은 두 사람이 꽃으로 꾸민 언약식장 길 위에 서 있다",
    title: "The Covenant",
    text: "에오르제아에서 맺는 두 사람의 언약, 그 초대장을 만듭니다.",
    href: "/preview/classic",
    sample: "클래식",
  },
  {
    photo: "/images/home/hall.webp",
    position: "50% 50%",
    alt: "꽃 아치와 하객이 늘어선 언약식장 중앙 길을 두 사람이 걸어 들어온다",
    title: "Midnight Vows",
    text: "하객이 지켜보는 길 위에서, 어두운 톤의 청첩장으로 시작하세요.",
    href: "/preview/night",
    sample: "나이트",
  },
  {
    photo: "/images/home/aisle-above.webp",
    position: "50% 45%",
    alt: "붉은 카펫이 깔린 길을 위에서 내려다본 모습, 두 사람이 나란히 걷는다",
    title: "Spring Letter",
    text: "샘플을 고르고 글과 사진만 바꾸면 완성됩니다.",
    href: "/preview/spring",
    sample: "봄바람",
  },
];

export default function HeroSlider() {
  const [index, setIndex] = useState(0);
  const [paused, setPaused] = useState(false);

  useEffect(() => {
    if (paused) return;
    const reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    if (reduce) return;
    const id = window.setInterval(() => setIndex((i) => (i + 1) % SLIDES.length), 6500);
    return () => window.clearInterval(id);
  }, [paused]);

  const slide = SLIDES[index];

  return (
    <section
      className="relative h-[calc(100svh-64px)] min-h-[560px] max-h-[900px] overflow-hidden bg-[#292B2F]"
      aria-roledescription="carousel"
      aria-label="대표 샘플"
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={() => setPaused(false)}
    >
      {SLIDES.map((s, i) => (
        <div
          key={s.title}
          aria-hidden={i !== index}
          className="absolute inset-0 transition-opacity duration-1000"
          style={{ opacity: i === index ? 1 : 0 }}
        >
          <Image
            src={s.photo}
            alt={i === index ? s.alt : ""}
            fill
            priority={i === 0}
            unoptimized
            sizes="100vw"
            className="object-cover"
            style={{ objectPosition: s.position }}
          />
        </div>
      ))}
      <div
        aria-hidden
        className="absolute inset-0"
        style={{
          background:
            "linear-gradient(to bottom, rgba(24,25,28,0.05) 0%, rgba(24,25,28,0.1) 40%, rgba(24,25,28,0.7) 100%)",
        }}
      />

      <div className="relative mx-auto flex h-full max-w-[1200px] flex-col justify-end px-6 pb-14 text-[#FAF9F6] md:pb-20">
        <p className="mb-5 text-[12px] tracking-[0.3em] opacity-80">
          SAMPLE · {slide.sample}
        </p>
        <h1 key={slide.title} className="font-display text-[56px] italic leading-[0.95] md:text-[104px]">
          {slide.title}
        </h1>
        <p className="font-serif-kr mt-6 max-w-[28em] text-[15px] leading-[1.8] md:text-[18px]">
          {slide.text}
        </p>
        <div className="mt-9 flex flex-wrap gap-3">
          <Link
            href="/preview"
            className="bg-[#FAF9F6] px-6 py-3 text-[14px] text-[#292B2F] hover:bg-[#E9E5DD]"
          >
            청첩장 만들기
          </Link>
          <Link
            href={slide.href}
            className="border border-[#FAF9F6]/70 px-6 py-3 text-[14px] hover:bg-[#FAF9F6]/10"
          >
            이 샘플 미리보기
          </Link>
        </div>

        <div className="mt-12 flex items-center gap-5 md:absolute md:bottom-20 md:right-6 md:mt-0">
          {SLIDES.map((s, i) => (
            <button
              key={s.title}
              type="button"
              onClick={() => setIndex(i)}
              aria-label={`${i + 1}번째 슬라이드`}
              aria-current={i === index}
              className={`font-display pb-1 text-[16px] ${
                i === index ? "border-b border-[#FAF9F6]" : "opacity-60 hover:opacity-100"
              }`}
            >
              {String(i + 1).padStart(2, "0")}
            </button>
          ))}
        </div>
      </div>
    </section>
  );
}
