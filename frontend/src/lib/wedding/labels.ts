export const ROLE_LABEL: Record<string, string> = {
  owner: "만든 사람",
  partner: "배우자",
  helper: "도우미",
};

export const PERMISSION_LABEL: Record<string, string> = {
  manage: "관리",
  write: "편집 가능",
  read: "보기만",
};

export function formatDate(iso: string | null): string {
  if (!iso) return "";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "";
  return `${d.getMonth() + 1}월 ${d.getDate()}일`;
}
