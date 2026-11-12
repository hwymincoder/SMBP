#!/usr/bin/env bash
# Khai báo GitHub Secrets cho workflow deploy. Chạy MỘT LẦN từ repo root bằng Git Bash, sau khi đã gh auth login:
#   bash devops/scripts/set-github-secrets.sh <EC2 public IP>
# Mật khẩu được sinh ngẫu nhiên và gửi thẳng vào GitHub, không in ra màn hình.
# Chạy lại sẽ GHI ĐÈ DB_PASSWORD: chỉ làm vậy trước lần deploy đầu tiên (Postgres giữ mật khẩu cũ trong volume).
set -euo pipefail

HOST=${1:?thiếu IP EC2, ví dụ: bash devops/scripts/set-github-secrets.sh 54.179.103.196}
KEY=${SSH_KEY:-$HOME/.ssh/smbp_ec2}
GH=$(command -v gh || echo "/c/Program Files/GitHub CLI/gh.exe")
REPO=$(git remote get-url origin | sed -E 's#(https://github.com/|git@github.com:)##; s#\.git$##')

[ -f "$KEY" ] || { echo "Không thấy private key $KEY" >&2; exit 1; }
echo "Repo: $REPO"

"$GH" secret set EC2_HOST --repo "$REPO" --body "$HOST"
"$GH" secret set EC2_SSH_PRIVATE_KEY --repo "$REPO" < "$KEY"
openssl rand -hex 16 | tr -d '\n' | "$GH" secret set DB_PASSWORD --repo "$REPO"
openssl rand -hex 16 | tr -d '\n' | "$GH" secret set MINIO_SECRET_KEY --repo "$REPO"

"$GH" secret list --repo "$REPO"
