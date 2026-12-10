/** 이용약관·개인정보 처리방침에 쓰는 공통 정보. 내용을 바꾸면 날짜도 함께 바꾼다. (백엔드 AuthService.TERMS_VERSION 과 맞춘다) */
export const LEGAL = {
  /** 가입할 때 기록하는 판. 백엔드 AuthService.TERMS_VERSION 과 같아야 한다. */
  version: "2026-12-10",
  effective: "2026년 12월 10일",
  operator: "원병선",
  email: "ybs8624@naver.com",
  game: "서늬@톤베리",
} as const;
