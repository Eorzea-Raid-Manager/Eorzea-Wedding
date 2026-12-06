// 사진 업로드 정책 (기획서 5.1): JPG/PNG, 장당 10MB 이하, 한 번에 최대 20장.
// 지금은 브라우저에서만 미리보기에 쓰고, 서버 검증은 백엔드에서 별도로 한다.

export const MAX_FILE_BYTES = 10 * 1024 * 1024;
export const MAX_FILE_COUNT = 20;
export const ALLOWED_TYPES = ["image/jpeg", "image/png"];

export interface FileCheck {
  accepted: File[];
  errors: string[];
}

export function checkFiles(files: File[], room: number): FileCheck {
  const accepted: File[] = [];
  const errors: string[] = [];
  for (const f of files) {
    if (!ALLOWED_TYPES.includes(f.type)) {
      errors.push(`${f.name}: JPG 또는 PNG만 올릴 수 있습니다.`);
    } else if (f.size > MAX_FILE_BYTES) {
      errors.push(`${f.name}: 10MB 이하만 올릴 수 있습니다.`);
    } else if (accepted.length >= room) {
      errors.push(`${f.name}: 사진은 최대 ${MAX_FILE_COUNT}장까지입니다.`);
    } else {
      accepted.push(f);
    }
  }
  return { accepted, errors };
}

export function toLocalInput(iso: string): string {
  // "2027-04-17T20:00:00+09:00" -> "2027-04-17T20:00"
  return iso.slice(0, 16);
}

export function fromLocalInput(value: string): string {
  // 한국 시간 기준으로 저장한다.
  return value ? `${value}:00+09:00` : "";
}
