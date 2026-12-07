/** 로그인 뒤에 돌아갈 주소. 이 사이트 안의 경로만 허용한다. (외부 주소로 보내는 공격 방지) */
export function safeNext(value: string | null | undefined): string {
  if (!value || !value.startsWith("/") || value.startsWith("//") || value.includes("\\")) return "/";
  return value;
}

export function loginHref(next: string, path: "/login" | "/signup" = "/login"): string {
  return next === "/" ? path : `${path}?next=${encodeURIComponent(next)}`;
}
