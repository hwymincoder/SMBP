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

FROM nginx:1.27-alpine
COPY --from=build /src/dist /usr/share/nginx/html
