# 构建阶段：按锁文件安装依赖并编译用户端 H5。
FROM node:24-bookworm-slim AS build
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci
COPY . .
ENV VITE_API_BASE_URL=/api/v1/app
RUN npm run build:h5:prod

# 运行阶段：由 Compose 挂载 deploy/nginx.conf，提供页面和接口代理。
FROM nginx:1.28-alpine
COPY --from=build /app/dist/build/h5 /usr/share/nginx/html
EXPOSE 80
HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
    CMD wget -q -O /dev/null http://127.0.0.1/healthz || exit 1
