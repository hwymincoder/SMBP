# Docker — chạy local theo từng nhóm

Ba file compose, bật/tắt độc lập để tiết kiệm RAM. Cả ba dùng **chung project name `smbp-backend`** và **chung network `smbp-net`**, nên container ở nhóm này gọi được nhóm kia bằng tên service (ví dụ `kafka:9092`, `zeebe:26500`, `config-server:8071`).

| File | Nhóm | Service |
|---|---|---|
| `compose.infra.yml` | infra | postgres, redis, minio, config-server, eureka-server, api-gateway |
| `compose.messaging.yml` | messaging | kafka (KRaft, 1 broker, không Zookeeper), kafka-ui, mailpit |
| `compose.workflow.yml` | workflow | zeebe (Camunda 8.9: Zeebe + Operate, storage H2, không Elasticsearch) |

## Chuẩn bị

```bash
cp docker/.env.example docker/.env     # rồi sửa ENCRYPT_KEY. docker/.env đã nằm trong .gitignore, không commit
```

- **`ENCRYPT_KEY` là bắt buộc** cho nhóm infra: sinh bằng `openssl rand -base64 32` (44 ký tự) rồi thay `REPLACE_ME` trong `docker/.env`. Có hai lớp chặn, vì mặc định Spring im lặng dùng chính chuỗi `${ENCRYPT_KEY}` làm khoá khi thiếu biến:
  - **Hệ quả (đánh đổi có chủ đích): MỌI lệnh `docker compose` trên `compose.infra.yml` (`config`, `up`, `down`, `ps`, `logs`...) đều cần `docker/.env` có `ENCRYPT_KEY`.** Thiếu hoặc rỗng thì compose dừng với `required variable ENCRYPT_KEY is missing a value`. Đổi lại lỗi hiện ngay và rõ. Hai file compose còn lại không cần biến này.
  - **Lối thoát cho `down`:** lỡ xoá `docker/.env` trong lúc container đang chạy thì vẫn tắt được bằng một giá trị giả, vì lệnh `down` không dùng tới khoá:

    ```bash
    ENCRYPT_KEY=x docker compose -f docker/compose.infra.yml down          # Bash
    ```

    ```powershell
    $env:ENCRYPT_KEY = 'x'; docker compose -f docker/compose.infra.yml down   # PowerShell
    ```
  - Config-server tự từ chối khởi động (`EncryptKeyGuard`) nếu khoá thiếu, rỗng, còn là placeholder hoặc ngắn hơn 32 ký tự. `REPLACE_ME` cố ý ngắn hơn 32 ký tự: quên thay thì container dừng ngay với thông báo rõ, thay vì chạy với một khoá công khai.
- `GIT_USERNAME` / `GIT_TOKEN` để config-server clone repo config private.
- `.env.example` đặt `DB_PORT=15432` vì máy dev này đã có PostgreSQL cài sẵn giữ cổng 5432. Nếu `DB_PORT` không được đặt, compose dùng 5432.
- Jar phải build sẵn trước khi build image infra (`./mvnw -f infra/<module>/pom.xml clean package -DskipTests` cho config-server, eureka-server, api-gateway).

## MinIO

Lưu avatar, ảnh bài viết và ảnh story. Bucket `smbp-media` tự được tạo ở lần upload đầu tiên, đọc công khai, tên object là UUID ngẫu nhiên. API S3 ở cổng 9000, Console ở cổng 9001.

Không dùng `minio/minio`: dự án MinIO đã ngừng phát hành image miễn phí, cả Docker Hub lẫn Quay đều trả lỗi. Compose dùng bản build từ source của Chainguard, ghim theo digest vì bản miễn phí không có tag phiên bản. Muốn đổi thì đặt `MINIO_IMAGE` trong `docker/.env`.

## Dùng chung cấu hình với app local

Các service trong `services/` và `infra/` tự đọc `docker/.env` bằng `spring.config.import` của Spring Boot, khi chạy từ repo root hoặc thư mục module (ví dụ `services/feed-service`). Trong IntelliJ, đặt Working directory là `$PROJECT_DIR$` hoặc thư mục module; không cần đặt `$env:` trong PowerShell hay Environment variables trong IDE.

Dùng `KEY=value` một dòng, không dấu nháy, không `export`, không comment cuối dòng. Dùng giá trị literal; tránh `$`, backslash và các giá trị cần escape vì Compose và Java Properties xử lý khác nhau. Giữ nguyên khoá `ENCRYPT_KEY` đang dùng. Biến môi trường/đối số đã đặt trước đó vẫn có ưu tiên cao hơn file; bỏ các giá trị cũ và restart service sau khi sửa `.env`.

`DB_PASSWORD` phải khớp mật khẩu PostgreSQL hiện có. Sửa `.env` không đổi mật khẩu trong volume đã khởi tạo; lỗi `28P01` là xác thực thất bại. Đồng bộ file với mật khẩu database hiện tại, không cần xoá volume. Trong container, Compose truyền các giá trị cần thiết qua `environment`; không cần copy `.env` vào image.

Tham khảo: [Spring Boot — nhập cấu hình ngoài](https://docs.spring.io/spring-boot/reference/features/external-config.html), [Docker Compose — đọc biến từ .env](https://docs.docker.com/compose/how-tos/environment-variables/variable-interpolation/).

## Bật / tắt từng nhóm

Thứ tự khuyến nghị: **infra → messaging → workflow**. Các nhóm không phụ thuộc nhau lúc khởi động, nên bật riêng nhóm nào cần cũng được. Tắt theo thứ tự ngược lại.

```bash
docker compose -f docker/compose.infra.yml     up -d --build   # dùng --wait để chờ healthcheck
docker compose -f docker/compose.messaging.yml up -d
docker compose -f docker/compose.workflow.yml  up -d

docker compose -f docker/compose.workflow.yml  down
docker compose -f docker/compose.messaging.yml down
docker compose -f docker/compose.infra.yml     down
```

> ### ⚠️ **TUYỆT ĐỐI KHÔNG dùng `--remove-orphans` với 3 file compose này**
> Vì cả ba chung một project, với mỗi file thì container của hai nhóm kia bị coi là "orphan". `up --remove-orphans` ở một nhóm sẽ **dừng và xoá container của các nhóm khác** (đã thử: nó xoá luôn zeebe đang chạy). Cảnh báo "Found orphan containers" là bình thường; `COMPOSE_IGNORE_ORPHANS=true` (có sẵn trong `.env.example`) chỉ để tắt cảnh báo đó.

`down -v` xoá cả volume (dữ liệu). Với `compose.infra.yml` nghĩa là **mất dữ liệu PostgreSQL**.

## Cổng (chỉ bind 127.0.0.1)

| Service | Cổng host | Ghi chú |
|---|---|---|
| postgres | 15432 theo `.env.example` (mặc định compose: 5432) | đổi bằng `DB_PORT` |
| redis | 6379 | |
| eureka-server | 8070 | |
| config-server | 8071 | |
| api-gateway | 8072 | |
| kafka | 29092 (`KAFKA_PORT`) | cho app chạy trên host; trong network dùng `kafka:9092` |
| kafka-ui | 8090 | http://localhost:8090 |
| mailpit — SMTP | 1025 (`MAIL_PORT`) | notification-service gửi email OTP vào đây |
| mailpit — web | 8025 (`MAILPIT_UI_PORT`) | http://localhost:8025, xem email đã "gửi" |
| zeebe — Operate + REST | 8080 | http://localhost:8080/operate (đăng nhập `CAMUNDA_DEMO_*`) |
| zeebe — gRPC | 26500 | client Zeebe |
| zeebe — management | 9600 | `/actuator/health` |

## Ước tính RAM

**Trần** là `mem_limit` (con số phải dành sẵn); **đo thật** là `docker stats` trên máy dev, khi rảnh và sau tải nhẹ (không phải đỉnh production).

| Nhóm | Container: trần | Tổng trần | Đo thật |
|---|---|---|---|
| infra | postgres 512m, redis 256m, config-server 512m, eureka-server 512m, api-gateway 512m | 2,25 GiB | ≈ 0,7 GiB (36 + 7 + 182 + 239 + 260 MiB) |
| messaging | kafka 1g, kafka-ui 512m | 1,50 GiB | ≈ 0,74 GiB (476 + 285 MiB) |
| workflow | zeebe 2g (đã gồm Operate) | 2,00 GiB | ≈ 1,25 GiB |
| **Cả 3 nhóm** | | **5,75 GiB** | **≈ 2,5 GiB** (đo khi chạy đồng thời) |

- Cấp cho Docker Desktop / WSL2 tối thiểu ~3,5 GiB để chạy cả ba nhóm; 6 GiB nếu muốn dư chỗ cho tải thật. WSL2 mặc định chỉ lấy 50% RAM máy.
- Số đo config-server dùng backend `native` (không clone git); api-gateway chưa có route nào. Service thật sẽ tốn thêm.
- Heap Zeebe `-Xms1g -Xmx1g` (50% mem_limit 2g, phần còn lại cho RocksDB off-heap); heap Kafka `512m` (mặc định 1g sẽ bị OOM-kill trong container 1g).
- `zeebe-data-init` (64m) là container chạy một lần để `chown` volume, không tính vào bảng.

## Ghi chú

- **Zeebe DEV:** 1 node, `partitionCount=1`, `replicationFactor=1`. **Production phải là 3** (xem comment trong `compose.workflow.yml`). Tasklist bị tắt; không có Elasticsearch/Optimize/Identity/Keycloak/Web Modeler/Connectors.
- Camunda 8.9 chạy H2 file-based cho dev. Production dùng Elasticsearch/OpenSearch hoặc PostgreSQL.
- Kafka chạy một node ở chế độ combined (broker + controller); mọi replication factor bằng 1.
