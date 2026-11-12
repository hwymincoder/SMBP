#!/usr/bin/env bash
# Build (và push nếu có --push) image cho mọi app. Chạy từ repo root, SAU khi đã build jar bằng Maven.
#   devops/docker/build-images.sh <prefix> <tag> [--push]
#   ví dụ: devops/docker/build-images.sh ghcr.io/hwymincoder/smbp abc123 --push
set -euo pipefail

PREFIX=${1:?thiếu prefix image, ví dụ ghcr.io/<owner>/smbp}
TAG=${2:?thiếu tag image}
PUSH=${3:-}

JAVA_APPS=(
  infra/eureka-server
  infra/api-gateway
  services/user-service
  services/post-service
  services/friend-service
  services/feed-service
  services/comment-service
  services/notification-service
  services/interaction-service
  services/workflow-orchestrator
)

build() {  # $1 = tên image, $2 = Dockerfile, $3 = context
  docker build -f "$2" -t "$PREFIX-$1:$TAG" -t "$PREFIX-$1:latest" "$3"
  if [ "$PUSH" = "--push" ]; then
    docker push --all-tags "$PREFIX-$1"
  fi
}

for dir in "${JAVA_APPS[@]}"; do
  # Các service build 2 jar: <name>.jar (thư viện cho messaging-e2e) và <name>-exec.jar (chạy được).
  # infra chỉ có 1 jar. Chọn jar chạy được, đặt thành target/app.jar cho Dockerfile.
  jar=$(ls "$dir"/target/*-exec.jar 2>/dev/null || ls "$dir"/target/*.jar 2>/dev/null | grep -v '/app.jar$' | head -n 1 || true)
  [ -n "$jar" ] || { echo "Không thấy jar trong $dir/target - chạy Maven package trước" >&2; exit 1; }
  cp "$jar" "$dir/target/app.jar"
  build "$(basename "$dir")" devops/docker/java-service.Dockerfile "$dir"
done

build frontend devops/docker/frontend.Dockerfile frontend
