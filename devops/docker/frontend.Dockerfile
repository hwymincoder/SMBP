# Build React (Vite) thành file tĩnh rồi phục vụ bằng nginx.
# Context build là thư mục frontend:
#   docker build -f devops/docker/frontend.Dockerfile frontend
# nginx.conf KHÔNG nằm trong image: compose.prod.yml mount từ server, sửa cấu hình không cần build lại.
FROM node:24-alpine AS build
WORKDIR /src
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
# VITE_API_BASE_URL để trống: frontend gọi /api cùng domain, nginx chuyển tiếp sang api-gateway.
RUN npm run build

# nginx stable 1.30; apk upgrade lấy bản vá OS mới nhất lúc build (Trivy chặn CVE CRITICAL đã có bản vá).
# Chạy bằng user nginx (uid 101), không phải root (giống image nginx-unprivileged): bỏ dòng "user",
# file pid ra /tmp, thư mục cache thuộc nginx. Cổng 80 vẫn mở được vì Docker cho phép tiến trình thường
# mở cổng thấp (K8s dùng cổng 8080, uid do securityContext của pod quyết định).
FROM nginx:1.30-alpine
RUN apk upgrade --no-cache \
 && sed -i '/^user /d; s,^pid .*,pid /tmp/nginx.pid;,' /etc/nginx/nginx.conf \
 && chown -R nginx:nginx /var/cache/nginx
COPY --from=build /src/dist /usr/share/nginx/html
USER 101
