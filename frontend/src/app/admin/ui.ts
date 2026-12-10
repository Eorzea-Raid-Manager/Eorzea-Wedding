export function formatTime(iso: string | null): string {
  if (!iso) return "";
  const d = new Date(iso);
  const p = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}.${p(d.getMonth() + 1)}.${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`;
}

export const btn = "underline underline-offset-4 disabled:opacity-50";
export const field =
  "block w-full border-0 border-b border-[#D8CFC0] bg-transparent py-2 text-[15px] text-[#292B2F] outline-none placeholder:text-[#B5B0A6] focus:border-[#292B2F]";
