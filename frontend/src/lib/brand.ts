/**
 * 서비스 이름을 한 곳에 모아 둔다.
 * 이름을 바꿀 때는 name / slug 만 고치면 화면 제목, 머리글, 바닥글, 링크 미리보기에 모두 반영된다.
 * 서버 쪽(메일 제목)은 환경 변수 BRAND_NAME 으로 맞춘다. (docs/배포.md 참고)
 * 조사(은/는, 이/가)가 이름에 묶이지 않도록, 본문에서는 이름 대신 "이 서비스"를 쓴다.
 */
export const BRAND = {
  /** 화면에 보이는 이름 */
  name: "EORZEA WEDDING",
  /** 파일 이름 등에 쓰는 영문 소문자 */
  slug: "eorzea-wedding",
  /** 서비스 주소. 링크 미리보기 사진 주소의 기준이다. 도메인이 바뀌면 여기만 고친다. */
  url: "https://eorzeawedding.com",
  /** 링크 미리보기 기본 사진(1200x630). 파일은 frontend/public 아래에 둔다. */
  ogImage: "/og-default.png",
} as const;
