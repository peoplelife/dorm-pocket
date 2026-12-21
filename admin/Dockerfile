# 构建阶段：安装锁定版本的依赖并编译后台页面。
FROM node:24-bookworm-slim AS build
WORKDIR /app
ENV HUSKY=0
RUN npm install --global pnpm@11.7.0

# 先复制依赖清单，让仅修改源码的构建能够复用安装缓存。
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
RUN pnpm install --frozen-lockfile
COPY . .
ENV VITE_BASE_API=/api
RUN pnpm build

# 运行阶段：由 Compose 挂载 deploy/nginx.conf，提供页面和接口代理。
FROM nginx:1.28-alpine
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
    CMD wget -q -O /dev/null http://127.0.0.1/healthz || exit 1
