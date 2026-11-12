#!/usr/bin/env bash
# Build (và push nếu có --push) image cho mọi app. Chạy từ repo root, SAU khi đã build jar bằng Maven.
#   devops/docker/build-images.sh <prefix> <tag> [--push]
#   ví dụ: devops/docker/build-images.sh ghcr.io/hwymincoder/smbp abc123 --push
# Chỉ build một số app: APPS="user-service frontend" devops/docker/build-images.sh ... (mặc định: tất cả)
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

wanted() { [ -z "${APPS:-}" ] || [[ " $APPS " == *" $1 "* ]]; }

build() {  # $1 = tên image, $2 = Dockerfile, $3 = context
  docker build -f "$2" -t "$PREFIX-$1:$TAG" -t "$PREFIX-$1:latest" "$3"
  if [ "$PUSH" = "--push" ]; then
    # ghcr.io thỉnh thoảng trả "denied"/"unknown" tạm thời: thử lại tối đa 4 lần.
    for attempt in 1 2 3 4; do
      docker push --all-tags --quiet "$PREFIX-$1" && return 0
      echo "Push $1 lỗi (lần $attempt), thử lại sau $((attempt * 10))s..." >&2
      sleep $((attempt * 10))
    done
    return 1
  fi
}

for dir in "${JAVA_APPS[@]}"; do
  wanted "$(basename "$dir")" || continue
  # Các service build 2 jar: <name>.jar (thư viện cho messaging-e2e) và <name>-exec.jar (chạy được).
  # infra chỉ có 1 jar. Chọn jar chạy được, đặt thành target/app.jar cho Dockerfile.
  jar=""
  for f in "$dir"/target/*-exec.jar "$dir"/target/*.jar; do   # ưu tiên *-exec.jar
    if [ -f "$f" ] && [ "$(basename "$f")" != app.jar ]; then jar=$f; break; fi
  done
  [ -n "$jar" ] || { echo "Không thấy jar trong $dir/target - chạy Maven package trước" >&2; exit 1; }
  cp "$jar" "$dir/target/app.jar"
  build "$(basename "$dir")" devops/docker/java-service.Dockerfile "$dir"
done

if wanted frontend; then
  build frontend devops/docker/frontend.Dockerfile frontend
fi
