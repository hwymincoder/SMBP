# Deploy SMBP lên AWS EC2

Thư mục này chỉ chứa phần **vận hành (DevOps)**. Code dev (`docker/`, `infra/`, `services/`, `frontend/`) không phụ thuộc gì vào đây.

```
devops/
├── terraform/                 Dựng hạ tầng AWS: EC2 + Security Group + Elastic IP (chạy 1 lần trên máy bạn)
│   ├── main.tf, variables.tf, outputs.tf, versions.tf
│   └── user_data.sh.tftpl     Script cài Docker + swap, chạy khi EC2 khởi tạo
└── docker/                    Đóng gói và chạy app trên server
    ├── java-service.Dockerfile  Image chung cho mọi Spring Boot app (đã tối ưu RAM)
    ├── frontend.Dockerfile      Build React rồi phục vụ bằng nginx
    ├── build-images.sh          Build (và push) toàn bộ image
    ├── compose.prod.yml         Toàn bộ hệ thống trên 1 máy
    ├── nginx.conf               Cổng vào duy nhất: /, /api, /media
    └── deploy.sh                Chạy trên server: pull image mới + khởi động lại
.github/workflows/deploy.yml   CI/CD: push main -> build -> deploy (GitHub bắt buộc file nằm ở đây)
```

## 1. Kiến trúc trên server

```
Internet ──:80──► nginx (web) ──/──────────► file tĩnh React
                     │
                     ├──/api/──────────────► api-gateway ──(Eureka)──► user / post / friend / feed /
                     │                                                 comment / notification / interaction
                     └──/media/────────────► MinIO (chỉ GET ảnh)

Nội bộ Docker network: postgres, redis, kafka, zeebe, mailpit, eureka-server, workflow-orchestrator
```

- Chỉ mở cổng **80** (web) và **22** (SSH). Database, Kafka, Eureka... không ra Internet.
- Không chạy `config-server` ở production: cấu hình truyền thẳng bằng biến môi trường trong `compose.prod.yml`.
- Các service gọi nhau bằng tên container (`http://post-service:8002`). Gateway tìm service qua Eureka.

Dòng chảy CI/CD:

```
git push main
  └─► GitHub Actions
        1. mvnw package           -> jar
        2. build-images.sh --push -> ghcr.io/<owner>/smbp-<app>:<commit sha>
        3. scp compose + nginx + .env lên /opt/smbp
        4. ssh: deploy.sh         -> docker compose pull && up -d (chỉ tạo lại container có image đổi)
```

## 2. Tối ưu RAM

Mặc định mỗi JVM lấy tới 25% RAM của **cả máy** làm heap, dùng G1 GC và 200 thread Tomcat. 10 JVM như vậy trên máy 8 GB sẽ hết RAM. Sau khi tối ưu:

| Chỗ chỉnh | Ở đâu | Tác dụng |
|---|---|---|
| `mem_limit: 448m` mỗi service | `compose.prod.yml` | Trần RAM cho container. Heap tự tính theo trần này |
| `-XX:MaxRAMPercentage=60` | `java-service.Dockerfile` | Heap = 60% × 448 MB ≈ 270 MB, phần còn lại cho metaspace, thread, code cache |
| `-XX:+UseSerialGC` | Dockerfile | GC tốn ít RAM nhất, đủ cho heap nhỏ |
| `-XX:TieredStopAtLevel=1` | Dockerfile | Chỉ JIT C1: khởi động nhanh hơn, code cache nhỏ hơn |
| `-Xss512k`, `MaxMetaspaceSize=192m`, `ReservedCodeCacheSize=48m` | Dockerfile | Chặn các vùng RAM ngoài heap |
| `SERVER_TOMCAT_THREADS_MAX=50` | compose | 50 thread thay vì 200 |
| `HIKARI_MAXIMUM_POOL_SIZE=5` | compose | Ít kết nối DB, ít RAM cả ở app lẫn Postgres |
| Kafka heap 384 MB, Redis 64 MB, Zeebe heap 1 GB | compose | Giảm từ cấu hình dev |
| Swap 4 GB, `swappiness=10` | Terraform | Đỡ lúc 10 JVM cùng khởi động |

Đo thực tế (user-service, trần 448 MB): khởi động 12 giây, dùng **~345 MB** sau khi xử lý request.

Tổng trần khoảng 7 GB, dùng thật khoảng 4–5 GB, nên **t3.large (8 GB)** là vừa. Nếu `docker stats` cho thấy service nào chạm trần và bị restart (`OOMKilled`), tăng `mem_limit` của service đó trong `compose.prod.yml`.

## 3. Chi phí (ước tính, region Singapore)

| Thứ | Giá |
|---|---|
| EC2 t3.large | ~0,11 USD/giờ ≈ **80 USD/tháng** nếu chạy 24/7 |
| Ổ gp3 30 GB | ~3 USD/tháng |
| IPv4 công khai (Elastic IP) | ~3,6 USD/tháng (tính cả khi máy tắt) |
| GitHub Actions + ghcr.io | Miễn phí trong hạn mức |

Muốn tiết kiệm: **tắt máy khi không demo** (mục 7), chỉ tốn tiền ổ đĩa + IP. Xem giá chính xác ở [AWS EC2 Pricing](https://aws.amazon.com/ec2/pricing/on-demand/).

`cpu_credits = "standard"` (mặc định) nghĩa là dùng hết credit CPU thì máy bị chậm lại chứ **không tính thêm tiền**.

## 4. Cài đặt lần đầu

### 4.1. Chuẩn bị trên máy bạn

1. Cài [AWS CLI](https://docs.aws.amazon.com/cli/latest/userguide/getting-started-install.html) và [Terraform](https://developer.hashicorp.com/terraform/install) (máy bạn đã có Terraform 1.16).
2. Trên AWS Console, vào IAM, tạo user cho Terraform, cấp quyền `AmazonEC2FullAccess`, rồi tạo **Access key**. Sau đó chạy:
   ```bash
   aws configure
   ```
   Nhập Access key, Secret key, region `ap-southeast-1`. **Không** commit key này ở đâu cả.
3. Tạo cặp SSH key dùng riêng cho server:
   ```bash
   ssh-keygen -t ed25519 -f ~/.ssh/smbp_ec2 -N "" -C smbp-deploy
   ```

### 4.2. Dựng EC2 bằng Terraform

```bash
cd devops/terraform
terraform init
terraform plan      # xem sẽ tạo gì: 1 key pair, 1 security group, 1 EC2, 1 Elastic IP
terraform apply     # gõ yes
```

Kết quả in ra `public_ip`, `web_url`, `ssh_command`. Đợi khoảng 3 phút để máy cài Docker xong, rồi kiểm tra:

```bash
ssh -i ~/.ssh/smbp_ec2 ubuntu@<public_ip> "docker compose version && free -h"
```

`terraform.tfstate` lưu trạng thái hạ tầng, đã nằm trong `.gitignore`. **Đừng xoá file này**: mất nó thì Terraform không còn quản lý được máy đã tạo.

### 4.3. Khai báo GitHub Secrets

Vào repo trên GitHub → **Settings → Secrets and variables → Actions → New repository secret**:

| Secret | Giá trị | Bắt buộc |
|---|---|---|
| `EC2_HOST` | `public_ip` từ Terraform | ✅ |
| `EC2_SSH_PRIVATE_KEY` | Toàn bộ nội dung file `~/.ssh/smbp_ec2` (private key, có dòng BEGIN/END) | ✅ |
| `DB_PASSWORD` | Mật khẩu Postgres, sinh bằng `openssl rand -hex 16` | ✅ |
| `MINIO_SECRET_KEY` | Mật khẩu MinIO, sinh bằng `openssl rand -hex 16` | ✅ |
| `CAMUNDA_ADMIN_PASSWORD` | Mật khẩu Operate (mặc định `demo`) | |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `MAIL_FROM` | SMTP thật để gửi OTP (xem mục 6) | |

`DB_PASSWORD` chỉ có tác dụng ở **lần chạy đầu**, khi Postgres tạo volume. Đổi secret sau đó thì app không đăng nhập được DB nữa. Nếu buộc phải đổi, đổi cả trong Postgres.

### 4.4. Deploy

- **Tự động:** merge vào `main` là workflow **Deploy to EC2** chạy.
- **Chạy tay:** tab **Actions** → *Deploy to EC2* → **Run workflow**.

Lần đầu mất khoảng 10–15 phút: build, kéo image, tạo database, chạy migration. Các lần sau nhanh hơn. Xong thì mở `http://<public_ip>`.

## 5. Theo dõi và gỡ lỗi

SSH vào server:

```bash
ssh -i ~/.ssh/smbp_ec2 ubuntu@<public_ip>
cd /opt/smbp
docker compose -f compose.prod.yml ps                     # trạng thái + health
docker compose -f compose.prod.yml logs -f api-gateway    # log một service
docker stats --no-stream                                  # RAM/CPU từng container
docker compose -f compose.prod.yml restart user-service   # khởi động lại một service
./deploy.sh                                               # chạy lại deploy với image hiện tại
```

### Trang quản trị

Mỗi trang một cổng trên IP public, nginx bắt đăng nhập user **`admin`**. Lần deploy đầu, server tự sinh mật khẩu (hoặc dùng GitHub Secret `ADMIN_PASSWORD` nếu có). Xem mật khẩu:

```bash
ssh -i ~/.ssh/smbp_ec2 ubuntu@<public_ip> cat /opt/smbp/admin-password.txt
```

| UI | Địa chỉ | Đăng nhập thêm bên trong |
|---|---|---|
| Eureka | `http://<public_ip>:8070` | |
| Mailpit (email OTP) | `http://<public_ip>:8025` | |
| Camunda Operate | `http://<public_ip>:8080` | `demo` / `CAMUNDA_ADMIN_PASSWORD` (mặc định `demo`) |
| Kafka UI | `http://<public_ip>:8090` | |
| MinIO Console | `http://<public_ip>:9001` | `smbpminio` / `MINIO_SECRET_KEY` |

Muốn chỉ IP của bạn vào được: `terraform apply -var 'admin_allowed_cidrs=["<IP của bạn>/32"]'`.

### Database

Postgres **không** mở ra Internet, chỉ nghe `127.0.0.1:5432` trong server. Kết nối bằng DataGrip/DBeaver qua SSH tunnel:
SSH host `<public_ip>`, user `ubuntu`, key `~/.ssh/smbp_ec2`; DB host `localhost:5432`, user `smbp`, mật khẩu là secret `DB_PASSWORD`
(`ssh ... "grep DB_PASSWORD /opt/smbp/.env"`), database `userdb` / `postdb` / `frienddb` / ...

| Triệu chứng | Nguyên nhân / cách xử lý |
|---|---|
| Vừa deploy, web báo "Dịch vụ đang tạm ngưng" | Service đang khởi động hoặc đang đăng ký Eureka. Đợi 1–2 phút. Xem `docker compose ps`: cột STATUS phải là `healthy` |
| Container restart liên tục, `docker inspect <tên> \| grep OOMKilled` ra `true` | Thiếu RAM: tăng `mem_limit` của service đó |
| Máy rất chậm, `top` thấy `%st` cao | Hết CPU credit. Đợi máy hồi credit, hoặc đặt `cpu_credits = "unlimited"` (tốn thêm tiền) |
| Workflow lỗi ở bước SSH | Sai `EC2_HOST` / `EC2_SSH_PRIVATE_KEY`, hoặc máy đang tắt |
| Workflow lỗi `Thiếu secret ...` | Chưa khai báo secret đó (mục 4.3) |
| Không nhận được email OTP | Mặc định email nằm trong Mailpit (xem qua tunnel). Muốn gửi thật: mục 6 |

## 6. Gửi email OTP thật (tuỳ chọn)

Mặc định notification-service gửi email vào **Mailpit**, một hộp thư giả. Người dùng thật sẽ không nhận được OTP. Để gửi qua Gmail:

1. Bật xác minh 2 bước cho tài khoản Gmail, rồi tạo **App password** (16 ký tự).
2. Thêm các secret: `SMTP_HOST=smtp.gmail.com`, `SMTP_PORT=587`, `SMTP_USERNAME=<gmail>`, `SMTP_PASSWORD=<app password>`, `MAIL_FROM=<gmail>`.
3. Chạy lại workflow.

## 7. Tắt, bật, xoá

```bash
# Tắt máy (giữ nguyên dữ liệu, chỉ tốn tiền ổ đĩa + IP)
aws ec2 stop-instances --instance-ids $(terraform -chdir=devops/terraform state show aws_instance.app | grep -m1 '^ *id ' | cut -d'"' -f2)

# Bật lại: container tự chạy lại (restart: unless-stopped), IP giữ nguyên
aws ec2 start-instances --instance-ids <instance-id>

# Xoá SẠCH mọi thứ (mất toàn bộ dữ liệu)
cd devops/terraform && terraform destroy
```

Bật/tắt bằng AWS Console (EC2 → Instances → Instance state) cũng được.

## 8. Giới hạn hiện tại

- **Một máy, một instance mỗi service:** deploy lại một service thì service đó gián đoạn khoảng 20–60 giây. Graceful shutdown + Eureka lease 30 giây đã rút ngắn khoảng này, nhưng không về 0 được nếu chỉ có 1 instance.
- **HTTP, không HTTPS:** cần tên miền để có chứng chỉ Let's Encrypt.
- **Dữ liệu nằm trên ổ của EC2:** không có backup tự động. Muốn an toàn hơn thì bật snapshot EBS, hoặc chuyển Postgres sang RDS.
