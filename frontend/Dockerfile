# Cloud Run 배포용. 의존성 설치, 빌드, 실행 단계를 나눈다.
# 주의: 백엔드 주소(BACKEND_URL)는 빌드할 때 next.config.ts 의 /api 전달 규칙에 고정된다.
#       그래서 이미지를 만들 때 --build-arg BACKEND_URL=... 로 넘겨야 한다. (cloudbuild.yaml 참고)
FROM node:22-alpine AS deps
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci

FROM node:22-alpine AS build
WORKDIR /app
ENV NEXT_TELEMETRY_DISABLED=1
ARG BACKEND_URL
ENV BACKEND_URL=${BACKEND_URL}
COPY --from=deps /app/node_modules ./node_modules
COPY . .
RUN npm run build

FROM node:22-alpine AS run
WORKDIR /app
ENV NODE_ENV=production \
    NEXT_TELEMETRY_DISABLED=1 \
    PORT=8080 \
    HOSTNAME=0.0.0.0
# 일반 사용자 권한으로 실행한다.
RUN addgroup -S app && adduser -S app -G app
COPY --from=build --chown=app:app /app/.next/standalone ./
COPY --from=build --chown=app:app /app/.next/static ./.next/static
# standalone 은 public 폴더를 포함하지 않으므로 따로 복사한다. (홈 사진, 글꼴, 배경음악, 링크 미리보기 사진)
COPY --from=build --chown=app:app /app/public ./public
USER app
EXPOSE 8080
CMD ["node", "server.js"]
