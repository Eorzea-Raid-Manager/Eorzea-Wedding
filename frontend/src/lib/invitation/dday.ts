import { useSyncExternalStore } from "react";

const KST = "Asia/Seoul";

/** 한국 시간 기준의 연·월·일. 날짜를 알 수 없으면 null. */
export function kstDate(value: Date | string): { y: number; m: number; d: number } | null {
  const date = typeof value === "string" ? new Date(value) : value;
  if (Number.isNaN(date.getTime())) return null;
  const parts = Object.fromEntries(
    new Intl.DateTimeFormat("en-CA", { timeZone: KST, year: "numeric", month: "2-digit", day: "2-digit" })
      .formatToParts(date)
      .map((p) => [p.type, p.value]),
  );
  return { y: Number(parts.year), m: Number(parts.month), d: Number(parts.day) };
}

export type Dday = { kind: "future"; days: number } | { kind: "today" } | { kind: "past" };

/** 예식일까지 남은 날짜. 시각이 아니라 한국 시간의 날짜(0시 기준)로 센다. */
export function ddayOf(ceremonyAt: string, now: Date): Dday | null {
  const target = kstDate(ceremonyAt);
  const today = kstDate(now);
  if (!target || !today) return null;
  const DAY = 86_400_000;
  const days = Math.round((Date.UTC(target.y, target.m - 1, target.d) - Date.UTC(today.y, today.m - 1, today.d)) / DAY);
  if (days > 0) return { kind: "future", days };
  return days === 0 ? { kind: "today" } : { kind: "past" };
}

const noop = () => () => {};

/**
 * 지금 시각. 서버에서 그린 화면과 어긋나지 않도록 서버에서는 null 이고, 브라우저에서 처음 그린 뒤에 값이 생긴다.
 * 날짜가 바뀌는 순간만 갱신하면 되므로 분 단위로 잘라서 돌려준다.
 */
export function useNow(): Date | null {
  const minute = useSyncExternalStore(
    noop,
    () => Math.floor(Date.now() / 60_000),
    () => null,
  );
  return minute === null ? null : new Date(minute * 60_000);
}

/** 사용자가 '동작 줄이기'를 켰는지. 서버에서는 true 로 본다. */
export function usePrefersReducedMotion(): boolean {
  return useSyncExternalStore(
    (onChange) => {
      const mq = window.matchMedia("(prefers-reduced-motion: reduce)");
      mq.addEventListener("change", onChange);
      return () => mq.removeEventListener("change", onChange);
    },
    () => window.matchMedia("(prefers-reduced-motion: reduce)").matches,
    () => true,
  );
}
