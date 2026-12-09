import type { NextConfig } from "next";

// 브라우저는 같은 출처의 /api/* 로 호출하고, Next.js가 백엔드로 전달한다.
// 인증 쿠키(HttpOnly, SameSite=Lax)가 도메인이 달라 막히는 일을 피하기 위해서다.
// Cloud Run에서는 BACKEND_URL을 백엔드 서비스 주소로 설정한다. (빌드 시점에 반영된다)
const BACKEND_URL = process.env.BACKEND_URL ?? "http://localhost:8080";

// 모든 응답에 붙이는 보안 헤더. 글꼴을 외부 CDN 에서 받고 Next.js 가 인라인 스크립트를 쓰기 때문에
// Content-Security-Policy 는 아직 넣지 않았다. (넣으려면 nonce 설정이 필요하다)
const securityHeaders = [
  { key: "X-Content-Type-Options", value: "nosniff" },
  { key: "X-Frame-Options", value: "SAMEORIGIN" },
  // 다른 사이트로 이동하거나 글꼴을 받을 때 주소(경로)가 전달되지 않게 한다. (초대 링크의 토큰 보호)
  { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
  { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=()" },
  { key: "Strict-Transport-Security", value: "max-age=31536000" },
];

const nextConfig: NextConfig = {
  // 컨테이너 배포용. 실행에 필요한 파일만 모아서 이미지가 작아진다.
  output: "standalone",
  async headers() {
    return [{ source: "/:path*", headers: securityHeaders }];
  },
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${BACKEND_URL}/api/:path*` }];
  },
  cacheComponents: true,
  partialPrefetching: true,
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
};

export default nextConfig;
