import type { NextConfig } from "next";

// 브라우저는 같은 출처의 /api/* 로 호출하고, Next.js가 백엔드로 전달한다.
// 인증 쿠키(HttpOnly, SameSite=Lax)가 도메인이 달라 막히는 일을 피하기 위해서다.
// Cloud Run에서는 BACKEND_URL을 백엔드 서비스 주소로 설정한다. (빌드 시점에 반영된다)
const BACKEND_URL = process.env.BACKEND_URL ?? "http://localhost:8080";

const nextConfig: NextConfig = {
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
