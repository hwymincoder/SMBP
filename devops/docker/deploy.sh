#!/usr/bin/env bash
# Chạy TRÊN SERVER (/opt/smbp). GitHub Actions gọi script này sau khi copy file lên.
# Chạy tay cũng được:  cd /opt/smbp && ./deploy.sh
set -euo pipefail
cd "$(dirname "$0")"

compose() { docker compose -f compose.prod.yml "$@"; }

echo "==> Tài khoản trang quản trị (user: admin)"
# Ưu tiên GitHub Secret ADMIN_PASSWORD (workflow ghi vào .env); không có thì sinh ngẫu nhiên MỘT LẦN và giữ
# trong admin-password.txt. KHÔNG in mật khẩu ra đây vì log GitHub Actions ai có quyền repo cũng đọc được.
admin_pw=$(sed -n 's/^ADMIN_PASSWORD=//p' .env 2>/dev/null)
if [ -z "$admin_pw" ]; then
  if [ ! -s admin-password.txt ]; then
    (umask 077; openssl rand -hex 12 > admin-password.txt)
    echo "    Đã sinh mật khẩu mới: xem bằng  cat /opt/smbp/admin-password.txt"
  fi
  admin_pw=$(cat admin-password.txt)
fi
printf 'admin:%s\n' "$(openssl passwd -apr1 "$admin_pw")" > admin.htpasswd
chmod 644 admin.htpasswd   # nginx worker cần đọc; file chỉ chứa hash

echo "==> Kéo image mới"
compose pull --quiet

echo "==> Khởi động / cập nhật container (chỉ container có image hoặc cấu hình đổi mới bị tạo lại)"
compose up -d --remove-orphans

echo "==> Chờ api-gateway và user-service healthy (tối đa 5 phút)"
for i in $(seq 1 60); do
  unhealthy=$(compose ps --format '{{.Service}} {{.Health}}' | awk '$2 != "" && $2 != "healthy" {print $1}' | tr '\n' ' ')
  gw=$(compose ps api-gateway --format '{{.Health}}')
  us=$(compose ps user-service --format '{{.Health}}')
  if [ "$gw" = "healthy" ] && [ "$us" = "healthy" ]; then
    echo "OK sau $((i * 5))s. Chưa healthy: ${unhealthy:-không có}"
    break
  fi
  if [ "$i" = 60 ]; then
    echo "Quá 5 phút vẫn chưa healthy: $unhealthy" >&2
    compose ps
    exit 1
  fi
  sleep 5
done

echo "==> Dọn image cũ"
docker image prune -f > /dev/null

compose ps --format 'table {{.Service}}\t{{.Status}}'
